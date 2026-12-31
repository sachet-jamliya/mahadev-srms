export type Role = 'ADMIN' | 'SALES' | 'MECHANIC'

export interface CurrentUser {
  id: number
  username: string
  fullName: string
  role: Role
}

export interface LoginInput {
  username: string
  password: string
}

export interface ChangePasswordInput {
  currentPassword: string
  newPassword: string
}
