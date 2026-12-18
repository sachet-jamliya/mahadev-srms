import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, type PageResponse } from '../../lib/api'
import type { Employee, EmployeeDocument, EmployeeInput, EmployeeOption, EmployeeSearch, EmployeeStatus, EmployeeWork } from './types'

export const employeeKeys = {
  all: ['employees'] as const,
  list: (search: EmployeeSearch) => ['employees', 'list', search] as const,
  active: ['employees', 'active'] as const,
  detail: (id: number) => ['employees', id] as const,
  documents: (id: number) => ['employees', id, 'documents'] as const,
  work: (id: number) => ['employees', id, 'work'] as const,
}

export function useEmployees(search: EmployeeSearch) {
  return useQuery({
    queryKey: employeeKeys.list(search),
    queryFn: () =>
      api.get<PageResponse<Employee>>('/employees', {
        q: search.q?.trim(),
        status: search.status,
        designation: search.designation,
        page: search.page,
        size: search.size,
        sort: 'fullName,asc',
      }),
    placeholderData: keepPreviousData,
  })
}

/** Active employees for the "Sold by" and "Mechanic" dropdowns. */
export function useActiveEmployees() {
  return useQuery({
    queryKey: employeeKeys.active,
    queryFn: () => api.get<EmployeeOption[]>('/employees/active'),
    staleTime: 60_000,
  })
}

export function useEmployee(id: number) {
  return useQuery({
    queryKey: employeeKeys.detail(id),
    queryFn: () => api.get<Employee>(`/employees/${id}`),
    enabled: id > 0,
  })
}

export function useEmployeeDocuments(id: number) {
  return useQuery({
    queryKey: employeeKeys.documents(id),
    queryFn: () => api.get<EmployeeDocument[]>(`/employees/${id}/documents`),
    enabled: id > 0,
  })
}

export function useEmployeeWork(id: number) {
  return useQuery({
    queryKey: employeeKeys.work(id),
    queryFn: () => api.get<EmployeeWork>(`/employees/${id}/work`),
  })
}

function useInvalidateEmployees() {
  const queryClient = useQueryClient()
  return () => queryClient.invalidateQueries({ queryKey: employeeKeys.all })
}

export function useSaveEmployee(id?: number) {
  const invalidate = useInvalidateEmployees()
  return useMutation({
    mutationFn: (input: EmployeeInput) => (id ? api.put<Employee>(`/employees/${id}`, input) : api.post<Employee>('/employees', input)),
    onSuccess: invalidate,
  })
}

export function useChangeEmployeeStatus(id: number) {
  const invalidate = useInvalidateEmployees()
  return useMutation({
    mutationFn: (input: { status: EmployeeStatus; leavingDate?: string; reason?: string | null }) =>
      api.patch<Employee>(`/employees/${id}/status`, input),
    onSuccess: invalidate,
  })
}

export function useUploadEmployeeDocument() {
  const invalidate = useInvalidateEmployees()
  return useMutation({
    mutationFn: ({ employeeId, documentType, file }: { employeeId: number; documentType: string; file: File }) => {
      const body = new FormData()
      body.append('file', file)
      body.append('documentType', documentType)
      return api.post<EmployeeDocument>(`/employees/${employeeId}/documents`, body)
    },
    onSuccess: invalidate,
  })
}

export function useDeleteEmployeeDocument() {
  const invalidate = useInvalidateEmployees()
  return useMutation({
    mutationFn: ({ employeeId, documentId }: { employeeId: number; documentId: number }) =>
      api.delete(`/employees/${employeeId}/documents/${documentId}`),
    onSuccess: invalidate,
  })
}
