# Customer Management API

Base URL: `http://localhost:8080`. All bodies are JSON unless noted. Errors use RFC 9457 problem JSON
(`title`, `status`, `detail`, plus `errors` per field for validation failures).

| Status | Meaning |
|---|---|
| 400 | Validation failed (see `errors`) |
| 404 | Customer / record not found (or it belongs to another customer) |
| 409 | Duplicate value, e.g. mobile number already used |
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
  "email": "rahul@gmail.com",
  "customerType": "INDIVIDUAL",
  "address": { "line1": "12 MG Road", "city": "Indore", "state": "Madhya Pradesh", "pinCode": "452001" }
}
```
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
`GST_CERTIFICATE`, `OTHER`. Files are stored under `srms.storage.customer-documents-dir` with generated names.

## Notes

| Method | Path |
|---|---|
| GET / POST | `/api/customers/{id}/notes` (`{"content":"...","createdBy":"..."}`) |
| DELETE | `/api/customers/{id}/notes/{noteId}` |

## Timeline

Every change above writes a timeline entry automatically (registered, profile updated, status changed,
address added/updated/removed, document uploaded/deleted, note added).

## Configuration

| Property / env var | Default |
|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/srms?createDatabaseIfNotExist=true...` |
| `DB_USERNAME` / `DB_PASSWORD` | `root` / empty |
| `JPA_DDL_AUTO` | `update` (tables are created automatically in development) |
| `SRMS_DOCUMENTS_DIR` | `./data/customer-documents` |
