import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../../lib/api'
import type { UserAccount, UserCreateInput, UserUpdateInput } from './types'

const USERS = ['users'] as const

export function useUsers() {
  return useQuery({ queryKey: USERS, queryFn: () => api.get<UserAccount[]>('/users') })
}

export function useCreateUser() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (input: UserCreateInput) => api.post<UserAccount>('/users', input),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: USERS }),
  })
}

export function useUpdateUser() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, input }: { id: number; input: UserUpdateInput }) => api.put<UserAccount>(`/users/${id}`, input),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: USERS }),
  })
}

export function useResetPassword() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, newPassword }: { id: number; newPassword: string }) => api.post<void>(`/users/${id}/reset-password`, { newPassword }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: USERS }),
  })
}
