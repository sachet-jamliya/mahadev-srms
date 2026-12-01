-- One-time fix for databases created before 2026-12-01.
-- Hibernate used to create MySQL ENUM(...) columns for Java enums, and ddl-auto=update never adds new values
-- to them, so saving e.g. activity type VEHICLE_ADDED failed with "Data truncated for column 'activity_type'".
-- The entities now map every enum to VARCHAR; this converts the existing columns. Existing data is kept.
-- Safe to run more than once.

USE srms;

ALTER TABLE customers
    MODIFY customer_type VARCHAR(20) NOT NULL,
    MODIFY status        VARCHAR(20) NOT NULL,
    MODIFY relation_type VARCHAR(10) NULL;

ALTER TABLE customer_addresses
    MODIFY address_type VARCHAR(20) NOT NULL;

ALTER TABLE customer_documents
    MODIFY document_type VARCHAR(30) NOT NULL;

ALTER TABLE customer_activities
    MODIFY activity_type VARCHAR(40) NOT NULL;

ALTER TABLE customer_vehicles
    MODIFY model        VARCHAR(30) NOT NULL,
    MODIFY category     VARCHAR(10) NOT NULL,
    MODIFY battery_type VARCHAR(20) NULL,
    MODIFY status       VARCHAR(20) NOT NULL;
