import type { BatteryType, SpeedMode, VehicleCategory } from '../vehicles/types'

/** Mirrors VehicleModelResponse: a scooter model onboarded once and picked when selling. */
export interface VehicleModel {
  id: number
  name: string
  category: VehicleCategory
  colours: string[]
  speedModes: SpeedMode[]
  batteryType: BatteryType | null
  batteryCapacityKwh: number | null
  batteryVoltage: number | null
  motorPowerWatts: number | null
  rangeKm: number | null
  topSpeedKmph: number | null
  exShowroomPrice: number | null
  vehicleWarrantyMonths: number | null
  batteryWarrantyMonths: number | null
  active: boolean
  remarks: string | null
  scootersSold: number
  createdAt: string
  updatedAt: string
}

export type VehicleModelInput = Omit<VehicleModel, 'id' | 'active' | 'scootersSold' | 'createdAt' | 'updatedAt'>
