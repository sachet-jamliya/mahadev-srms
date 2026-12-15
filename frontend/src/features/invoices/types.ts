/** Mirrors the backend invoice DTOs (com.mahadev.srms.invoice.dto). */

export type InvoiceStatus = 'ISSUED' | 'CANCELLED'

export interface Invoice {
  id: number
  invoiceNumber: string
  invoiceDate: string
  status: InvoiceStatus
  customerId: number
  vehicleId: number
  customerCode: string
  customerName: string
  relationLabel: string | null
  relativeName: string | null
  customerMobile: string
  customerEmail: string | null
  businessName: string | null
  customerGstin: string | null
  billingAddress: string | null
  modelName: string
  color: string | null
  vehicleCategory: string | null
  manufactureYear: number | null
  chassisNumber: string
  motorNumber: string
  batteryNumber: string | null
  chargerNumber: string | null
  registrationNumber: string | null
  batteryDescription: string | null
  motorPowerWatts: number | null
  vehicleWarrantyUntil: string | null
  batteryWarrantyUntil: string | null
  exShowroomPrice: number
  gstRate: number
  taxableValue: number
  cgstAmount: number
  sgstAmount: number
  registrationCharges: number
  insuranceAmount: number
  accessoriesAmount: number
  discount: number
  grandTotal: number
  /** Printed on the customer copy (the grand total for invoices issued before on-road prices were entered). */
  onRoadPrice: number
  paymentMode: string | null
  remarks: string | null
  cancelledAt: string | null
  cancelReason: string | null
  /** RTO copy (ex-showroom price), e.g. /api/invoices/7/pdf?copy=RTO */
  rtoPdfUrl: string
  /** Customer copy (on-road price), e.g. /api/invoices/7/pdf?copy=CUSTOMER */
  customerPdfUrl: string
  createdAt: string
}

export interface InvoiceInput {
  invoiceDate: string
  /** Including GST; printed on the RTO copy. */
  exShowroomPrice: number | null
  /** Full price agreed with the customer; printed on the customer copy. */
  onRoadPrice: number | null
  paymentMode: string | null
  remarks: string | null
}

export interface InvoiceLink {
  id: number
  invoiceNumber: string
  invoiceDate: string
  modelName: string
  grandTotal: number
  rtoPdfUrl: string
  customerPdfUrl: string
}

export const PAYMENT_MODES = ['Cash', 'UPI', 'Card', 'Bank transfer', 'Cheque', 'Finance'] as const

/** One attempt to email the customer copy of an invoice. */
export interface MailLog {
  id: number
  type: 'INVOICE'
  invoiceId: number
  recipient: string | null
  subject: string
  status: 'PENDING' | 'SENT' | 'FAILED' | 'SKIPPED'
  error: string | null
  sentAt: string | null
  createdAt: string
}
