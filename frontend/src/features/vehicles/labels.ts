import { formatDate } from '../../lib/format'
import type { BatteryType, SoldBy, SpeedMode, Vehicle, VehicleCategory, VehicleStatus } from './types'

export const CATEGORY_LABELS: Record<VehicleCategory, string> = {
  RTO: 'RTO',
  NON_RTO: 'Non-RTO',
}

export const SPEED_MODE_LABELS: Record<SpeedMode, string> = {
  ECONOMY: 'Economy',
  CITY: 'City',
  POWER: 'Power',
}

export const BATTERY_LABELS: Record<BatteryType, string> = {
  LITHIUM_ION: 'Lithium-ion (NMC)',
  LFP: 'Lithium iron phosphate (LFP)',
  LEAD_ACID: 'Lead acid',
  OTHER: 'Other',
}

export const STATUS_LABELS: Record<VehicleStatus, string> = {
  ACTIVE: 'With customer',
  TRANSFERRED: 'Transferred',
  SCRAPPED: 'Scrapped',
}

export const SOLD_BY_LABELS: Record<SoldBy, string> = {
  MAHADEV_EV: 'Sold by Mahadev EV',
  OUTSIDE: 'Outside',
}

export function vehicleTitle(v: Pick<Vehicle, 'modelName'>) {
  return v.modelName
}

const rupees = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 2 })

export function formatRupees(value: number | null) {
  return value == null ? '' : rupees.format(value)
}

/** "Valid till 01 Dec 2031" / "Expired 01 Dec 2025", with whether it has expired. */
export function validity(date: string | null): { text: string; expired: boolean } | null {
  if (!date) return null
  const expired = date < new Date().toLocaleDateString('en-CA')
  return { text: `${expired ? 'Expired' : 'Valid till'} ${formatDate(date)}`, expired }
}
