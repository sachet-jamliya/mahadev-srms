import { NavLink } from 'react-router'

/** Switches between sold scooters and onboarded models under the Vehicles menu. */
export function VehiclesTabs() {
  const tab = ({ isActive }: { isActive: boolean }) =>
    `border-b-2 px-1 pb-2 text-sm font-medium ${
      isActive ? 'border-brand-600 text-brand-700' : 'border-transparent text-slate-500 hover:text-slate-700'
    }`
  return (
    <nav className="mb-5 flex gap-5 border-b border-slate-200">
      <NavLink to="/vehicles" end className={tab}>
        Sold scooters
      </NavLink>
      <NavLink to="/vehicles/models" className={tab}>
        Models
      </NavLink>
    </nav>
  )
}
