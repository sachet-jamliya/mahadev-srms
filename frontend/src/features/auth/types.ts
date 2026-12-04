export interface CurrentUser {
  id: number
  username: string
  fullName: string
  role: 'ADMIN'
}

export interface LoginInput {
  username: string
  password: string
}

export interface ChangePasswordInput {
  currentPassword: string
  newPassword: string
}
