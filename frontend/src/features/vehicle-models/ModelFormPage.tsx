import { useState, type FormEvent, type KeyboardEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { Button, Card, ErrorBanner, Field, Input, Select, Spinner, Textarea } from '../../components/ui'
import { fieldErrorsOf } from '../../lib/errors'
import { BATTERY_LABELS, CATEGORY_LABELS, SPEED_MODE_LABELS } from '../vehicles/labels'
import type { SpeedMode } from '../vehicles/types'
import { useSaveVehicleModel, useVehicleModel } from './api'
import type { VehicleModel, VehicleModelInput } from './types'

const SPEED_MODES = Object.keys(SPEED_MODE_LABELS) as SpeedMode[]

type NumberKey =
  | 'batteryCapacityKwh'
  | 'batteryVoltage'
  | 'motorPowerWatts'
  | 'rangeKm'
  | 'topSpeedKmph'
  | 'exShowroomPrice'
  | 'vehicleWarrantyMonths'
  | 'batteryWarrantyMonths'

const NUMBER_FIELDS: { name: NumberKey; label: string; step?: string; hint?: string }[] = [
  { name: 'batteryCapacityKwh', label: 'Battery capacity (kWh)', step: '0.01' },
  { name: 'batteryVoltage', label: 'Battery voltage (V)' },
  { name: 'motorPowerWatts', label: 'Motor power (W)' },
  { name: 'rangeKm', label: 'Range per charge (km)' },
  { name: 'topSpeedKmph', label: 'Top speed (km/h)' },
]

interface FormState {
  name: string
  category: string
  batteryType: string
  remarks: string
  numbers: Record<NumberKey, string>
}

function toForm(m?: VehicleModel): FormState {
  const keys: NumberKey[] = [...NUMBER_FIELDS.map((f) => f.name), 'exShowroomPrice', 'vehicleWarrantyMonths', 'batteryWarrantyMonths']
  return {
    name: m?.name ?? '',
    category: m?.category ?? 'RTO',
    batteryType: m?.batteryType ?? '',
    remarks: m?.remarks ?? '',
    numbers: Object.fromEntries(keys.map((k) => [k, m?.[k] == null ? '' : String(m[k])])) as Record<NumberKey, string>,
  }
}

/** Route: /vehicles/models/new and /vehicles/models/:modelId/edit */
export function ModelFormPage() {
  const { modelId } = useParams()
  const id = modelId ? Number(modelId) : undefined
  const model = useVehicleModel(id)
  if (id !== undefined && model.isPending) return <Spinner />
  if (model.error) return <ErrorBanner error={model.error} />
  return <ModelForm model={id !== undefined ? model.data : undefined} />
}

function ModelForm({ model }: { model?: VehicleModel }) {
  const navigate = useNavigate()
  const [form, setForm] = useState<FormState>(() => toForm(model))
  const [colours, setColours] = useState<string[]>(() => model?.colours ?? [])
  const [newColour, setNewColour] = useState('')
  const [speedModes, setSpeedModes] = useState<SpeedMode[]>(() => model?.speedModes ?? [])
  const save = useSaveVehicleModel(model?.id)
  const errors = fieldErrorsOf(save.error)

  const setNumber = (key: NumberKey) => (e: { target: { value: string } }) =>
    setForm({ ...form, numbers: { ...form.numbers, [key]: e.target.value } })

  function addColour() {
    const colour = newColour.trim().replace(/\s+/g, ' ')
    if (colour && !colours.some((c) => c.toLowerCase() === colour.toLowerCase())) setColours([...colours, colour])
    setNewColour('')
  }

  function onColourKey(e: KeyboardEvent<HTMLInputElement>) {
    if (e.key === 'Enter') {
      e.preventDefault()
      addColour()
    }
  }

  function onSubmit(e: FormEvent) {
    e.preventDefault()
    const numbers = Object.fromEntries(
      Object.entries(form.numbers).map(([k, v]) => [k, v.trim() === '' ? null : Number(v)]),
    ) as Record<NumberKey, number | null>
    // A colour typed but not yet added with the button still counts.
    const pending = newColour.trim()
    const input: VehicleModelInput = {
      name: form.name,
      category: form.category as VehicleModelInput['category'],
      batteryType: (form.batteryType || null) as VehicleModelInput['batteryType'],
      remarks: form.remarks.trim() || null,
      colours: pending ? [...colours, pending] : colours,
      speedModes,
      ...numbers,
    }
    save.mutate(input, { onSuccess: () => navigate('/vehicles/models') })
  }

  const colourError = Object.entries(errors).find(([k]) => k.startsWith('colours'))?.[1]

  return (
    <form onSubmit={onSubmit} className="mx-auto max-w-3xl space-y-5" noValidate>
      <div>
        <Link to="/vehicles/models" className="text-sm text-slate-500 hover:text-slate-700">
          ← Models
        </Link>
        <h1 className="mt-1 text-xl font-semibold">{model ? `Edit ${model.name}` : 'Onboard model'}</h1>
        {model && model.scootersSold > 0 && (
          <p className="text-sm text-slate-500">
            Changes apply to scooters added from now on. The {model.scootersSold} already sold keep their own details.
          </p>
        )}
      </div>

      <ErrorBanner error={save.error} />

      <Card title="Model">
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Model name" required error={errors.name} hint="e.g. Ampere Nexus IoT">
            <Input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} aria-invalid={!!errors.name} autoFocus />
          </Field>
          <Field label="Category" required error={errors.category}>
            <Select value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })}>
              {Object.entries(CATEGORY_LABELS).map(([k, label]) => (
                <option key={k} value={k}>
                  {label}
                </option>
              ))}
            </Select>
          </Field>
          <fieldset className="sm:col-span-2">
            <legend className="mb-1 text-sm font-medium text-slate-700">Colours</legend>
            <div className="flex flex-wrap gap-2">
              {colours.map((c) => (
                <span key={c} className="inline-flex items-center gap-1 rounded-full bg-slate-100 py-1 pl-3 pr-1 text-sm">
                  {c}
                  <button
                    type="button"
                    onClick={() => setColours(colours.filter((x) => x !== c))}
                    className="rounded-full px-1.5 text-slate-400 hover:bg-slate-200 hover:text-slate-700"
                    aria-label={`Remove ${c}`}
                  >
                    ×
                  </button>
                </span>
              ))}
              {colours.length === 0 && <span className="text-sm text-slate-500">No colours yet.</span>}
            </div>
            <div className="mt-2 flex gap-2">
              <Input
                value={newColour}
                onChange={(e) => setNewColour(e.target.value)}
                onKeyDown={onColourKey}
                placeholder="Type a colour and press Enter"
                maxLength={50}
                aria-label="New colour"
              />
              <Button variant="secondary" onClick={addColour} disabled={!newColour.trim()}>
                Add
              </Button>
            </div>
            {colourError && <p className="mt-1 text-xs text-red-600">{colourError}</p>}
          </fieldset>
          <fieldset className="sm:col-span-2">
            <legend className="mb-1 text-sm font-medium text-slate-700">Speed modes</legend>
            <div className="flex flex-wrap gap-2">
              {SPEED_MODES.map((mode) => {
                const checked = speedModes.includes(mode)
                return (
                  <label
                    key={mode}
                    className={`flex cursor-pointer items-center gap-2 rounded-md border px-3 py-2 text-sm ${
                      checked ? 'border-brand-600 bg-brand-50 text-brand-700' : 'border-slate-300 bg-white text-slate-700'
                    }`}
                  >
                    <input
                      type="checkbox"
                      checked={checked}
                      onChange={() =>
                        setSpeedModes(checked ? speedModes.filter((m) => m !== mode) : SPEED_MODES.filter((m) => m === mode || speedModes.includes(m)))
                      }
                      className="accent-brand-600"
                    />
                    {SPEED_MODE_LABELS[mode]}
                  </label>
                )
              })}
            </div>
          </fieldset>
        </div>
      </Card>

      <Card title="Battery and motor">
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Battery type" error={errors.batteryType}>
            <Select value={form.batteryType} onChange={(e) => setForm({ ...form, batteryType: e.target.value })}>
              <option value="">—</option>
              {Object.entries(BATTERY_LABELS).map(([k, label]) => (
                <option key={k} value={k}>
                  {label}
                </option>
              ))}
            </Select>
          </Field>
          {NUMBER_FIELDS.map((f) => (
            <Field key={f.name} label={f.label} error={errors[f.name]}>
              <Input type="number" min={0} step={f.step} value={form.numbers[f.name]} onChange={setNumber(f.name)} aria-invalid={!!errors[f.name]} />
            </Field>
          ))}
        </div>
      </Card>

      <Card title="Price and warranty">
        <div className="grid gap-4 sm:grid-cols-3">
          <Field label="Ex-showroom price (₹)" error={errors.exShowroomPrice}>
            <Input type="number" min={0} step="0.01" value={form.numbers.exShowroomPrice} onChange={setNumber('exShowroomPrice')} />
          </Field>
          <Field label="Vehicle warranty (months)" error={errors.vehicleWarrantyMonths} hint="e.g. 36 for 3 years">
            <Input type="number" min={0} value={form.numbers.vehicleWarrantyMonths} onChange={setNumber('vehicleWarrantyMonths')} />
          </Field>
          <Field label="Battery warranty (months)" error={errors.batteryWarrantyMonths}>
            <Input type="number" min={0} value={form.numbers.batteryWarrantyMonths} onChange={setNumber('batteryWarrantyMonths')} />
          </Field>
        </div>
      </Card>

      <Card title="Remarks">
        <Textarea rows={2} value={form.remarks} onChange={(e) => setForm({ ...form, remarks: e.target.value })} maxLength={1000} />
      </Card>

      <div className="flex justify-end gap-2">
        <Button variant="secondary" onClick={() => navigate('/vehicles/models')}>
          Cancel
        </Button>
        <Button type="submit" disabled={save.isPending}>
          {save.isPending ? 'Saving…' : model ? 'Save changes' : 'Onboard model'}
        </Button>
      </div>
    </form>
  )
}
