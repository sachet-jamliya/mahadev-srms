-- One-time migration for vehicle model onboarding (2026-12-01).
--
-- Run AFTER starting the new backend once: on start it creates the vehicle_models table, onboards the six
-- starting models, and adds customer_vehicles.vehicle_model_id. This script then links scooters added before
-- this change (whose `model` column holds a code such as AMPERE_NEXUS_IOT) to those models and stores the
-- model's display name instead. Safe to run more than once.

USE srms;

-- Model names are now free text (up to 100 characters), not a fixed list.
ALTER TABLE customer_vehicles MODIFY model VARCHAR(100) NOT NULL;

UPDATE customer_vehicles cv
JOIN vehicle_models vm ON vm.name = CASE cv.model
        WHEN 'AMPERE_NEXUS_NON_IOT' THEN 'Ampere Nexus Non-IoT'
        WHEN 'AMPERE_NEXUS_IOT'     THEN 'Ampere Nexus IoT'
        WHEN 'MAGNUS_G_MAX_NON_IOT' THEN 'Magnus G Max Non-IoT'
        WHEN 'MAGNUS_G_MAX_IOT'     THEN 'Magnus G Max IoT'
        WHEN 'MAGNUS_NEO'           THEN 'Magnus Neo'
        WHEN 'REO'                  THEN 'Reo'
        ELSE cv.model
    END
SET cv.vehicle_model_id = vm.id,
    cv.model = vm.name
WHERE cv.vehicle_model_id IS NULL;

-- Check: every scooter should now have a model. Any rows listed here need a model picked in the UI.
SELECT id, model, chassis_number FROM customer_vehicles WHERE vehicle_model_id IS NULL;
