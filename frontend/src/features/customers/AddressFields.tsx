import { useState } from 'react'
import { Field, Input, Select } from '../../components/ui'
import { humanize } from '../../lib/format'
import { citiesOf, INDIA_STATES } from '../../lib/indiaLocations'
import type { AddressForm } from './addressForm'
import { ADDRESS_TYPES } from './types'

interface Props {
  value: AddressForm
  onChange: (value: AddressForm) => void
  /** Field errors keyed by the address field name (without any "address." prefix). */
  errors: Record<string, string>
  /** Without address type and landmark, and nothing required (used for employees). */
  simple?: boolean
}

const OTHER_CITY = '__other__'

export function AddressFields({ value, onChange, errors, simple = false }: Props) {
  const set = (key: keyof AddressForm) => (e: { target: { value: string } }) => onChange({ ...value, [key]: e.target.value })

  const cities = citiesOf(value.state)
  const [otherChosen, setOtherChosen] = useState(false)
  // A saved city that isn't in the list (typed by hand) also shows as "Other" with its text box.
  const customCity = otherChosen || (value.city !== '' && !cities.includes(value.city))
  // Keep a state saved before the dropdown existed (e.g. "MP") selectable instead of silently dropping it.
  const legacyState = value.state !== '' && !INDIA_STATES.includes(value.state) ? value.state : null

  function changeState(state: string) {
    setOtherChosen(false)
    onChange({ ...value, state, city: '' })
  }

  function changeCity(city: string) {
    if (city === OTHER_CITY) {
      setOtherChosen(true)
      onChange({ ...value, city: '' })
    } else {
      setOtherChosen(false)
      onChange({ ...value, city })
    }
  }

  return (
    <div className="grid gap-4 sm:grid-cols-2">
      {!simple && (
        <Field label="Address type">
          <Select value={value.addressType} onChange={set('addressType')}>
            {ADDRESS_TYPES.map((t) => (
              <option key={t} value={t}>
                {humanize(t)}
              </option>
            ))}
          </Select>
        </Field>
      )}
      <Field label="PIN code" required={!simple} error={errors.pinCode}>
        <Input value={value.pinCode} onChange={set('pinCode')} inputMode="numeric" maxLength={6} aria-invalid={!!errors.pinCode} />
      </Field>
      <Field label="Address line 1" required={!simple} error={errors.line1} className="sm:col-span-2">
        <Input value={value.line1} onChange={set('line1')} aria-invalid={!!errors.line1} />
      </Field>
      <Field label="Address line 2" error={errors.line2} className="sm:col-span-2">
        <Input value={value.line2} onChange={set('line2')} />
      </Field>
      <Field label="State" required={!simple} error={errors.state}>
        <Select value={value.state} onChange={(e) => changeState(e.target.value)} aria-invalid={!!errors.state}>
          <option value="">Select a state</option>
          {legacyState && <option value={legacyState}>{legacyState}</option>}
          {INDIA_STATES.map((s) => (
            <option key={s} value={s}>
              {s}
            </option>
          ))}
        </Select>
      </Field>
      <Field label="City" required={!simple} error={customCity ? undefined : errors.city} hint={!value.state ? 'Choose a state first' : undefined}>
        <Select
          value={customCity ? OTHER_CITY : value.city}
          onChange={(e) => changeCity(e.target.value)}
          disabled={!value.state}
          aria-invalid={!customCity && !!errors.city}
        >
          <option value="">Select a city</option>
          {cities.map((c) => (
            <option key={c} value={c}>
              {c}
            </option>
          ))}
          <option value={OTHER_CITY}>Other (type it)</option>
        </Select>
      </Field>
      {customCity && (
        <Field label="City / town name" required={!simple} error={errors.city}>
          <Input value={value.city} onChange={set('city')} maxLength={100} autoFocus={otherChosen} aria-invalid={!!errors.city} />
        </Field>
      )}
      {!simple && (
        <Field label="Landmark" error={errors.landmark}>
          <Input value={value.landmark} onChange={set('landmark')} />
        </Field>
      )}
    </div>
  )
}
