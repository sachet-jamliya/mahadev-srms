-- One-time cleanup (2026-12-01): remove tables left behind by the old vehicle-stock, sales, billing and servicing
-- modules, which were deleted from the code. The old `invoices` table (with columns such as total_amount,
-- invoice_type, sale_id) clashes with the new invoice feature: inserts fail with
-- "Field 'total_amount' doesn't have a default value".
--
-- None of these tables is used by the current code (scooters live in customer_vehicles / vehicle_models).
-- This PERMANENTLY deletes their rows. Look at the counts first:
--
--   SELECT 'invoices' t, COUNT(*) FROM srms.invoices UNION ALL SELECT 'payments', COUNT(*) FROM srms.payments
--   UNION ALL SELECT 'sales', COUNT(*) FROM srms.sales UNION ALL SELECT 'sale_items', COUNT(*) FROM srms.sale_items
--   UNION ALL SELECT 'service_requests', COUNT(*) FROM srms.service_requests UNION ALL SELECT 'vehicles', COUNT(*) FROM srms.vehicles;
--
-- After running this, restart the backend: it recreates `invoices` with the new layout.

USE srms;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS payments;
DROP TABLE IF EXISTS invoices;
DROP TABLE IF EXISTS sale_items;
DROP TABLE IF EXISTS sales;
DROP TABLE IF EXISTS service_requests;
DROP TABLE IF EXISTS vehicles;
SET FOREIGN_KEY_CHECKS = 1;
