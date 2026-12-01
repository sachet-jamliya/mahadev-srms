/** Mirrors the backend vehicle DTOs (com.mahadev.srms.vehicle.dto). */

export type VehicleCategory = 'RTO' | 'NON_RTO'
export type SpeedMode = 'ECONOMY' | 'CITY' | 'POWER'
export type BatteryType = 'LITHIUM_ION' | 'LFP' | 'LEAD_ACID' | 'OTHER'
export type VehicleStatus = 'ACTIVE' | 'TRANSFERRED' | 'SCRAPPED'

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
  status: VehicleStatus
  remarks: string | null
  createdAt: string
  updatedAt: string
}

/** Request body: every Vehicle field except the server-managed ones. */
export type VehicleInput = Omit<Vehicle, 'id' | 'owner' | 'modelName' | 'createdAt' | 'updatedAt'>
