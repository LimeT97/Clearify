CREATE TABLE knowledge.knowledge_item (
 id uuid PRIMARY KEY, kind varchar(20) NOT NULL CHECK(kind IN ('INFORMATION','HOURS','CONTACT','FAQ','PROCEDURE')),
 origin varchar(20) NOT NULL CHECK(origin IN ('REPRESENTATIVE','SYSTEM')),
 institution_ref uuid REFERENCES institutions.institution(id), branch_ref uuid, current_revision_id uuid,
 version bigint NOT NULL DEFAULT 0 CHECK(version>=0), created_by_account_ref uuid REFERENCES identity_access.account(id), created_at timestamptz NOT NULL,
 FOREIGN KEY(institution_ref,branch_ref) REFERENCES institutions.branch(institution_id,id),
 CHECK(branch_ref IS NULL OR institution_ref IS NOT NULL),
 CHECK(origin<>'REPRESENTATIVE' OR (institution_ref IS NOT NULL AND created_by_account_ref IS NOT NULL))
);
CREATE TABLE knowledge.knowledge_revision (
 id uuid PRIMARY KEY, knowledge_item_id uuid NOT NULL REFERENCES knowledge.knowledge_item(id),
 revision_number bigint NOT NULL CHECK(revision_number>0), title varchar(250) NOT NULL CHECK(length(btrim(title))>0), body text NOT NULL CHECK(length(btrim(body))>0),
 content_fingerprint char(64) NOT NULL, prepared_at timestamptz NOT NULL, prepared_by_account_ref uuid REFERENCES identity_access.account(id),
 review_state varchar(20) NOT NULL CHECK(review_state IN ('UNREVIEWED','PENDING','ACCEPTED','REJECTED')),
 review_decision_ref uuid REFERENCES information_review.review_decision(id), review_version bigint NOT NULL DEFAULT 0 CHECK(review_version>=0),
 owner_review_order_ref bigint, last_verified_on date, verified_by_account_ref uuid REFERENCES identity_access.account(id),
 UNIQUE(knowledge_item_id,id), UNIQUE(knowledge_item_id,revision_number),
 CHECK(review_state NOT IN ('ACCEPTED','REJECTED') OR (review_decision_ref IS NOT NULL AND owner_review_order_ref>0)),
 CHECK((last_verified_on IS NULL)=(verified_by_account_ref IS NULL))
);
ALTER TABLE knowledge.knowledge_item ADD CONSTRAINT current_revision_belongs_to_item FOREIGN KEY(id,current_revision_id) REFERENCES knowledge.knowledge_revision(knowledge_item_id,id);
CREATE INDEX knowledge_scope_idx ON knowledge.knowledge_item(institution_ref,branch_ref);
CREATE TABLE knowledge.procedure_step (
 id uuid PRIMARY KEY, knowledge_revision_id uuid NOT NULL REFERENCES knowledge.knowledge_revision(id),
 position integer NOT NULL CHECK(position>0), instruction text NOT NULL CHECK(length(btrim(instruction))>0),
 UNIQUE(knowledge_revision_id,id), UNIQUE(knowledge_revision_id,position)
);
CREATE TABLE knowledge.checklist_item (
 id uuid PRIMARY KEY, knowledge_revision_id uuid NOT NULL REFERENCES knowledge.knowledge_revision(id),
 position integer NOT NULL CHECK(position>0), description text NOT NULL CHECK(length(btrim(description))>0),
 UNIQUE(knowledge_revision_id,id), UNIQUE(knowledge_revision_id,position)
);
CREATE TABLE knowledge.evidence_reference (
 id uuid PRIMARY KEY, kind varchar(25) NOT NULL CHECK(kind IN ('SOURCE','REVIEW_PROVENANCE')),
 source_ref uuid REFERENCES sources.source(id), source_revision_ref uuid, review_decision_ref uuid REFERENCES information_review.review_decision(id),
 protected_locator text, recorded_at timestamptz NOT NULL,
 FOREIGN KEY(source_ref,source_revision_ref) REFERENCES sources.source_revision(source_id,id),
 CHECK((kind='SOURCE' AND source_ref IS NOT NULL AND review_decision_ref IS NULL) OR
       (kind='REVIEW_PROVENANCE' AND review_decision_ref IS NOT NULL AND source_ref IS NULL AND source_revision_ref IS NULL))
);
CREATE TABLE knowledge.evidence_binding (
 id uuid PRIMARY KEY, evidence_reference_id uuid NOT NULL REFERENCES knowledge.evidence_reference(id),
 knowledge_revision_id uuid NOT NULL REFERENCES knowledge.knowledge_revision(id), procedure_step_id uuid, checklist_item_id uuid,
 FOREIGN KEY(knowledge_revision_id,procedure_step_id) REFERENCES knowledge.procedure_step(knowledge_revision_id,id),
 FOREIGN KEY(knowledge_revision_id,checklist_item_id) REFERENCES knowledge.checklist_item(knowledge_revision_id,id),
 CHECK(procedure_step_id IS NULL OR checklist_item_id IS NULL),
 UNIQUE NULLS NOT DISTINCT(evidence_reference_id,knowledge_revision_id,procedure_step_id,checklist_item_id)
);
CREATE TABLE knowledge.freshness_policy (
 id uuid PRIMARY KEY, institution_ref uuid REFERENCES institutions.institution(id), policy_version bigint NOT NULL CHECK(policy_version>0),
 interval_months integer NOT NULL CHECK(interval_months>0), effective_from timestamptz NOT NULL,
 changed_by_account_ref uuid REFERENCES identity_access.account(id),
 UNIQUE NULLS NOT DISTINCT(institution_ref,policy_version)
);
-- The initial system default precedes actor-authored versions; it supplies no verification metadata.
INSERT INTO knowledge.freshness_policy VALUES ('2bf50149-0b7d-431b-9832-7b6dc29c5297',NULL,1,1,CURRENT_TIMESTAMP,NULL);
ALTER TABLE knowledge.integration_event ADD FOREIGN KEY(knowledge_item_id) REFERENCES knowledge.knowledge_item(id);
ALTER TABLE knowledge.integration_event ADD FOREIGN KEY(knowledge_item_id,knowledge_revision_id) REFERENCES knowledge.knowledge_revision(knowledge_item_id,id);
ALTER TABLE knowledge.integration_event ADD CHECK(knowledge_revision_id IS NULL OR knowledge_item_id IS NOT NULL);
