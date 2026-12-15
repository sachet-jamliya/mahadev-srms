import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, type PageResponse } from '../../lib/api'
import type { VehicleInput } from '../vehicles/types'
import type { JobStatus, JobType, ServiceJob, ServiceJobInput, ServiceJobUpdate, VehicleServiceStatus } from './types'

export interface ServiceJobSearch {
  q: string
  /** '' with active=true lists the jobs still in the workshop. */
  status: JobStatus | ''
  active: boolean
  type: JobType | ''
  page: number
  size: number
}

export function useServiceJobs(search: ServiceJobSearch) {
  return useQuery({
    queryKey: ['service-jobs', 'list', search],
    queryFn: () =>
      api.get<PageResponse<ServiceJob>>('/service-jobs', {
        q: search.q.trim(),
        status: search.status,
        active: search.active && !search.status ? 'true' : '',
        type: search.type,
        page: search.page,
        size: search.size,
      }),
    placeholderData: keepPreviousData,
  })
}

export function useServiceJobCounts() {
  return useQuery({
    queryKey: ['service-jobs', 'counts'],
    queryFn: () => api.get<Record<JobStatus, number>>('/service-jobs/counts'),
  })
}

export function useServiceJob(jobId: number) {
  return useQuery({
    queryKey: ['service-jobs', 'one', jobId],
    queryFn: () => api.get<ServiceJob>(`/service-jobs/${jobId}`),
  })
}

/** Nested under the customer and scooter so their invalidations refresh these too. */
export function useVehicleServiceJobs(customerId: number, vehicleId: number) {
  return useQuery({
    queryKey: ['customers', customerId, 'vehicles', vehicleId, 'service-jobs'],
    queryFn: () => api.get<ServiceJob[]>(`/customers/${customerId}/vehicles/${vehicleId}/service-jobs`),
  })
}

export function useVehicleServiceStatus(customerId: number, vehicleId: number, enabled = true) {
  return useQuery({
    queryKey: ['customers', customerId, 'vehicles', vehicleId, 'service-status'],
    queryFn: () => api.get<VehicleServiceStatus>(`/customers/${customerId}/vehicles/${vehicleId}/service-status`),
    enabled,
  })
}

function useInvalidateJobs() {
  const queryClient = useQueryClient()
  return () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: ['service-jobs'] }),
      // Scooter service history and the customer's timeline.
      queryClient.invalidateQueries({ queryKey: ['customers'] }),
      queryClient.invalidateQueries({ queryKey: ['vehicles'] }),
    ])
}

export function useOpenServiceJob() {
  const invalidate = useInvalidateJobs()
  return useMutation({
    mutationFn: ({ customerId, vehicleId, input }: { customerId: number; vehicleId: number; input: ServiceJobInput }) =>
      api.post<ServiceJob>(`/customers/${customerId}/vehicles/${vehicleId}/service-jobs`, input),
    onSuccess: invalidate,
  })
}

export interface QuickServiceJobInput {
  customerId: number | null
  customer: { fullName: string; primaryMobile: string } | null
  vehicle: Partial<VehicleInput>
  job: ServiceJobInput
}

/** Walk-in scooter not in the system yet: adds it (and a new customer if needed) and opens the job. */
export function useQuickOpenServiceJob() {
  const invalidate = useInvalidateJobs()
  return useMutation({
    mutationFn: (input: QuickServiceJobInput) => api.post<ServiceJob>('/service-jobs/quick-open', input),
    onSuccess: invalidate,
  })
}

export function useUpdateServiceJob(jobId: number) {
  const invalidate = useInvalidateJobs()
  return useMutation({
    mutationFn: (input: ServiceJobUpdate) => api.put<ServiceJob>(`/service-jobs/${jobId}`, input),
    onSuccess: invalidate,
  })
}

export function useChangeJobStatus(jobId: number) {
  const invalidate = useInvalidateJobs()
  return useMutation({
    mutationFn: (input: { status: JobStatus; reason?: string }) => api.post<ServiceJob>(`/service-jobs/${jobId}/status`, input),
    onSuccess: invalidate,
  })
}
