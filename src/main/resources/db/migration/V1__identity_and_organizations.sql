CREATE SCHEMA identity_access;
CREATE SCHEMA institutions;

CREATE TABLE identity_access.account (
 id uuid PRIMARY KEY,
 email_key varchar(254) NOT NULL UNIQUE CHECK (length(btrim(email_key)) > 0 AND email_key = btrim(email_key)),
 role varchar(20) NOT NULL CHECK (role IN ('USER','REPRESENTATIVE','ADMIN')),
 password_verifier text,
 created_at timestamptz NOT NULL
);

CREATE TABLE identity_access.account_session (
 id uuid PRIMARY KEY,
 account_id uuid NOT NULL REFERENCES identity_access.account(id),
 session_verifier char(64) NOT NULL UNIQUE CHECK (session_verifier ~ '^[a-f0-9]{64}$'),
 created_at timestamptz NOT NULL,
 expires_at timestamptz NOT NULL CHECK (expires_at > created_at),
 ended_at timestamptz CHECK (ended_at IS NULL OR ended_at >= created_at)
);
CREATE INDEX account_session_account_idx ON identity_access.account_session(account_id);
CREATE INDEX account_session_expiry_idx ON identity_access.account_session(expires_at) WHERE ended_at IS NULL;

CREATE TABLE identity_access.representative_provisioning (
 provisioning_correlation uuid PRIMARY KEY,
 account_id uuid NOT NULL REFERENCES identity_access.account(id),
 request_fingerprint char(64) NOT NULL CHECK (request_fingerprint ~ '^[a-f0-9]{64}$'),
 resolved_at timestamptz NOT NULL
);

CREATE TABLE institutions.institution (
 id uuid PRIMARY KEY,
 name varchar(200) NOT NULL CHECK (length(btrim(name)) > 0),
 location_text varchar(1000),
 main_representative_account_ref uuid NOT NULL REFERENCES identity_access.account(id),
 version bigint NOT NULL DEFAULT 0 CHECK (version >= 0)
);
CREATE INDEX institution_main_account_idx ON institutions.institution(main_representative_account_ref);

CREATE TABLE institutions.branch (
 id uuid PRIMARY KEY,
 institution_id uuid NOT NULL REFERENCES institutions.institution(id),
 designation varchar(200) NOT NULL CHECK (length(btrim(designation)) > 0),
 location_text varchar(1000),
 version bigint NOT NULL DEFAULT 0 CHECK (version >= 0)
);
CREATE INDEX branch_parent_idx ON institutions.branch(institution_id);

CREATE TABLE institutions.branch_representative_assignment (
 branch_id uuid PRIMARY KEY REFERENCES institutions.branch(id),
 account_ref uuid NOT NULL REFERENCES identity_access.account(id)
);
CREATE INDEX branch_assignment_account_idx ON institutions.branch_representative_assignment(account_ref);

CREATE TABLE institutions.institution_operation (
 id uuid PRIMARY KEY,
 actor_account_ref uuid NOT NULL REFERENCES identity_access.account(id),
 request_key varchar(128) NOT NULL CHECK (length(btrim(request_key)) > 0),
 operation_kind varchar(40) NOT NULL CHECK (operation_kind IN ('CREATE_INSTITUTION','CHANGE_BRANCH_ASSIGNMENTS')),
 input_fingerprint char(64) NOT NULL CHECK (input_fingerprint ~ '^[a-f0-9]{64}$'),
 progress_state varchar(30) NOT NULL CHECK (progress_state IN ('PENDING','ACCOUNT_READY','SUCCEEDED','RECOVERY_REQUIRED')),
 provisioning_correlation uuid UNIQUE,
 resolved_account_ref uuid REFERENCES identity_access.account(id),
 institution_id uuid REFERENCES institutions.institution(id),
 updated_at timestamptz NOT NULL,
 UNIQUE(actor_account_ref, request_key),
 CHECK (progress_state <> 'ACCOUNT_READY' OR resolved_account_ref IS NOT NULL),
 CHECK (progress_state <> 'SUCCEEDED' OR institution_id IS NOT NULL),
 CHECK (operation_kind <> 'CREATE_INSTITUTION' OR progress_state <> 'SUCCEEDED' OR resolved_account_ref IS NOT NULL),
 CHECK (operation_kind <> 'CHANGE_BRANCH_ASSIGNMENTS' OR institution_id IS NOT NULL)
);
