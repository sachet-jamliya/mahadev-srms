import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, type PageResponse } from '../../lib/api'
import type { Invoice, InvoiceInput, InvoiceLink, InvoiceStatus, MailLog } from './types'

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

/**
 * Emails of an invoice, newest first. The first mail is sent in the background just after the invoice is issued,
 * so keep checking while it is being sent, or for the first minute when nothing is logged yet.
 */
export function useInvoiceMails(invoiceId: number, issuedAt: string) {
  return useQuery({
    queryKey: ['invoices', 'mails', invoiceId],
    queryFn: () => api.get<MailLog[]>(`/invoices/${invoiceId}/mails`),
    refetchInterval: (query) => {
      const latest = query.state.data?.[0]
      if (latest?.status === 'PENDING') return 2000
      const justIssued = Date.now() - new Date(issuedAt).getTime() < 60_000
      return !latest && justIssued ? 2000 : false
    },
  })
}

export function useSendInvoiceMail(invoiceId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: () => api.post<MailLog>(`/invoices/${invoiceId}/mails`),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['invoices', 'mails', invoiceId] }),
  })
}
