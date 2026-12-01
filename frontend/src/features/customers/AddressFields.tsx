import { Field, Input, Select } from '../../components/ui'
import { humanize } from '../../lib/format'
import type { AddressForm } from './addressForm'
import { ADDRESS_TYPES } from './types'

interface Props {
  value: AddressForm
  onChange: (value: AddressForm) => void
  /** Field errors keyed by the address field name (without any "address." prefix). */
  errors: Record<string, string>
}

export function AddressFields({ value, onChange, errors }: Props) {
  const set = (key: keyof AddressForm) => (e: { target: { value: string } }) => onChange({ ...value, [key]: e.target.value })
  return (
    <div className="grid gap-4 sm:grid-cols-2">
      <Field label="Address type">
        <Select value={value.addressType} onChange={set('addressType')}>
          {ADDRESS_TYPES.map((t) => (
            <option key={t} value={t}>
              {humanize(t)}
            </option>
          ))}
        </Select>
      </Field>
      <Field label="PIN code" required error={errors.pinCode}>
        <Input value={value.pinCode} onChange={set('pinCode')} inputMode="numeric" maxLength={6} aria-invalid={!!errors.pinCode} />
      </Field>
      <Field label="Address line 1" required error={errors.line1} className="sm:col-span-2">
        <Input value={value.line1} onChange={set('line1')} aria-invalid={!!errors.line1} />
      </Field>
      <Field label="Address line 2" error={errors.line2} className="sm:col-span-2">
        <Input value={value.line2} onChange={set('line2')} />
      </Field>
      <Field label="Landmark" error={errors.landmark}>
        <Input value={value.landmark} onChange={set('landmark')} />
      </Field>
      <Field label="City" required error={errors.city}>
        <Input value={value.city} onChange={set('city')} aria-invalid={!!errors.city} />
      </Field>
      <Field label="State" required error={errors.state}>
        <Input value={value.state} onChange={set('state')} aria-invalid={!!errors.state} />
      </Field>
    </div>
  )
}
