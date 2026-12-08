# Customer Management API

Base URL: `http://localhost:8080`. All bodies are JSON unless noted. Errors use RFC 9457 problem JSON
(`title`, `status`, `detail`, plus `errors` per field for validation failures).

| Status | Meaning |
|---|---|
| 400 | Validation failed (see `errors`) |
| 404 | Customer / record not found (or it belongs to another customer) |
| 409 | Duplicate value, e.g. mobile or chassis number already used |
| 422 | Business rule broken, e.g. a business customer without a business name, or an unsupported file type |

## Customers

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/customers` | Create a customer, optionally with first address (`address`) |
| GET | `/api/customers?q=&status=&type=&page=&size=&sort=` | Search by name, code, mobile, email, business name |
| GET | `/api/customers/lookup?mobile=9876543210` | Exact lookup by primary mobile |
| GET | `/api/customers/{id}` | Profile with primary address |
| PUT | `/api/customers/{id}` | Update profile |
| PATCH | `/api/customers/{id}/status` | `{"status":"INACTIVE","reason":"..."}` (no hard delete) |
| GET | `/api/customers/{id}/timeline?page=&size=` | Full activity timeline, newest first |

```json
POST /api/customers
{
  "fullName": "Rahul Sharma",
  "primaryMobile": "9876543210",
  "alternateMobile": "9876500000",
  "relationType": "FATHER",
  "relativeName": "Suresh Sharma",
  "email": "rahul@gmail.com",
  "customerType": "INDIVIDUAL",
  "address": { "line1": "12 MG Road", "city": "Indore", "state": "Madhya Pradesh", "pinCode": "452001" }
}
```
`relationType` is `FATHER` (S/O, D/O) or `HUSBAND` (W/O) and is required whenever `relativeName` is given.
Business customers (`"customerType":"BUSINESS"`) need `businessName`; `gstin` is optional (15 chars, upper case).

## Addresses

| Method | Path |
|---|---|
| GET / POST | `/api/customers/{id}/addresses` |
| PUT / DELETE | `/api/customers/{id}/addresses/{addressId}` |

The first address is primary automatically. Sending `"primary": true` moves the primary flag.
`addressType`: `HOME`, `OFFICE`, `BILLING`, `SHIPPING`, `OTHER`.

## Documents

| Method | Path | Notes |
|---|---|---|
| GET | `/api/customers/{id}/documents` | Metadata list with `downloadUrl` |
| POST | `/api/customers/{id}/documents` | `multipart/form-data`: `file`, `documentType`, optional `remarks`, `uploadedBy` |
| GET | `/api/customers/{id}/documents/{docId}/download[?inline=true]` | Download, or preview with `inline=true` |
| DELETE | `/api/customers/{id}/documents/{docId}` | Removes record and file |

Only PDF, JPG and PNG up to 5 MB. `documentType`: `AADHAAR`, `PAN`, `DRIVING_LICENCE`, `ADDRESS_PROOF`,
`GST_CERTIFICATE`, `OTHER`, and the onboarding KYC photos `AADHAAR_FRONT`, `AADHAAR_BACK`, `PAN_FRONT`.
Files are stored under `srms.storage.customer-documents-dir` in one folder per customer, with meaningful names
that are also used as the download name (the uploader's original name is kept in `originalFileName`):

```
CUST-0001/CUST-0001_Kavita-Patel_Aadhaar-Front_20261201-163045.png
CUST-0001/CUST-0001_Kavita-Patel_PAN-Card_20261201-163045.jpg
CUST-0001/CUST-0001_Kavita-Patel_Insurance_MP09AB4321_20261201-163110.pdf   (registration, or chassis if not registered)
```

Pattern: `<customer code>_<customer name>_<document>[_<scooter>]_<yyyyMMdd-HHmmss in IST>.<ext>`, letters, digits and
hyphens only; a clash within the same second adds `-2`. ID numbers (Aadhaar, PAN) are never part of a name.
Files uploaded before this naming existed are renamed automatically on the next start.

The KYC photo types accept **JPEG/JPG/PNG only** (checked by content, 422 otherwise) and a customer has at most one
of each: uploading `AADHAAR_FRONT` again replaces the earlier one. They are optional.

## Notes

| Method | Path |
|---|---|
| GET / POST | `/api/customers/{id}/notes` (`{"content":"...","createdBy":"..."}`) |
| DELETE | `/api/customers/{id}/notes/{noteId}` |

## Vehicle models (onboarding)

Each model the showroom sells is onboarded once. When a customer's scooter is added, the UI pre-fills its specs,
price, colours and warranty end dates from the chosen model; staff then fill in the scooter's own numbers.

| Method | Path | Notes |
|---|---|---|
| GET | `/api/vehicle-models?activeOnly=` | All models (A–Z), or only those still sold. Each has `scootersSold`. |
| POST | `/api/vehicle-models` | Onboard a model |
| GET / PUT | `/api/vehicle-models/{modelId}` | Read or fully replace a model |
| PATCH | `/api/vehicle-models/{modelId}/status` | `{"active": false}` hides it from new sales. Models are never deleted. |

Body: **`name`** (unique, case-insensitive), **`category`** (`RTO` / `NON_RTO`), `colours` (list of names),
`speedModes` (any of `ECONOMY`, `CITY`, `POWER`), `batteryType`, `batteryCapacityKwh`, `batteryVoltage`,
`motorPowerWatts`, `rangeKm`, `topSpeedKmph`, `exShowroomPrice`, `batteryWarrantyMonths`, `vehicleWarrantyMonths` (shown as the motor warranty), `remarks`.

The six starting models (Ampere Nexus Non-IoT / IoT, Magnus G Max Non-IoT / IoT, Magnus Neo, Reo) are onboarded
automatically on first start with their colours; fill in their specs, price and warranty from the dealer price list.
Editing a model never changes scooters already sold: each sold scooter keeps its own copy.

## Purchased vehicles (electric scooters)

| Method | Path | Notes |
|---|---|---|
| GET | `/api/customers/{id}/vehicles` | The customer's scooters, newest purchase first |
| POST | `/api/customers/{id}/vehicles` | Add a scooter (customer must be ACTIVE) |
| GET | `/api/customers/{id}/vehicles/{vehicleId}` | One scooter |
| PUT | `/api/customers/{id}/vehicles/{vehicleId}` | Full replace of the scooter's details |
| DELETE | `/api/customers/{id}/vehicles/{vehicleId}` | Remove a scooter entered by mistake |
| GET | `/api/vehicles?q=&status=&page=&size=` | Search all customers' scooters by chassis, motor, battery or registration number, model, or owner name/mobile/code |

Body fields (required in **bold**):

- Scooter: **`vehicleModelId`** (an active onboarded model; an inactive one is allowed only if the scooter already has it),
  **`category`** (`RTO` / `NON_RTO`), `color` (usually one of the model's colours, or any text),
  `manufactureYear`, `speedModes` (any of `ECONOMY`, `CITY`, `POWER`)
- Identity: **`chassisNumber`**, **`motorNumber`**, `registrationNumber` (e.g. `MP09AB1234`, or `22BH1234AA`; not allowed for `NON_RTO`), `keyNumber`
- Battery and drive: `batteryNumber`, `batteryType` (`LITHIUM_ION` / `LFP` / `LEAD_ACID` / `OTHER`), `batteryCapacityKwh`,
  `batteryVoltage`, `chargerNumber`, `motorPowerWatts`, `rangeKm`, `topSpeedKmph`
- Purchase: **`purchaseDate`**, `deliveryDate` (not before purchase), `invoiceNumber`, `exShowroomPrice`, `onRoadPrice`
- Warranty and insurance: `batteryWarrantyUntil`, `vehicleWarrantyUntil` (shown as the motor warranty), `insuranceProvider`, `insurancePolicyNumber`, `insuranceValidUntil`
- `status` (`ACTIVE` / `TRANSFERRED` / `SCRAPPED`, default `ACTIVE`), `remarks`

**Insurance copy** (the customer's policy, one PDF per scooter, up to 5 MB):

| Method | Path | Notes |
|---|---|---|
| POST | `/api/customers/{id}/vehicles/{vehicleId}/insurance-copy` | Multipart field `file`; uploads or replaces it and returns the scooter |
| GET | `/api/customers/{id}/vehicles/{vehicleId}/insurance-copy?inline=` | Download, or open in the browser with `inline=true` |
| DELETE | `/api/customers/{id}/vehicles/{vehicleId}/insurance-copy` | Remove it |
| GET | `/api/vehicles/insurance-copies?customerIds=1,2,3` | Insurance copies per customer, newest purchase first (for the customer list's download column) |

The scooter response's `insuranceCopy` is `{fileName, size, uploadedAt, url}` or null. Files that are not real PDFs
(checked by content, not just the name) are rejected with 422.

Chassis, motor, battery and registration numbers are stored upper-case without spaces or hyphens and must be unique
across all customers (409 otherwise). Responses add `vehicleModelId` and `modelName` (the model's name when the scooter was sold, e.g. "Ampere Nexus IoT") and an `owner` summary (`id`, `customerCode`, `fullName`, `primaryMobile`).

## Invoices

One tax invoice per scooter sale. Customer and vehicle details are copied into the invoice when it is issued, so
editing the customer or scooter later never changes an issued invoice. Invoices are cancelled, never deleted;
cancelling frees the scooter for a new invoice.

| Method | Path | Notes |
|---|---|---|
| POST | `/api/customers/{id}/vehicles/{vehicleId}/invoices` | Issue the invoice (409 if the scooter already has an issued one) |
| GET | `/api/customers/{id}/vehicles/{vehicleId}/invoices` | The scooter's invoices, newest first, cancelled included |
| GET | `/api/customers/{id}/invoices` | The customer's invoices |
| GET | `/api/invoices?q=&status=&customerId=&from=&to=&page=&size=` | All invoices; `q` matches number, customer name/code/mobile, model, chassis or registration |
| GET | `/api/invoices/by-customers?customerIds=1,2,3` | Issued invoices per customer (for the customer list's download column) |
| GET | `/api/invoices/{invoiceId}` | One invoice |
| GET | `/api/invoices/{invoiceId}/pdf?inline=` | The PDF; downloads as `MEV-2026-27-0001.pdf`, or opens in the browser with `inline=true` |
| POST | `/api/invoices/{invoiceId}/cancel` | `{"reason": "..."}` (required) |

Issue body: **`invoiceDate`**, **`exShowroomPrice`** (includes GST), **`gstRate`** (5 for electric scooters),
`registrationCharges`, `insuranceAmount`, `accessoriesAmount`, `discount`, `paymentMode`, `remarks`.

- Numbers look like `MEV/2026-27/0001` and restart at 0001 every financial year (April–March).
- Taxable value = ex-showroom ÷ (1 + rate/100); the GST in the price is split equally into CGST and SGST
  (intra-state sale). Grand total = ex-showroom + registration + insurance + accessories − discount.
- The PDF carries the showroom header (`srms.showroom.*` below), bill-to with S/O / W/O, vehicle details with HSN 8711 60,
  the price breakdown, amount in words, warranty dates and signature lines. Cancelled invoices print a CANCELLED watermark.

## Timeline

Every change above writes a timeline entry automatically (registered, profile updated, status changed,
address added/updated/removed, document uploaded/deleted, note added, vehicle added/updated/removed, invoice issued/cancelled).

## Configuration

| Property / env var | Default |
|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/srms?createDatabaseIfNotExist=true...` |
| `DB_USERNAME` / `DB_PASSWORD` | `root` / empty |
| `JPA_DDL_AUTO` | `update` (tables are created automatically in development) |
| `SRMS_DOCUMENTS_DIR` | `./data/customer-documents` |
| `SHOWROOM_NAME` | `Mahadev Electrical Vehicles` (printed on invoices) |
| `SHOWROOM_ADDRESS`, `SHOWROOM_PHONE`, `SHOWROOM_EMAIL`, `SHOWROOM_GSTIN` | not set: fill in before issuing real invoices |
| `SHOWROOM_STATE` / `SHOWROOM_STATE_CODE` | `Madhya Pradesh` / `23` |
