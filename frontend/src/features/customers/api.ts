import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, type PageResponse } from '../../lib/api'
import type {
  Activity,
  Address,
  AddressInput,
  Customer,
  CustomerCreateInput,
  CustomerDocument,
  CustomerProfileInput,
  CustomerSearch,
  CustomerStatus,
  Note,
} from './types'

export const customerKeys = {
  all: ['customers'] as const,
  list: (search: CustomerSearch) => ['customers', 'list', search] as const,
  detail: (id: number) => ['customers', id] as const,
  addresses: (id: number) => ['customers', id, 'addresses'] as const,
  notes: (id: number) => ['customers', id, 'notes'] as const,
  timeline: (id: number) => ['customers', id, 'timeline'] as const,
  documents: (id: number) => ['customers', id, 'documents'] as const,
}

export function useCustomers(search: CustomerSearch) {
  return useQuery({
    queryKey: customerKeys.list(search),
    queryFn: () =>
      api.get<PageResponse<Customer>>('/customers', {
        q: search.q?.trim(),
        status: search.status,
        type: search.type,
        page: search.page,
        size: search.size,
        sort: 'id,desc',
      }),
    placeholderData: keepPreviousData,
  })
}

export function useCustomer(id: number) {
  return useQuery({
    queryKey: customerKeys.detail(id),
    queryFn: () => api.get<Customer>(`/customers/${id}`),
    // 0 / NaN means "no customer" (e.g. an optional filter), so don't request it.
    enabled: id > 0,
  })
}

export function useAddresses(id: number) {
  return useQuery({
    queryKey: customerKeys.addresses(id),
    queryFn: () => api.get<Address[]>(`/customers/${id}/addresses`),
  })
}

export function useNotes(id: number) {
  return useQuery({
    queryKey: customerKeys.notes(id),
    queryFn: () => api.get<Note[]>(`/customers/${id}/notes`),
  })
}

export function useTimeline(id: number) {
  return useQuery({
    queryKey: customerKeys.timeline(id),
    queryFn: () => api.get<PageResponse<Activity>>(`/customers/${id}/timeline`, { size: 50 }),
  })
}

/** Any change to a customer can touch the profile, list rows and the timeline, so refresh them all. */
function useInvalidateCustomer() {
  const queryClient = useQueryClient()
  return () => queryClient.invalidateQueries({ queryKey: customerKeys.all })
}

export function useCreateCustomer() {
  const invalidate = useInvalidateCustomer()
  return useMutation({
    mutationFn: (input: CustomerCreateInput) => api.post<Customer>('/customers', input),
    onSuccess: invalidate,
  })
}

export function useUpdateCustomer(id: number) {
  const invalidate = useInvalidateCustomer()
  return useMutation({
    mutationFn: (input: CustomerProfileInput) => api.put<Customer>(`/customers/${id}`, input),
    onSuccess: invalidate,
  })
}

export function useChangeStatus(id: number) {
  const invalidate = useInvalidateCustomer()
  return useMutation({
    mutationFn: (input: { status: CustomerStatus; reason?: string }) =>
      api.patch<Customer>(`/customers/${id}/status`, input),
    onSuccess: invalidate,
  })
}

export function useSaveAddress(customerId: number) {
  const invalidate = useInvalidateCustomer()
  return useMutation({
    mutationFn: ({ addressId, input }: { addressId?: number; input: AddressInput }) =>
      addressId
        ? api.put<Address>(`/customers/${customerId}/addresses/${addressId}`, input)
        : api.post<Address>(`/customers/${customerId}/addresses`, input),
    onSuccess: invalidate,
  })
}

export function useDeleteAddress(customerId: number) {
  const invalidate = useInvalidateCustomer()
  return useMutation({
    mutationFn: (addressId: number) => api.delete(`/customers/${customerId}/addresses/${addressId}`),
    onSuccess: invalidate,
  })
}

export function useCustomerDocuments(id: number) {
  return useQuery({
    queryKey: customerKeys.documents(id),
    queryFn: () => api.get<CustomerDocument[]>(`/customers/${id}/documents`),
    enabled: id > 0,
  })
}

export function useUploadDocument() {
  const invalidate = useInvalidateCustomer()
  return useMutation({
    mutationFn: ({ customerId, documentType, file }: { customerId: number; documentType: string; file: File }) => {
      const body = new FormData()
      body.append('file', file)
      body.append('documentType', documentType)
      return api.post<CustomerDocument>(`/customers/${customerId}/documents`, body)
    },
    onSuccess: invalidate,
  })
}

export function useDeleteDocument() {
  const invalidate = useInvalidateCustomer()
  return useMutation({
    mutationFn: ({ customerId, documentId }: { customerId: number; documentId: number }) =>
      api.delete(`/customers/${customerId}/documents/${documentId}`),
    onSuccess: invalidate,
  })
}

export function useAddNote(customerId: number) {
  const invalidate = useInvalidateCustomer()
  return useMutation({
    mutationFn: (content: string) => api.post<Note>(`/customers/${customerId}/notes`, { content }),
    onSuccess: invalidate,
  })
}

export function useDeleteNote(customerId: number) {
  const invalidate = useInvalidateCustomer()
  return useMutation({
    mutationFn: (noteId: number) => api.delete(`/customers/${customerId}/notes/${noteId}`),
    onSuccess: invalidate,
  })
}
