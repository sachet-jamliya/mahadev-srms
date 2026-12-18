import { Select } from '../../components/ui'
import { useActiveEmployees } from './api'
import { TYPED_NAME } from './employeeHelpers'
import { designationLabel, type Designation } from './types'

interface Props {
  /** Chosen employee id, TYPED_NAME for a typed name (mechanic only), or '' for none. */
  value: string
  onChange: (value: string) => void
  /** These designations are listed first (e.g. mechanics for a job card). */
  preferred: Designation[]
  /** Someone already on the record who may have left since, so is not in the active list. */
  current?: { id: number; name: string } | null
  /** Offer "Other (type the name)". */
  allowTyped?: boolean
  'aria-label'?: string
}

/** Dropdown of working employees for "Sold by" on invoices and "Mechanic" on job cards. */
export function EmployeeSelect({ value, onChange, preferred, current, allowTyped = false, ...rest }: Props) {
  const { data: employees = [], isPending } = useActiveEmployees()
  const first = employees.filter((e) => preferred.includes(e.designation))
  const others = employees.filter((e) => !preferred.includes(e.designation))
  const currentMissing = current && !employees.some((e) => e.id === current.id)

  return (
    <Select value={value} onChange={(e) => onChange(e.target.value)} {...rest}>
      <option value="">{isPending ? 'Loading…' : '—'}</option>
      {currentMissing && <option value={String(current.id)}>{current.name} (left)</option>}
      {first.length > 0 && (
        <optgroup label={preferred.map(designationLabel).join(' / ')}>
          {first.map((e) => (
            <option key={e.id} value={String(e.id)}>
              {e.fullName}
            </option>
          ))}
        </optgroup>
      )}
      {others.length > 0 && (
        <optgroup label="Others">
          {others.map((e) => (
            <option key={e.id} value={String(e.id)}>
              {e.fullName} · {designationLabel(e.designation)}
            </option>
          ))}
        </optgroup>
      )}
      {allowTyped && <option value={TYPED_NAME}>Other (type the name)</option>}
    </Select>
  )
}
