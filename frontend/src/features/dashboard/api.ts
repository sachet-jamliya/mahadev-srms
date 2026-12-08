import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { api } from '../../lib/api'
import type { Dashboard, DashboardRange } from './types'

export function useDashboard(range: DashboardRange) {
  return useQuery({
    queryKey: ['dashboard', range],
    queryFn: () => api.get<Dashboard>('/dashboard', { range }),
    placeholderData: keepPreviousData,
    // Figures change with every customer, scooter and invoice saved elsewhere; always refresh on opening the page.
    staleTime: 0,
  })
}
