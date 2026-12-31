import type { Role } from '../auth/types'

export interface UserAccount {
  id: number
  username: string
  fullName: string
  role: Role
  active: boolean
  /** Locked for a while after too many wrong passwords. */
  locked: boolean
  lastLoginAt: string | null
  employeeId: number | null
  employeeCode: string | null
  employeeName: string | null
}

export interface UserUpdateInput {
  fullName: string
  role: Role
  employeeId: number | null
  active: boolean
}

export interface UserCreateInput {
  username: string
  fullName: string
  role: Role
  employeeId: number | null
  password: string
}
