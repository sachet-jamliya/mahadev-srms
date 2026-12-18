import type { KycDocumentType } from './types'

export interface KycSlot<T extends string = KycDocumentType> {
  type: T
  title: string
  hint: string
}

/** The three optional KYC photo sections on the customer form, in display order. */
export const KYC_SLOTS: KycSlot[] = [
  { type: 'AADHAAR_FRONT', title: 'Aadhaar card — front', hint: 'Side with photo and Aadhaar number' },
  { type: 'AADHAAR_BACK', title: 'Aadhaar card — back', hint: 'Side with the address' },
  { type: 'PAN_FRONT', title: 'PAN card — front', hint: 'Side with photo and PAN' },
]

export const MAX_KYC_BYTES = 5 * 1024 * 1024

/** Same rules the backend enforces, checked as soon as a file is picked. */
export function kycPhotoProblem(file: File): string | null {
  const name = file.name.toLowerCase()
  const isImage =
    ['image/jpeg', 'image/jpg', 'image/png'].includes(file.type) || /\.(jpe?g|png)$/.test(name)
  if (!isImage) return 'Only JPEG, JPG or PNG images can be uploaded.'
  if (file.size === 0) return 'The file is empty.'
  if (file.size > MAX_KYC_BYTES) return 'The image must be 5 MB or smaller.'
  return null
}

/** What the form will do with one KYC section when it is saved. */
export interface KycChange {
  file: File | null
  remove: boolean
  problem: string | null
}

export const NO_KYC_CHANGE: KycChange = { file: null, remove: false, problem: null }
