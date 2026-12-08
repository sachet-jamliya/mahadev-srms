import { api } from '../../lib/api'
import type { ChangePasswordInput, CurrentUser, LoginInput } from './types'

export const authApi = {
  me: () => api.get<CurrentUser>('/auth/me'),
  login: (input: LoginInput) => api.post<CurrentUser>('/auth/login', input),
  logout: () => api.post<void>('/auth/logout'),
  changePassword: (input: ChangePasswordInput) => api.post<void>('/auth/change-password', input),
}
