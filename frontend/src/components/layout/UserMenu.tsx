import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { useAuth } from '../../features/auth/AuthContext'
import { roleLabel } from '../../features/auth/permissions'

/** Logged-in user's name in the header, with change password and log out. */
export function UserMenu() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [open, setOpen] = useState(false)
  const ref = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!open) return
    const close = (e: MouseEvent) => {
      if (!ref.current?.contains(e.target as Node)) setOpen(false)
    }
    document.addEventListener('mousedown', close)
    return () => document.removeEventListener('mousedown', close)
  }, [open])

  if (!user) return null
  const initial = user.fullName.trim().charAt(0).toUpperCase() || 'U'

  async function onLogout() {
    setOpen(false)
    await logout()
    navigate('/login', { replace: true })
  }

  return (
    <div ref={ref} className="relative">
      <button
        type="button"
        aria-haspopup="menu"
        aria-expanded={open}
        onClick={() => setOpen((o) => !o)}
        className="flex items-center gap-2 rounded-md px-2 py-1.5 text-sm hover:bg-slate-100"
      >
        <span className="flex h-7 w-7 items-center justify-center rounded-full bg-brand-50 text-xs font-semibold text-brand-700">
          {initial}
        </span>
        <span className="hidden text-slate-700 sm:inline">{user.fullName}</span>
      </button>
      {open && (
        <div role="menu" className="absolute right-0 z-20 mt-1 w-48 rounded-md border border-slate-200 bg-white py-1 shadow-lg">
          <p className="border-b border-slate-100 px-3 py-2 text-xs text-slate-500">Signed in as {user.username} ({roleLabel(user.role)})</p>
          <Link role="menuitem" to="/account/password" onClick={() => setOpen(false)}
            className="block px-3 py-2 text-sm text-slate-700 hover:bg-slate-50">
            Change password
          </Link>
          <button role="menuitem" type="button" onClick={onLogout}
            className="block w-full px-3 py-2 text-left text-sm text-red-600 hover:bg-red-50">
            Log out
          </button>
        </div>
      )}
    </div>
  )
}
