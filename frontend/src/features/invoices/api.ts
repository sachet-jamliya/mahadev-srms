import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, type PageResponse } from '../../lib/api'
import type { Invoice, InvoiceInput, InvoiceLink, InvoiceStatus } from './types'

export interface InvoiceSearch {
  q: string
  status: InvoiceStatus | ''
  customerId?: number
  from: string
  to: string
  page: number
  size: number
}

export function useInvoices(search: InvoiceSearch) {
  return useQuery({
    queryKey: ['invoices', 'list', search],
    queryFn: () =>
      api.get<PageResponse<Invoice>>('/invoices', {
        q: search.q.trim(),
        status: search.status,
        customerId: search.customerId,
        from: search.from,
        to: search.to,
        page: search.page,
        size: search.size,
      }),
    placeholderData: keepPreviousData,
  })
}

export function useVehicleInvoices(customerId: number, vehicleId: number) {
  return useQuery({
    queryKey: ['invoices', 'vehicle', vehicleId],
    queryFn: () => api.get<Invoice[]>(`/customers/${customerId}/vehicles/${vehicleId}/invoices`),
  })
}

/** Issued invoices for the customers on the current list page, in one request. */
export function useInvoicesByCustomers(customerIds: number[]) {
  return useQuery({
    queryKey: ['invoices', 'by-customers', customerIds],
    queryFn: () => api.get<Record<string, InvoiceLink[]>>('/invoices/by-customers', { customerIds: customerIds.join(',') }),
    enabled: customerIds.length > 0,
  })
}

function useInvalidateInvoices() {
  const queryClient = useQueryClient()
  return () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: ['invoices'] }),
      // The customer's timeline gains an entry.
      queryClient.invalidateQueries({ queryKey: ['customers'] }),
    ])
}

export function useIssueInvoice(customerId: number, vehicleId: number) {
  const invalidate = useInvalidateInvoices()
  return useMutation({
    mutationFn: (input: InvoiceInput) => api.post<Invoice>(`/customers/${customerId}/vehicles/${vehicleId}/invoices`, input),
    onSuccess: invalidate,
  })
}

export function useCancelInvoice() {
  const invalidate = useInvalidateInvoices()
  return useMutation({
    mutationFn: ({ id, reason }: { id: number; reason: string }) => api.post<Invoice>(`/invoices/${id}/cancel`, { reason }),
    onSuccess: invalidate,
  })
}
