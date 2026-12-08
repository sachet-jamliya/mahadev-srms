import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, type PageResponse } from '../../lib/api'
import type { InsuranceCopyLink, Vehicle, VehicleInput, VehicleStatus } from './types'

export const vehicleKeys = {
  // Nested under the customer so customer-wide invalidation (timeline etc.) also refreshes these.
  forCustomer: (customerId: number) => ['customers', customerId, 'vehicles'] as const,
  one: (customerId: number, vehicleId: number) => ['customers', customerId, 'vehicles', vehicleId] as const,
  search: (params: object) => ['vehicles', params] as const,
}

export function useCustomerVehicles(customerId: number) {
  return useQuery({
    queryKey: vehicleKeys.forCustomer(customerId),
    queryFn: () => api.get<Vehicle[]>(`/customers/${customerId}/vehicles`),
  })
}

/** Pass no vehicleId to skip loading (e.g. on the "add" form). */
export function useVehicle(customerId: number, vehicleId?: number) {
  return useQuery({
    queryKey: vehicleKeys.one(customerId, vehicleId ?? 0),
    queryFn: () => api.get<Vehicle>(`/customers/${customerId}/vehicles/${vehicleId}`),
    enabled: vehicleId !== undefined,
  })
}

export function useVehicleSearch(params: { q: string; status: VehicleStatus | ''; page: number; size: number }) {
  return useQuery({
    queryKey: vehicleKeys.search(params),
    queryFn: () =>
      api.get<PageResponse<Vehicle>>('/vehicles', {
        q: params.q.trim(),
        status: params.status,
        page: params.page,
        size: params.size,
      }),
    placeholderData: keepPreviousData,
  })
}

function useInvalidateVehicles(customerId: number) {
  const queryClient = useQueryClient()
  return () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: ['customers', customerId] }),
      queryClient.invalidateQueries({ queryKey: ['vehicles'] }),
    ])
}

export function useSaveVehicle(customerId: number, vehicleId?: number) {
  const invalidate = useInvalidateVehicles(customerId)
  return useMutation({
    mutationFn: (input: VehicleInput) =>
      vehicleId
        ? api.put<Vehicle>(`/customers/${customerId}/vehicles/${vehicleId}`, input)
        : api.post<Vehicle>(`/customers/${customerId}/vehicles`, input),
    onSuccess: invalidate,
  })
}

/** Insurance copies for the customers on the current list page, in one request. */
export function useInsuranceCopiesByCustomers(customerIds: number[]) {
  return useQuery({
    queryKey: ['vehicles', 'insurance-copies', customerIds],
    queryFn: () =>
      api.get<Record<string, InsuranceCopyLink[]>>('/vehicles/insurance-copies', { customerIds: customerIds.join(',') }),
    enabled: customerIds.length > 0,
  })
}

/** Uploads (or replaces) the customer's insurance policy copy (PDF) for a scooter. */
export function useUploadInsuranceCopy(customerId: number) {
  const invalidate = useInvalidateVehicles(customerId)
  return useMutation({
    mutationFn: ({ vehicleId, file }: { vehicleId: number; file: File }) => {
      const body = new FormData()
      body.append('file', file)
      return api.post<Vehicle>(`/customers/${customerId}/vehicles/${vehicleId}/insurance-copy`, body)
    },
    onSuccess: invalidate,
  })
}

export function useDeleteInsuranceCopy(customerId: number) {
  const invalidate = useInvalidateVehicles(customerId)
  return useMutation({
    mutationFn: (vehicleId: number) => api.delete(`/customers/${customerId}/vehicles/${vehicleId}/insurance-copy`),
    onSuccess: invalidate,
  })
}

export function useDeleteVehicle(customerId: number) {
  const queryClient = useQueryClient()
  const invalidate = useInvalidateVehicles(customerId)
  return useMutation({
    mutationFn: (vehicleId: number) => api.delete(`/customers/${customerId}/vehicles/${vehicleId}`),
    onSuccess: (_, vehicleId) => {
      // Drop the deleted vehicle's own query so it isn't refetched (and 404s) after we navigate away.
      queryClient.removeQueries({ queryKey: vehicleKeys.one(customerId, vehicleId) })
      return invalidate()
    },
  })
}
