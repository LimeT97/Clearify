-- A lease coordinates independent identity provisioning and local assignment commits.
-- The claim token prevents an expired worker from completing another worker's claim.
ALTER TABLE institutions.institution_operation
 ADD COLUMN claim_token uuid,
 ADD COLUMN lease_until timestamptz,
 ADD CONSTRAINT operation_claim_pair CHECK ((claim_token IS NULL) = (lease_until IS NULL));
