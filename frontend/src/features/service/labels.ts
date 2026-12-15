import type { JobStatus, JobType, ServiceJob } from './types'

export const JOB_STATUS_LABELS: Record<JobStatus, string> = {
  OPEN: 'Open',
  IN_PROGRESS: 'In progress',
  READY: 'Ready',
  DELIVERED: 'Delivered',
  CANCELLED: 'Cancelled',
}

export const JOB_STATUS_TONES: Record<JobStatus, 'green' | 'slate' | 'blue' | 'red'> = {
  OPEN: 'blue',
  IN_PROGRESS: 'blue',
  READY: 'green',
  DELIVERED: 'slate',
  CANCELLED: 'red',
}

/** Button text for moving a job to each status. */
export const MOVE_LABELS: Record<JobStatus, string> = {
  OPEN: 'Back to open',
  IN_PROGRESS: 'Start work',
  READY: 'Mark ready',
  DELIVERED: 'Deliver to customer',
  CANCELLED: 'Cancel job',
}

export const JOB_TYPE_LABELS: Record<JobType, string> = {
  FREE_SERVICE: 'Free service',
  PAID_SERVICE: 'Paid service',
  REPAIR: 'Repair',
  WARRANTY_CLAIM: 'Warranty claim',
  ACCIDENT: 'Accident repair',
}

export function jobTypeLabel(job: Pick<ServiceJob, 'type' | 'freeServiceNumber'>) {
  return job.type === 'FREE_SERVICE' ? `Free service ${job.freeServiceNumber}` : JOB_TYPE_LABELS[job.type]
}
