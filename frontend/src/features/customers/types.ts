/** Mirrors the backend customer DTOs (com.mahadev.srms.customer.dto). */

export type CustomerType = 'INDIVIDUAL' | 'BUSINESS'
export type CustomerStatus = 'ACTIVE' | 'INACTIVE'
export type RelationType = 'FATHER' | 'HUSBAND'

export const RELATION_LABELS: Record<RelationType, { option: string; name: string; short: string }> = {
  FATHER: { option: 'Father', name: "Father's name", short: 'S/O, D/O' },
  HUSBAND: { option: 'Husband', name: "Husband's name", short: 'W/O' },
}

export type AddressType = 'HOME' | 'OFFICE' | 'BILLING' | 'SHIPPING' | 'OTHER'

export const ADDRESS_TYPES: AddressType[] = ['HOME', 'OFFICE', 'BILLING', 'SHIPPING', 'OTHER']

export interface Address {
  id: number
  addressType: AddressType
  line1: string
  line2: string | null
  landmark: string | null
  city: string
  state: string
  pinCode: string
  primary: boolean
}

export interface AddressInput {
  addressType: AddressType
  line1: string
  line2?: string | null
  landmark?: string | null
  city: string
  state: string
  pinCode: string
  primary?: boolean
}

export interface Customer {
  id: number
  customerCode: string
  fullName: string
  primaryMobile: string
  alternateMobile: string | null
  relationType: RelationType | null
  relativeName: string | null
  email: string | null
  dateOfBirth: string | null
  customerType: CustomerType
  businessName: string | null
  gstin: string | null
  status: CustomerStatus
  customerSince: string
  primaryAddress: Address | null
  createdAt: string
  updatedAt: string
}

export interface CustomerProfileInput {
  fullName: string
  primaryMobile: string
  alternateMobile: string | null
  relationType: RelationType | null
  relativeName: string | null
  email: string | null
  dateOfBirth: string | null
  customerType: CustomerType
  businessName: string | null
  gstin: string | null
  customerSince: string | null
}

export interface CustomerCreateInput extends CustomerProfileInput {
  address?: AddressInput | null
}

export interface Note {
  id: number
  content: string
  createdBy: string | null
  createdAt: string
}

export interface Activity {
  id: number
  activityType: string
  description: string
  occurredAt: string
  referenceType: string | null
  referenceId: number | null
}

export interface CustomerSearch {
  q?: string
  status?: CustomerStatus | ''
  type?: CustomerType | ''
  page: number
  size: number
}

/** The optional KYC photos taken at onboarding (images only, one of each per customer). */
export type KycDocumentType = 'AADHAAR_FRONT' | 'AADHAAR_BACK' | 'PAN_FRONT'

/** Mirrors DocumentResponse. */
export interface CustomerDocument {
  id: number
  documentType: string
  /** Meaningful stored name, also the download name, e.g. CUST-0001_Kavita-Patel_PAN-Card_20261201-163045.jpg */
  fileName: string
  /** Name the file had on the uploader's device. */
  originalFileName: string
  contentType: string
  fileSize: number
  remarks: string | null
  uploadedBy: string | null
  uploadedAt: string
  /** e.g. /api/customers/1/documents/4/download; add ?inline=true to show it in the browser */
  downloadUrl: string
}
