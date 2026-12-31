import { useAuth } from './AuthContext'
import type { Role } from './types'

/**
 * Which screens and buttons each role gets. This only hides what a user can't use; the backend (SecurityConfig)
 * is what actually refuses it, so keep the two in step.
 */
const PERMISSIONS = {
  dashboard: ['ADMIN'],
  employees: ['ADMIN'],
  users: ['ADMIN'],
  /** Customers with their papers, adding and editing scooters. */
  customers: ['ADMIN', 'SALES'],
  invoices: ['ADMIN', 'SALES'],
  /** What a scooter was sold for, and its insurance papers. */
  salePrices: ['ADMIN', 'SALES'],
  cancelInvoices: ['ADMIN'],
  /** Work on a job card: details, parts, status. Everyone can see and open jobs. */
  workOnJobs: ['ADMIN', 'MECHANIC'],
  editModels: ['ADMIN'],
  /** Remove records and files, and deactivate customers. */
  remove: ['ADMIN'],
} satisfies Record<string, Role[]>

export type Permission = keyof typeof PERMISSIONS

export function roleCan(role: Role, permission: Permission): boolean {
  return (PERMISSIONS[permission] as Role[]).includes(role)
}

/** const can = useCan(); can('invoices') */
export function useCan(): (permission: Permission) => boolean {
  const { user } = useAuth()
  return (permission) => !!user && roleCan(user.role, permission)
}

/** Where each role starts after logging in. */
export const HOME: Record<Role, string> = { ADMIN: '/', SALES: '/customers', MECHANIC: '/service' }

export const ROLES: { value: Role; label: string; hint: string }[] = [
  { value: 'ADMIN', label: 'Owner', hint: 'Everything, including employees, salaries, dashboard and logins.' },
  { value: 'SALES', label: 'Sales', hint: 'Customers, KYC, scooters and invoices; can open service jobs. No deleting or cancelling invoices.' },
  { value: 'MECHANIC', label: 'Mechanic', hint: 'Service jobs and looking up scooters. No customer papers, sale prices or invoices.' },
]

export const roleLabel = (role: Role) => ROLES.find((r) => r.value === role)?.label ?? role
