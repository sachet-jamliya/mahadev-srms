/** Mirrors the backend vehicle DTOs (com.mahadev.srms.vehicle.dto). */

export type VehicleCategory = 'RTO' | 'NON_RTO'
export type SpeedMode = 'ECONOMY' | 'CITY' | 'POWER'
export type BatteryType = 'LITHIUM_ION' | 'LFP' | 'LEAD_ACID' | 'OTHER'
export type VehicleStatus = 'ACTIVE' | 'TRANSFERRED' | 'SCRAPPED'
/** Who sold the scooter; the workshop also services Ampere scooters bought elsewhere. */
export type SoldBy = 'MAHADEV_EV' | 'OUTSIDE'

export interface VehicleOwner {
  id: number
  customerCode: string
  fullName: string
  primaryMobile: string
}

export interface Vehicle {
  id: number
  owner: VehicleOwner
  vehicleModelId: number | null
  /** The model's name when the scooter was sold, e.g. "Ampere Nexus IoT". */
  modelName: string
  color: string | null
  manufactureYear: number | null
  category: VehicleCategory
  speedModes: SpeedMode[]
  chassisNumber: string
  motorNumber: string
  registrationNumber: string | null
  keyNumber: string | null
  batteryNumber: string | null
  batteryType: BatteryType | null
  batteryCapacityKwh: number | null
  batteryVoltage: number | null
  chargerNumber: string | null
  motorPowerWatts: number | null
  rangeKm: number | null
  topSpeedKmph: number | null
  purchaseDate: string
  deliveryDate: string | null
  invoiceNumber: string | null
  exShowroomPrice: number | null
  onRoadPrice: number | null
  vehicleWarrantyUntil: string | null
  batteryWarrantyUntil: string | null
  insuranceProvider: string | null
  insurancePolicyNumber: string | null
  insuranceValidUntil: string | null
  /** The customer's insurance policy copy (PDF), if uploaded. */
  insuranceCopy: InsuranceCopy | null
  status: VehicleStatus
  remarks: string | null
  soldBy: SoldBy
  createdAt: string
  updatedAt: string
}

/** Request body: every Vehicle field except the server-managed ones. */
export type VehicleInput = Omit<Vehicle, 'id' | 'owner' | 'modelName' | 'insuranceCopy' | 'createdAt' | 'updatedAt'>

/** One scooter's insurance copy, as listed per customer for the customer list. */
export interface InsuranceCopyLink {
  vehicleId: number
  modelName: string
  chassisNumber: string
  fileName: string
  url: string
}

export interface InsuranceCopy {
  /** Meaningful stored name, also the download name, e.g. CUST-0001_Kavita-Patel_Insurance_MP09AB4321_20261201-163110.pdf */
  fileName: string
  /** Name the file had on the uploader's device. */
  originalFileName: string
  size: number
  uploadedAt: string
  /** e.g. /api/customers/1/vehicles/3/insurance-copy; add ?inline=true to open in the browser */
  url: string
}
