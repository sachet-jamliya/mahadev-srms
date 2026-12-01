import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../../lib/api'
import type { VehicleModel, VehicleModelInput } from './types'

const ALL = ['vehicle-models'] as const

export function useVehicleModels(activeOnly = false) {
  return useQuery({
    queryKey: [...ALL, { activeOnly }],
    queryFn: () => api.get<VehicleModel[]>('/vehicle-models', { activeOnly }),
  })
}

export function useVehicleModel(id?: number) {
  return useQuery({
    queryKey: [...ALL, id],
    queryFn: () => api.get<VehicleModel>(`/vehicle-models/${id}`),
    enabled: id !== undefined,
  })
}

export function useSaveVehicleModel(id?: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (input: VehicleModelInput) =>
      id ? api.put<VehicleModel>(`/vehicle-models/${id}`, input) : api.post<VehicleModel>('/vehicle-models', input),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ALL }),
  })
}

export function useSetVehicleModelActive() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, active }: { id: number; active: boolean }) =>
      api.patch<VehicleModel>(`/vehicle-models/${id}/status`, { active }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ALL }),
  })
}
