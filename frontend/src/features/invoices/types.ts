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
  paymentMode: string | null
  remarks: string | null
  cancelledAt: string | null
  cancelReason: string | null
  /** e.g. /api/invoices/7/pdf */
  pdfUrl: string
  createdAt: string
}

export interface InvoiceInput {
  invoiceDate: string
  exShowroomPrice: number | null
  gstRate: number | null
  registrationCharges: number | null
  insuranceAmount: number | null
  accessoriesAmount: number | null
  discount: number | null
  paymentMode: string | null
  remarks: string | null
}

export interface InvoiceLink {
  id: number
  invoiceNumber: string
  invoiceDate: string
  modelName: string
  grandTotal: number
  pdfUrl: string
}

export const PAYMENT_MODES = ['Cash', 'UPI', 'Card', 'Bank transfer', 'Cheque', 'Finance'] as const

/** Same split as the backend: the ex-showroom price includes GST, shared equally as CGST and SGST. */
export function gstBreakdown(price: number, rate: number) {
  const round = (n: number) => Math.round((n + Number.EPSILON) * 100) / 100
  const taxable = round(price / (1 + rate / 100))
  const gst = round(price - taxable)
  const cgst = round(gst / 2)
  return { taxable, cgst, sgst: round(gst - cgst) }
}
