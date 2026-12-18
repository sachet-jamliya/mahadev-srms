/** Mirrors the backend employee DTOs (com.mahadev.srms.employee.dto). */
import type { RelationType } from '../customers/types'

export type Designation = 'OWNER' | 'MANAGER' | 'SALES_EXECUTIVE' | 'MECHANIC' | 'ACCOUNTANT' | 'HELPER'
export type EmployeeStatus = 'ACTIVE' | 'LEFT'
export type Gender = 'MALE' | 'FEMALE' | 'OTHER'
export type EmployeeDocumentType = 'PHOTO' | 'AADHAAR_FRONT' | 'AADHAAR_BACK' | 'PAN_FRONT'

export const DESIGNATIONS: { value: Designation; label: string }[] = [
  { value: 'OWNER', label: 'Owner' },
  { value: 'MANAGER', label: 'Manager' },
  { value: 'SALES_EXECUTIVE', label: 'Sales Executive' },
  { value: 'MECHANIC', label: 'Mechanic' },
  { value: 'ACCOUNTANT', label: 'Accountant' },
  { value: 'HELPER', label: 'Helper' },
]

export function designationLabel(value: Designation): string {
  return DESIGNATIONS.find((d) => d.value === value)?.label ?? value
}

export interface Employee {
  id: number
  /** e.g. EMP-0001 */
  employeeCode: string
  fullName: string
  relationType: RelationType | null
  relativeName: string | null
  gender: Gender | null
  dateOfBirth: string | null
  primaryMobile: string
  alternateMobile: string | null
  email: string | null
  addressLine1: string | null
  addressLine2: string | null
  city: string | null
  state: string | null
  pinCode: string | null
  emergencyContactName: string | null
  emergencyContactMobile: string | null
  designation: Designation
  joiningDate: string
  monthlySalary: number | null
  status: EmployeeStatus
  leavingDate: string | null
  leavingReason: string | null
  remarks: string | null
  /** PDF; add ?inline=true to view it in the browser. */
  joiningLetterUrl: string
  /** Only once the employee is marked as left. */
  relievingLetterUrl: string | null
  photoUrl: string | null
  createdAt: string
}

export type EmployeeInput = Omit<
  Employee,
  'id' | 'employeeCode' | 'status' | 'leavingDate' | 'leavingReason' | 'joiningLetterUrl' | 'relievingLetterUrl' | 'photoUrl' | 'createdAt'
>

export interface EmployeeSearch {
  q?: string
  status?: EmployeeStatus | ''
  designation?: Designation | ''
  page?: number
  size?: number
}

/** An active employee, for the "Sold by" and "Mechanic" dropdowns. */
export interface EmployeeOption {
  id: number
  employeeCode: string
  fullName: string
  designation: Designation
}

export interface EmployeeDocument {
  id: number
  documentType: EmployeeDocumentType
  /** e.g. EMP-0001_Ravi-Kumar_Photo_20261218-101500.jpg */
  fileName: string
  originalFileName: string
  contentType: string
  fileSize: number
  uploadedAt: string
  downloadUrl: string
}

export interface EmployeeWork {
  scootersSold: number
  serviceJobs: number
  recentSales: {
    invoiceId: number
    invoiceNumber: string
    invoiceDate: string
    status: string
    customerId: number
    customerName: string
    modelName: string
  }[]
  recentJobs: { jobId: number; jobNumber: string; dateIn: string; status: string; customerName: string; modelName: string }[]
}
