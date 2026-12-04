import { createContext, useContext } from 'react'
import type { CurrentUser, LoginInput } from './types'

export interface AuthState {
  /** undefined while the first /me check is running, null when logged out. */
  user: CurrentUser | null | undefined
  login: (input: LoginInput) => Promise<CurrentUser>
  logout: () => Promise<void>
}

export const AuthContext = createContext<AuthState | null>(null)

export function useAuth(): AuthState {
  const auth = useContext(AuthContext)
  if (!auth) throw new Error('useAuth must be used inside <AuthProvider>')
  return auth
}
