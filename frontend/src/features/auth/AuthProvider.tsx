import { useQueryClient } from '@tanstack/react-query'
import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { ApiError, UNAUTHORIZED_EVENT } from '../../lib/api'
import { authApi } from './api'
import { AuthContext, type AuthState } from './AuthContext'
import type { CurrentUser, LoginInput } from './types'

/** Knows who is logged in. Asks the backend once on start-up and drops the user whenever a call returns 401. */
export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient()
  const [user, setUser] = useState<CurrentUser | null | undefined>(undefined)

  useEffect(() => {
    let cancelled = false
    authApi
      .me()
      .then((me) => !cancelled && setUser(me))
      .catch((error) => {
        if (cancelled) return
        // Not logged in (401) or the server is down: either way, show the login page.
        setUser(null)
        if (!(error instanceof ApiError)) console.error(error)
      })
    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    const onUnauthorized = () => {
      setUser(null)
      queryClient.clear()
    }
    window.addEventListener(UNAUTHORIZED_EVENT, onUnauthorized)
    return () => window.removeEventListener(UNAUTHORIZED_EVENT, onUnauthorized)
  }, [queryClient])

  const login = useCallback(async (input: LoginInput) => {
    const me = await authApi.login(input)
    queryClient.clear()
    setUser(me)
    return me
  }, [queryClient])

  const logout = useCallback(async () => {
    try {
      await authApi.logout()
    } finally {
      // Forget cached customers/invoices so the next person can't see them.
      queryClient.clear()
      setUser(null)
    }
  }, [queryClient])

  const value = useMemo<AuthState>(() => ({ user, login, logout }), [user, login, logout])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
