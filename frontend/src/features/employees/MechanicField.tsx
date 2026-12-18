import { Field, Input } from '../../components/ui'
import { EmployeeSelect } from './EmployeeSelect'
import { TYPED_NAME, type MechanicChoice } from './employeeHelpers'

/** "Mechanic" on a job card: pick an employee, or type a name for someone not in the list. */
export function MechanicField({
  value,
  onChange,
  current,
  error,
}: {
  value: MechanicChoice
  onChange: (value: MechanicChoice) => void
  current?: { id: number; name: string } | null
  error?: string
}) {
  return (
    <>
      <Field label="Mechanic" error={value.choice === TYPED_NAME ? undefined : error}>
        <EmployeeSelect
          value={value.choice}
          onChange={(choice) => onChange({ ...value, choice })}
          preferred={['MECHANIC', 'HELPER']}
          current={current}
          allowTyped
          aria-label="Mechanic"
        />
      </Field>
      {value.choice === TYPED_NAME && (
        <Field label="Mechanic's name" error={error}>
          <Input value={value.name} onChange={(e) => onChange({ ...value, name: e.target.value })} maxLength={100} autoFocus />
        </Field>
      )}
    </>
  )
}
