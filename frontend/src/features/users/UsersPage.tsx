import { useState, type FormEvent } from 'react'
import { Badge, Button, Card, ErrorBanner, Field, Input, Select, Spinner } from '../../components/ui'
import { fieldErrorsOf } from '../../lib/errors'
import { formatDateTime } from '../../lib/format'
import { useAuth } from '../auth/AuthContext'
import { roleLabel, ROLES } from '../auth/permissions'
import type { Role } from '../auth/types'
import { useActiveEmployees } from '../employees/api'
import { designationLabel } from '../employees/types'
import { useCreateUser, useResetPassword, useUpdateUser, useUsers } from './api'
import type { UserAccount } from './types'

type Panel = { kind: 'new' } | { kind: 'edit' | 'password'; user: UserAccount } | null

/** Route: /users. Who can log in, and as what. Owner only. */
export function UsersPage() {
  const { user: me } = useAuth()
  const { data: users, error, isPending } = useUsers()
  const update = useUpdateUser()
  const [panel, setPanel] = useState<Panel>(null)
  const [notice, setNotice] = useState<string | null>(null)

  function show(next: Panel) {
    setNotice(null)
    update.reset()
    setPanel(next)
  }

  function done(message: string) {
    setPanel(null)
    setNotice(message)
  }

  function toggle(u: UserAccount) {
    if (u.active && !window.confirm(`Switch off the login of ${u.fullName}? They are logged out at once.`)) return
    setNotice(null)
    update.mutate({ id: u.id, input: { fullName: u.fullName, role: u.role, employeeId: u.employeeId, active: !u.active } })
  }

  return (
    <div className="mx-auto max-w-5xl space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold">Logins</h1>
          <p className="text-sm text-slate-500">Who can sign in, and what they can do.</p>
        </div>
        {panel === null && <Button onClick={() => show({ kind: 'new' })}>+ New login</Button>}
      </div>

      {notice && (
        <div role="status" className="rounded-md border border-brand-100 bg-brand-50 px-4 py-3 text-sm text-brand-700">
          {notice}
        </div>
      )}
      <ErrorBanner error={error ?? update.error} />

      {(panel?.kind === 'new' || panel?.kind === 'edit') && (
        <UserForm
          key={panel.kind === 'edit' ? panel.user.id : 'new'}
          user={panel.kind === 'edit' ? panel.user : undefined}
          isMe={panel.kind === 'edit' && panel.user.id === me?.id}
          users={users ?? []}
          onCancel={() => show(null)}
          onDone={done}
        />
      )}
      {panel?.kind === 'password' && <PasswordForm key={panel.user.id} user={panel.user} onCancel={() => show(null)} onDone={done} />}

      <div className="overflow-hidden rounded-xl border border-slate-200 bg-white">
        {isPending && <Spinner />}
        {users && (
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-200 text-sm">
              <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
                <tr>
                  <th className="px-4 py-3">Name</th>
                  <th className="px-4 py-3">Role</th>
                  <th className="hidden px-4 py-3 md:table-cell">Last login</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3" />
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {users.map((u) => (
                  <tr key={u.id}>
                    <td className="px-4 py-3">
                      <p className="font-medium">
                        {u.fullName}
                        {u.id === me?.id && <span className="font-normal text-slate-500"> (you)</span>}
                      </p>
                      <p className="text-xs text-slate-500">
                        {u.username}
                        {u.employeeCode && ` · ${u.employeeCode}`}
                      </p>
                    </td>
                    <td className="px-4 py-3">{roleLabel(u.role)}</td>
                    <td className="hidden px-4 py-3 text-slate-600 md:table-cell">
                      {u.lastLoginAt ? formatDateTime(u.lastLoginAt) : 'Never'}
                    </td>
                    <td className="px-4 py-3">
                      <Badge tone={!u.active ? 'slate' : u.locked ? 'red' : 'green'}>{!u.active ? 'Off' : u.locked ? 'Locked' : 'Active'}</Badge>
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-right">
                      <Button variant="ghost" className="px-2 py-1" onClick={() => show({ kind: 'edit', user: u })}>
                        Edit
                      </Button>
                      {u.id !== me?.id && (
                        <>
                          <Button variant="ghost" className="px-2 py-1" onClick={() => show({ kind: 'password', user: u })}>
                            Reset password
                          </Button>
                          <Button
                            variant="ghost"
                            className={`px-2 py-1 ${u.active ? 'text-red-600' : ''}`}
                            onClick={() => toggle(u)}
                            disabled={update.isPending}
                          >
                            {u.active ? 'Switch off' : 'Switch on'}
                          </Button>
                        </>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  )
}

interface FormProps {
  onCancel: () => void
  onDone: (message: string) => void
}

function UserForm({ user, isMe, users, onCancel, onDone }: FormProps & { user?: UserAccount; isMe: boolean; users: UserAccount[] }) {
  const create = useCreateUser()
  const update = useUpdateUser()
  const save = user ? update : create
  const employees = useActiveEmployees()
  const [form, setForm] = useState({
    username: '',
    fullName: user?.fullName ?? '',
    role: user?.role ?? ('SALES' as Role),
    employeeId: user?.employeeId ? String(user.employeeId) : '',
    password: '',
  })
  const errors = fieldErrorsOf(save.error)
  // Each employee can have one login.
  const taken = new Set(users.filter((u) => u.id !== user?.id).map((u) => u.employeeId))
  const options = employees.data?.filter((e) => !taken.has(e.id)) ?? []
  const currentLeft = user?.employeeId && employees.data && !options.some((e) => e.id === user.employeeId)

  function pickEmployee(id: string) {
    const employee = options.find((e) => String(e.id) === id)
    if (!employee) return setForm({ ...form, employeeId: id })
    // A new login takes the employee's name, and the role that fits their work.
    const role: Role = user ? form.role : employee.designation === 'MECHANIC' || employee.designation === 'HELPER' ? 'MECHANIC' : 'SALES'
    setForm({ ...form, employeeId: id, fullName: user ? form.fullName : employee.fullName, role })
  }

  function onSubmit(e: FormEvent) {
    e.preventDefault()
    const shared = { fullName: form.fullName, role: form.role, employeeId: form.employeeId ? Number(form.employeeId) : null }
    if (user) {
      update.mutate({ id: user.id, input: { ...shared, active: user.active } }, { onSuccess: (u) => onDone(`Saved ${u.fullName}.`) })
    } else {
      create.mutate(
        { ...shared, username: form.username.trim(), password: form.password },
        { onSuccess: (u) => onDone(`${u.fullName} can now sign in as ${u.username}. Give them the password you chose; they can change it from the top-right menu.`) },
      )
    }
  }

  return (
    <Card title={user ? `Edit login ${user.username}` : 'New login'}>
      <form onSubmit={onSubmit} className="grid gap-4 sm:grid-cols-2" noValidate>
        {save.error && (
          <div className="sm:col-span-2">
            <ErrorBanner error={save.error} />
          </div>
        )}
        <Field label="Employee" hint="Marking them as left also switches off this login" error={errors.employeeId}>
          <Select value={form.employeeId} onChange={(e) => pickEmployee(e.target.value)}>
            <option value="">Not linked</option>
            {currentLeft && <option value={String(user.employeeId)}>{user.employeeName} (left)</option>}
            {options.map((e) => (
              <option key={e.id} value={e.id}>
                {e.fullName} · {designationLabel(e.designation)}
              </option>
            ))}
          </Select>
        </Field>
        <Field label="Full name" required error={errors.fullName}>
          <Input value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} maxLength={100} />
        </Field>
        {!user && (
          <>
            <Field label="Username" required error={errors.username} hint="Letters, digits, dot, dash or underscore. Can't be changed later.">
              <Input value={form.username} onChange={(e) => setForm({ ...form, username: e.target.value })} maxLength={50} autoComplete="off" autoCapitalize="none" />
            </Field>
            <Field label="Password" required error={errors.password} hint="At least 8 characters">
              <Input type="password" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} maxLength={72} autoComplete="new-password" />
            </Field>
          </>
        )}
        <fieldset className="sm:col-span-2">
          <legend className="mb-1 text-sm font-medium text-slate-700">Role</legend>
          <div className="space-y-2">
            {ROLES.map((r) => (
              <label key={r.value} className="flex items-start gap-2 text-sm">
                <input
                  type="radio"
                  name="role"
                  className="mt-1"
                  value={r.value}
                  checked={form.role === r.value}
                  disabled={isMe}
                  onChange={() => setForm({ ...form, role: r.value })}
                />
                <span>
                  <span className="font-medium">{r.label}</span>
                  <span className="block text-xs text-slate-500">{r.hint}</span>
                </span>
              </label>
            ))}
          </div>
          {isMe && <p className="mt-1 text-xs text-slate-500">You can't change your own role.</p>}
          {user && !isMe && <p className="mt-1 text-xs text-slate-500">Changing the role logs them out; they sign in again with the new access.</p>}
          {errors.role && <p className="mt-1 text-xs text-red-600">{errors.role}</p>}
        </fieldset>
        <div className="flex justify-end gap-2 sm:col-span-2">
          <Button variant="secondary" onClick={onCancel}>
            Cancel
          </Button>
          <Button type="submit" disabled={save.isPending}>
            {save.isPending ? 'Saving…' : user ? 'Save' : 'Create login'}
          </Button>
        </div>
      </form>
    </Card>
  )
}

function PasswordForm({ user, onCancel, onDone }: FormProps & { user: UserAccount }) {
  const reset = useResetPassword()
  const [password, setPassword] = useState('')

  function onSubmit(e: FormEvent) {
    e.preventDefault()
    reset.mutate({ id: user.id, newPassword: password }, { onSuccess: () => onDone(`New password set for ${user.fullName}. They were logged out everywhere.`) })
  }

  return (
    <Card title={`Reset password of ${user.fullName}`}>
      <form onSubmit={onSubmit} className="max-w-sm space-y-4" noValidate>
        <ErrorBanner error={reset.error} />
        <Field label="New password" required error={fieldErrorsOf(reset.error).newPassword} hint="At least 8 characters">
          <Input type="password" value={password} onChange={(e) => setPassword(e.target.value)} maxLength={72} autoComplete="new-password" autoFocus />
        </Field>
        <div className="flex gap-2">
          <Button type="submit" disabled={reset.isPending}>
            {reset.isPending ? 'Saving…' : 'Set password'}
          </Button>
          <Button variant="secondary" onClick={onCancel}>
            Cancel
          </Button>
        </div>
      </form>
    </Card>
  )
}
