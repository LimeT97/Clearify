CREATE SCHEMA sources;
CREATE SCHEMA knowledge;
CREATE SCHEMA information_review;
ALTER TABLE institutions.branch ADD CONSTRAINT branch_parent_identity UNIQUE(institution_id,id);

CREATE TABLE sources.source (
 id uuid PRIMARY KEY, display_name varchar(250) NOT NULL CHECK(length(btrim(display_name))>0),
 kind varchar(30) NOT NULL CHECK(kind IN ('SUPPLIED_FILE','SUPPLIED_URL','DISCOVERED_URL')),
 institution_ref uuid REFERENCES institutions.institution(id), branch_ref uuid,
 original_url text,
 visibility varchar(20) NOT NULL CHECK(visibility IN ('UNCLASSIFIED','PUBLIC','INTERNAL')),
 availability varchar(20) NOT NULL CHECK(availability IN ('PENDING_UPLOAD','ACTIVE','REMOVED')),
 version bigint NOT NULL DEFAULT 0 CHECK(version>=0), removed_at timestamptz,
 FOREIGN KEY(institution_ref,branch_ref) REFERENCES institutions.branch(institution_id,id),
 CHECK(branch_ref IS NULL OR institution_ref IS NOT NULL),
 CHECK(kind='DISCOVERED_URL' OR institution_ref IS NOT NULL),
 CHECK(kind='SUPPLIED_FILE' OR original_url IS NOT NULL),
 CHECK((availability='REMOVED')=(removed_at IS NOT NULL))
);
CREATE INDEX source_scope_idx ON sources.source(institution_ref,branch_ref);
CREATE TABLE sources.source_revision (
 id uuid PRIMARY KEY, source_id uuid NOT NULL REFERENCES sources.source(id),
 revision_number bigint NOT NULL CHECK(revision_number>0),
 content_fingerprint char(64) NOT NULL, original_material bytea NOT NULL CHECK(octet_length(original_material)>0 AND octet_length(original_material)<=10485760),
 media_type varchar(150) NOT NULL, origin_url text, captured_at timestamptz NOT NULL, published_at date,
 admission_state varchar(25) NOT NULL CHECK(admission_state IN ('NOT_APPLICABLE','STAGED','AWAITING_REVIEW','ACCEPTED')),
 interpretation_ref uuid, review_decision_ref uuid, admission_source_version bigint, upload_completed_at timestamptz,
 UNIQUE(source_id,id), UNIQUE(source_id,revision_number),
 CHECK(admission_state='NOT_APPLICABLE' OR admission_source_version IS NOT NULL),
 CHECK(admission_state NOT IN ('AWAITING_REVIEW','ACCEPTED') OR interpretation_ref IS NOT NULL),
 CHECK((admission_state='ACCEPTED')=(upload_completed_at IS NOT NULL)),
 CHECK(admission_state<>'ACCEPTED' OR review_decision_ref IS NOT NULL)
);
CREATE TABLE sources.retrieval_attempt (
 id uuid PRIMARY KEY, source_id uuid REFERENCES sources.source(id), revision_id uuid,
 source_version_at_start bigint,
 outcome varchar(25) NOT NULL CHECK(outcome IN ('IN_PROGRESS','AUTH_REQUIRED','CAPTURED','NO_RESULT','ACCESS_UNAVAILABLE','FAILED','STALE')),
 started_at timestamptz NOT NULL, completed_at timestamptz, retrieved_at timestamptz, safe_failure_code varchar(80),
 FOREIGN KEY(source_id,revision_id) REFERENCES sources.source_revision(source_id,id),
 CHECK(revision_id IS NULL OR source_id IS NOT NULL),
 CHECK(source_id IS NULL OR source_version_at_start IS NOT NULL),
 CHECK(outcome<>'CAPTURED' OR (source_id IS NOT NULL AND revision_id IS NOT NULL AND retrieved_at IS NOT NULL)),
 CHECK(outcome='CAPTURED' OR retrieved_at IS NULL),
 CHECK(outcome IN ('IN_PROGRESS','AUTH_REQUIRED') OR completed_at IS NOT NULL)
);
CREATE TABLE sources.processing_result (
 id uuid PRIMARY KEY, revision_id uuid NOT NULL REFERENCES sources.source_revision(id),
 outcome varchar(20) NOT NULL CHECK(outcome IN ('SUCCEEDED','LIMITATION')),
 extracted_text text, processed_at timestamptz NOT NULL, safe_failure_code varchar(80),
 CHECK((outcome='SUCCEEDED' AND length(btrim(extracted_text))>0 AND safe_failure_code IS NULL)
    OR (outcome='LIMITATION' AND extracted_text IS NULL AND safe_failure_code IS NOT NULL))
);
CREATE INDEX processing_revision_idx ON sources.processing_result(revision_id,processed_at);
CREATE TABLE sources.source_change (
 id uuid PRIMARY KEY, source_id uuid NOT NULL REFERENCES sources.source(id), revision_id uuid,
 change_kind varchar(30) NOT NULL CHECK(change_kind IN ('UPLOAD_REVIEW_REQUIRED','MATERIAL_CHANGED','VISIBILITY_CHANGED','REMOVED')),
 source_version bigint NOT NULL, created_at timestamptz NOT NULL,
 handoff_status varchar(20) NOT NULL DEFAULT 'PENDING' CHECK(handoff_status IN ('PENDING','ACKNOWLEDGED')),
 FOREIGN KEY(source_id,revision_id) REFERENCES sources.source_revision(source_id,id),
 UNIQUE(source_id,source_version,change_kind),
 CHECK(change_kind NOT IN ('UPLOAD_REVIEW_REQUIRED','MATERIAL_CHANGED') OR revision_id IS NOT NULL)
);

