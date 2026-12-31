import type { ReactNode } from 'react'
import { Link, Navigate } from 'react-router'
import { useAuth } from './AuthContext'
import { HOME, roleCan, type Permission } from './permissions'

/** Shows a screen only to roles that may use it. Used inside RequireAuth, so there is always a user. */
export function RequirePermission({ permission, children }: { permission: Permission; children: ReactNode }) {
  const { user } = useAuth()
  if (!user) return null
  if (roleCan(user.role, permission)) return children
  return (
    <div className="mx-auto max-w-md py-20 text-center">
      <h1 className="text-xl font-semibold">No access</h1>
      <p className="mt-2 text-sm text-slate-500">Your login is not allowed to open this page. Ask the owner if you need it.</p>
      <Link to={HOME[user.role]} className="mt-6 inline-block text-sm font-medium text-brand-700 hover:underline">
        Go to my start page
      </Link>
    </div>
  )
}

/** The "/" page: the dashboard for the owner; staff go on to their own start page. */
export function Home({ dashboard }: { dashboard: ReactNode }) {
  const { user } = useAuth()
  if (!user) return null
  return roleCan(user.role, 'dashboard') ? dashboard : <Navigate to={HOME[user.role]} replace />
}
