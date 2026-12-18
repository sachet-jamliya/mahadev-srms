import type { KycSlot } from '../customers/kyc'
import type { EmployeeDocumentType } from './types'

/** Photo and ID card sections on the employee form and page, in display order. All optional. */
export const EMPLOYEE_KYC_SLOTS: KycSlot<EmployeeDocumentType>[] = [
  { type: 'PHOTO', title: 'Photo', hint: 'Passport-size photo of the employee' },
  { type: 'AADHAAR_FRONT', title: 'Aadhaar card — front', hint: 'Side with photo and Aadhaar number' },
  { type: 'AADHAAR_BACK', title: 'Aadhaar card — back', hint: 'Side with the address' },
  { type: 'PAN_FRONT', title: 'PAN card — front', hint: 'Side with photo and PAN' },
]

/** "Ravi Kumar" -> "RK", shown when there is no photo. */
export function initials(name: string): string {
  return name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase())
    .join('')
}

/** Value of the mechanic dropdown that means "type a name". */
export const TYPED_NAME = 'typed'

export interface MechanicChoice {
  /** Employee id, TYPED_NAME, or '' for none. */
  choice: string
  /** The typed name, used only with TYPED_NAME. */
  name: string
}

/** Starting value from a saved job: its employee, else its typed name (older jobs), else none. */
export function mechanicChoiceOf(job?: { mechanicId: number | null; mechanicName: string | null }): MechanicChoice {
  if (job?.mechanicId != null) return { choice: String(job.mechanicId), name: '' }
  if (job?.mechanicName) return { choice: TYPED_NAME, name: job.mechanicName }
  return { choice: '', name: '' }
}

/** What to send: an employee id, or a typed name with no employee. */
export function mechanicInput(m: MechanicChoice): { mechanicId: number | null; mechanicName: string | null } {
  if (m.choice === TYPED_NAME) return { mechanicId: null, mechanicName: m.name.trim() || null }
  return { mechanicId: m.choice ? Number(m.choice) : null, mechanicName: null }
}
