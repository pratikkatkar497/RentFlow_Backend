-- =========================================================
-- RentFlow
-- V2 - Property constraints and indexes
-- =========================================================


-- =========================================================
-- Organization boundary
-- =========================================================

ALTER TABLE properties
    MODIFY COLUMN organization_id BIGINT NOT NULL;


-- =========================================================
-- Physical identity
-- =========================================================

ALTER TABLE properties
    MODIFY COLUMN physical_identity_key VARCHAR(500) NOT NULL;


-- =========================================================
-- Legacy owner
--
-- Still required temporarily because old modules depend on it.
-- =========================================================

ALTER TABLE properties
    MODIFY COLUMN owner_id BIGINT NOT NULL;


-- =========================================================
-- Unique physical identity inside an organization
--
-- Same physical identity:
--     Same organization -> NOT allowed
--     Different organization -> allowed
-- =========================================================

ALTER TABLE properties
    ADD CONSTRAINT uk_property_org_physical_identity
    UNIQUE (
        organization_id,
        physical_identity_key
    );


-- =========================================================
-- Index: organization
-- =========================================================

CREATE INDEX idx_property_organization
    ON properties (
        organization_id
    );


-- =========================================================
-- Index: organization + status
-- =========================================================

CREATE INDEX idx_property_organization_status
    ON properties (
        organization_id,
        status
    );


-- =========================================================
-- Index: organization + city
-- =========================================================

CREATE INDEX idx_property_organization_city
    ON properties (
        organization_id,
        city
    );