CREATE TABLE knowledge.upload_interpretation (
 id uuid PRIMARY KEY, source_ref uuid NOT NULL, source_revision_ref uuid NOT NULL,
 source_version_at_preparation bigint NOT NULL, interpretation_number bigint NOT NULL CHECK(interpretation_number>0),
 interpreted_content text NOT NULL CHECK(length(btrim(interpreted_content))>0), content_fingerprint char(64) NOT NULL,
 prepared_by_account_ref uuid NOT NULL REFERENCES identity_access.account(id), prepared_at timestamptz NOT NULL,
 supersedes_interpretation_id uuid, review_decision_ref uuid, review_version bigint NOT NULL DEFAULT 0 CHECK(review_version>=0), owner_review_order_ref bigint,
 FOREIGN KEY(source_ref,source_revision_ref) REFERENCES sources.source_revision(source_id,id),
 UNIQUE(source_revision_ref,id), UNIQUE(source_revision_ref,interpretation_number),
 FOREIGN KEY(source_revision_ref,supersedes_interpretation_id) REFERENCES knowledge.upload_interpretation(source_revision_ref,id)
);
ALTER TABLE sources.source_revision ADD CONSTRAINT revision_interpretation_fk FOREIGN KEY(id,interpretation_ref) REFERENCES knowledge.upload_interpretation(source_revision_ref,id);

CREATE TABLE knowledge.integration_event (
 id uuid PRIMARY KEY, direction varchar(10) NOT NULL CHECK(direction IN ('INBOUND','OUTBOUND')),
 owner varchar(60) NOT NULL, operation_key varchar(200) NOT NULL,
 kind varchar(30) NOT NULL CHECK(kind IN ('SOURCE_CHANGE','REVIEW_UPDATE','INTERPRETATION_REGISTER','REVIEW_REQUEST','ADMISSION_HANDOFF','KNOWLEDGE_CHANGED')),
 state varchar(20) NOT NULL CHECK(state IN ('PENDING','PROCESSING','APPLIED','SENT','BLOCKED')),
 knowledge_item_id uuid, knowledge_revision_id uuid,
 upload_interpretation_id uuid REFERENCES knowledge.upload_interpretation(id), external_target jsonb,
 expected_local_version bigint, created_at timestamptz NOT NULL, updated_at timestamptz NOT NULL,
 attempt_count integer NOT NULL DEFAULT 0 CHECK(attempt_count>=0), retry_after timestamptz, lease_until timestamptz, disposition varchar(100),
 UNIQUE(direction,owner,operation_key)
);
CREATE INDEX integration_pending_idx ON knowledge.integration_event(state,retry_after);

CREATE TABLE information_review.grillme_setup (
 id uuid PRIMARY KEY, institution_ref uuid REFERENCES institutions.institution(id), version bigint NOT NULL CHECK(version>0),
 setup_payload jsonb NOT NULL, effective_at timestamptz NOT NULL,
 UNIQUE NULLS NOT DISTINCT(institution_ref,version)
);
INSERT INTO information_review.grillme_setup VALUES ('5652e2b8-4d34-4e9d-9c49-b143b6854990',NULL,1,'{}',CURRENT_TIMESTAMP);
CREATE TABLE information_review.review_session (
 id uuid PRIMARY KEY, setup_id uuid NOT NULL REFERENCES information_review.grillme_setup(id), intake_key varchar(200) NOT NULL UNIQUE,
 target_kind varchar(30) NOT NULL CHECK(target_kind IN ('UPLOAD_INTERPRETATION','KNOWLEDGE_REVISION')),
 current_target_ref uuid NOT NULL, subject_ref uuid NOT NULL,
 institution_ref uuid NOT NULL REFERENCES institutions.institution(id), branch_ref uuid,
 created_at timestamptz NOT NULL, version bigint NOT NULL CHECK(version>=0),
 FOREIGN KEY(institution_ref,branch_ref) REFERENCES institutions.branch(institution_id,id)
);
CREATE TABLE information_review.review_decision (
 id uuid PRIMARY KEY, session_id uuid NOT NULL UNIQUE REFERENCES information_review.review_session(id),
 target_kind varchar(30) NOT NULL CHECK(target_kind IN ('UPLOAD_INTERPRETATION','KNOWLEDGE_REVISION')),
 decided_target_ref uuid NOT NULL, reviewer_account_ref uuid NOT NULL REFERENCES identity_access.account(id),
 outcome varchar(20) NOT NULL CHECK(outcome IN ('CONFIRMED','REJECTED')),
 decided_at timestamptz NOT NULL, target_decision_order bigint NOT NULL CHECK(target_decision_order>0),
 delivery_state varchar(20) NOT NULL CHECK(delivery_state IN ('PENDING','ACKNOWLEDGED','CONFLICT')),
 submitted_session_version bigint NOT NULL, previous_decision_order bigint NOT NULL,
 UNIQUE(target_kind,decided_target_ref,target_decision_order),
 CHECK(target_kind<>'UPLOAD_INTERPRETATION' OR outcome='CONFIRMED')
);
ALTER TABLE knowledge.upload_interpretation ADD CONSTRAINT interpretation_decision_fk FOREIGN KEY(review_decision_ref) REFERENCES information_review.review_decision(id);
ALTER TABLE sources.source_revision ADD CONSTRAINT admission_decision_fk FOREIGN KEY(review_decision_ref) REFERENCES information_review.review_decision(id);
