/** Mirrors the backend workshop DTOs (com.mahadev.srms.workshop.dto). */
import type { SoldBy } from '../vehicles/types'

export type JobStatus = 'OPEN' | 'IN_PROGRESS' | 'READY' | 'DELIVERED' | 'CANCELLED'
export type JobType = 'FREE_SERVICE' | 'PAID_SERVICE' | 'REPAIR' | 'WARRANTY_CLAIM' | 'ACCIDENT'

export interface ServiceJob {
  id: number
  /** e.g. SRV/2026-27/0001 */
  jobNumber: string
  status: JobStatus
  /** Statuses the job can be moved to now. */
  nextStatuses: JobStatus[]
  type: JobType
  freeServiceNumber: number | null
  dateIn: string
  odometerKm: number | null
  complaints: string
  workDone: string | null
  mechanicName: string | null
  /** Set when the mechanic was picked from the employees. */
  mechanicId: number | null
  promisedDate: string | null
  /** Entered per job (a free service starts at the usual rate); no GST on service. */
  labourCharge: number | null
  parts: ServicePart[]
  /** Warranty parts count as 0. */
  partsTotal: number
  /** Labour + parts; no GST on service. */
  totalAmount: number
  readyAt: string | null
  deliveredAt: string | null
  cancelledAt: string | null
  cancelReason: string | null
  customer: { id: number; customerCode: string; fullName: string; primaryMobile: string }
  vehicle: { id: number; modelName: string; color: string | null; chassisNumber: string; registrationNumber: string | null; soldBy: SoldBy }
  /** Add ?inline=true to open in the browser. */
  jobCardPdfUrl: string
  /** Service bill (work done, labour, parts, total); null until the job is ready. */
  billPdfUrl: string | null
  createdAt: string
}

export interface ServicePart {
  id: number
  name: string
  partNumber: string | null
  quantity: number
  unitPrice: number
  /** Replaced under warranty: listed at ₹0. */
  underWarranty: boolean
  amount: number
}

export type ServicePartInput = Pick<ServicePart, 'name' | 'partNumber' | 'quantity' | 'unitPrice' | 'underWarranty'>

export interface ServiceJobInput {
  type: JobType
  /** Leave null for a free service to take the next unused one. */
  freeServiceNumber: number | null
  dateIn: string
  odometerKm: number | null
  complaints: string
  mechanicName: string | null
  mechanicId: number | null
  promisedDate: string | null
  labourCharge: number | null
  parts: ServicePartInput[]
}

export interface ServiceJobUpdate {
  odometerKm: number | null
  complaints: string
  workDone: string | null
  mechanicName: string | null
  mechanicId: number | null
  promisedDate: string | null
  labourCharge: number | null
  parts: ServicePartInput[]
}

export interface JobLink {
  id: number
  jobNumber: string
}

export interface VehicleServiceStatus {
  soldBy: SoldBy
  purchaseDate: string
  vehicleWarranty: { validUntil: string | null; valid: boolean }
  batteryWarranty: { validUntil: string | null; valid: boolean }
  freeServices: { number: number; dueDate: string; status: 'USED' | 'DUE' | 'UPCOMING'; job: JobLink | null }[]
  /** Lowest free service not used yet; null when none is left or the scooter was bought outside. */
  nextFreeService: number | null
  freeServiceLabourCharge: number
  /** The job the scooter is in the workshop for right now. */
  activeJob: JobLink | null
}
