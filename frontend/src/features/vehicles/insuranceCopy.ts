/** Same limits the backend enforces, checked before uploading so mistakes show at once. */
export const MAX_INSURANCE_COPY_BYTES = 5 * 1024 * 1024

export function insuranceCopyProblem(file: File): string | null {
  const isPdf = file.type === 'application/pdf' || file.name.toLowerCase().endsWith('.pdf')
  if (!isPdf) return 'Only PDF files can be uploaded.'
  if (file.size === 0) return 'The file is empty.'
  if (file.size > MAX_INSURANCE_COPY_BYTES) return 'The PDF must be 5 MB or smaller.'
  return null
}

export function fileSize(bytes: number): string {
  return bytes >= 1024 * 1024 ? `${(bytes / (1024 * 1024)).toFixed(1)} MB` : `${Math.max(1, Math.round(bytes / 1024))} KB`
}
