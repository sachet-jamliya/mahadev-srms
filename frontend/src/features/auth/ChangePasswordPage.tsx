import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router'
import { Button, Card, ErrorBanner, Field, Input } from '../../components/ui'
import { fieldErrorsOf } from '../../lib/errors'
import { authApi } from './api'

/** Route: /account/password */
export function ChangePasswordPage() {
  const navigate = useNavigate()
  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [error, setError] = useState<unknown>(null)
  const [mismatch, setMismatch] = useState(false)
  const [saving, setSaving] = useState(false)
  const [done, setDone] = useState(false)
  const fieldErrors = fieldErrorsOf(error)

  async function onSubmit(e: FormEvent) {
    e.preventDefault()
    setError(null)
    setDone(false)
    if (newPassword !== confirmPassword) {
      setMismatch(true)
      return
    }
    setMismatch(false)
    setSaving(true)
    try {
      await authApi.changePassword({ currentPassword, newPassword })
      setDone(true)
      setCurrentPassword('')
      setNewPassword('')
      setConfirmPassword('')
    } catch (err) {
      setError(err)
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="mx-auto max-w-md space-y-4">
      <h1 className="text-xl font-semibold">Change password</h1>
      <Card>
        <form onSubmit={onSubmit} className="space-y-4">
          <ErrorBanner error={error} />
          {done && (
            <div role="status" className="rounded-md border border-brand-100 bg-brand-50 px-4 py-3 text-sm text-brand-700">
              Password changed.
            </div>
          )}
          <Field label="Current password" required error={fieldErrors.currentPassword}>
            <Input type="password" autoComplete="current-password" required value={currentPassword}
              onChange={(e) => setCurrentPassword(e.target.value)} />
          </Field>
          <Field label="New password" required hint="At least 8 characters." error={fieldErrors.newPassword}>
            <Input type="password" autoComplete="new-password" required minLength={8} maxLength={72} value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)} />
          </Field>
          <Field label="Confirm new password" required error={mismatch ? 'Passwords do not match' : undefined}>
            <Input type="password" autoComplete="new-password" required value={confirmPassword} aria-invalid={mismatch}
              onChange={(e) => setConfirmPassword(e.target.value)} />
          </Field>
          <div className="flex justify-end gap-2">
            <Button variant="secondary" onClick={() => navigate(-1)}>Back</Button>
            <Button type="submit" disabled={saving}>{saving ? 'Saving…' : 'Change password'}</Button>
          </div>
        </form>
      </Card>
    </div>
  )
}
