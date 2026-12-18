import { NavLink, Outlet } from 'react-router'
import { UserMenu } from './UserMenu'

interface NavItem {
  to: string
  label: string
  ready: boolean
}

const NAV_ITEMS: NavItem[] = [
  { to: '/', label: 'Dashboard', ready: true },
  { to: '/customers', label: 'Customers', ready: true },
  { to: '/vehicles', label: 'Vehicles', ready: true },
  { to: '/invoices', label: 'Invoices', ready: true },
  { to: '/sales', label: 'Sales', ready: false },
  { to: '/service', label: 'Service', ready: true },
  { to: '/employees', label: 'Employees', ready: true },
]

export function AppLayout() {
  return (
    <div className="flex h-full">
      <aside className="hidden w-60 shrink-0 flex-col border-r border-slate-200 bg-white md:flex">
        <div className="flex h-16 items-center gap-2 border-b border-slate-200 px-5">
          <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-brand-600 text-sm font-semibold text-white">
            M
          </div>
          <div className="leading-tight">
            <p className="text-sm font-semibold">Mahadev EV</p>
            <p className="text-xs text-slate-500">Showroom management</p>
          </div>
        </div>
        <nav className="flex flex-1 flex-col gap-1 p-3">
          {NAV_ITEMS.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.to === '/'}
              className={({ isActive }) =>
                `flex items-center justify-between rounded-md px-3 py-2 text-sm transition-colors ${
                  isActive ? 'bg-brand-50 font-medium text-brand-700' : 'text-slate-600 hover:bg-slate-100'
                }`
              }
            >
              {item.label}
              {!item.ready && <span className="text-[11px] text-slate-400">Soon</span>}
            </NavLink>
          ))}
        </nav>
      </aside>

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="flex h-16 shrink-0 items-center justify-between border-b border-slate-200 bg-white px-4 md:px-6">
          <p className="text-sm font-semibold md:hidden">Mahadev EV</p>
          <div className="ml-auto">
            <UserMenu />
          </div>
        </header>
        <main className="min-w-0 flex-1 overflow-y-auto p-4 md:p-6">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
