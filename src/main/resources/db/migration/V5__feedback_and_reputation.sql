CREATE SCHEMA feedback;
CREATE TABLE feedback.rating (
 id uuid PRIMARY KEY, account_ref uuid NOT NULL REFERENCES identity_access.account(id),
 target_kind varchar(20) NOT NULL CHECK(target_kind IN ('INSTITUTION','PROCEDURE')), target_ref uuid NOT NULL,
 recommendation smallint NOT NULL CHECK(recommendation IN (-1,1)), submitted_at timestamptz NOT NULL,
 UNIQUE(account_ref,target_kind,target_ref)
);
CREATE TABLE feedback.procedure_review (
 id uuid PRIMARY KEY, author_account_ref uuid NOT NULL REFERENCES identity_access.account(id),
 procedure_ref uuid NOT NULL, procedure_revision_ref uuid NOT NULL,
 body text NOT NULL CHECK(length(btrim(body))>0 AND length(body)<=4000), submitted_at timestamptz NOT NULL,
 request_key uuid NOT NULL, UNIQUE(author_account_ref,request_key),
 FOREIGN KEY(procedure_ref,procedure_revision_ref) REFERENCES knowledge.knowledge_revision(knowledge_item_id,id)
);
CREATE TABLE feedback.review_vote (
 review_id uuid NOT NULL REFERENCES feedback.procedure_review(id), voter_account_ref uuid NOT NULL REFERENCES identity_access.account(id),
 direction smallint NOT NULL CHECK(direction IN (-1,1)), updated_at timestamptz NOT NULL,
 PRIMARY KEY(review_id,voter_account_ref)
);
CREATE TABLE feedback.content_report (
 id uuid PRIMARY KEY, reporter_account_ref uuid NOT NULL REFERENCES identity_access.account(id),
 target_kind varchar(20) NOT NULL CHECK(target_kind IN ('INSTITUTION','KNOWLEDGE')), target_ref uuid NOT NULL, revision_ref uuid,
 institution_ref uuid NOT NULL REFERENCES institutions.institution(id), branch_ref uuid,
 reason text NOT NULL CHECK(length(btrim(reason))>0 AND length(reason)<=4000), submitted_at timestamptz NOT NULL,
 FOREIGN KEY(target_ref,revision_ref) REFERENCES knowledge.knowledge_revision(knowledge_item_id,id),
 FOREIGN KEY(institution_ref,branch_ref) REFERENCES institutions.branch(institution_id,id),
 CHECK((target_kind='INSTITUTION' AND revision_ref IS NULL) OR (target_kind='KNOWLEDGE' AND revision_ref IS NOT NULL))
);
CREATE INDEX report_scope_idx ON feedback.content_report(institution_ref,branch_ref,submitted_at);
