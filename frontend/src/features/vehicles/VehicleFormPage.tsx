import { useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { Button, Card, ErrorBanner, Field, Input, Select, Spinner, Textarea } from '../../components/ui'
import { fieldErrorsOf } from '../../lib/errors'
import { useCustomer } from '../customers/api'
import { useVehicleModels } from '../vehicle-models/api'
import type { VehicleModel } from '../vehicle-models/types'
import { useDeleteInsuranceCopy, useSaveVehicle, useUploadInsuranceCopy, useVehicle } from './api'
import { useCan } from '../auth/permissions'
import { InsuranceCopyPicker } from './InsuranceCopyPicker'
import { BATTERY_LABELS, CATEGORY_LABELS, SOLD_BY_LABELS, SPEED_MODE_LABELS, STATUS_LABELS, vehicleTitle } from './labels'
import type { SpeedMode, Vehicle, VehicleCategory, VehicleInput } from './types'

type TextKey = Exclude<keyof VehicleInput, 'speedModes'>
type FieldKind = 'text' | 'upper' | 'number' | 'date'

interface FieldDef {
  name: TextKey
  label: string
  kind?: FieldKind
  required?: boolean
  hint?: string
  options?: Record<string, string>
  step?: string
}

/** Sections rendered generically; the "Scooter" section is custom because its dropdowns depend on each other. */
const SECTIONS: { title: string; fields: FieldDef[] }[] = [
  {
    title: 'Identity numbers',
    fields: [
      { name: 'chassisNumber', label: 'Chassis number (VIN)', kind: 'upper', required: true },
      { name: 'motorNumber', label: 'Motor number', kind: 'upper', required: true },
      { name: 'registrationNumber', label: 'Registration number', kind: 'upper', hint: 'e.g. MP09AB1234 — leave empty until RTO registration' },
      { name: 'keyNumber', label: 'Key number' },
    ],
  },
  {
    title: 'Battery and motor',
    fields: [
      { name: 'batteryNumber', label: 'Battery serial number', kind: 'upper' },
      { name: 'batteryType', label: 'Battery type', options: BATTERY_LABELS },
      { name: 'batteryCapacityKwh', label: 'Battery capacity (kWh)', kind: 'number', step: '0.01' },
      { name: 'batteryVoltage', label: 'Battery voltage (V)', kind: 'number' },
      { name: 'chargerNumber', label: 'Charger serial number', kind: 'upper' },
      { name: 'motorPowerWatts', label: 'Motor power (W)', kind: 'number' },
      { name: 'rangeKm', label: 'Range per charge (km)', kind: 'number' },
      { name: 'topSpeedKmph', label: 'Top speed (km/h)', kind: 'number' },
    ],
  },
  {
    title: 'Purchase',
    fields: [
      { name: 'purchaseDate', label: 'Purchase date', kind: 'date', required: true },
      { name: 'deliveryDate', label: 'Delivery date', kind: 'date' },
      { name: 'invoiceNumber', label: 'Invoice number' },
      { name: 'exShowroomPrice', label: 'Ex-showroom price (₹)', kind: 'number', step: '0.01' },
      { name: 'onRoadPrice', label: 'On-road price (₹)', kind: 'number', step: '0.01' },
    ],
  },
  {
    title: 'Warranty and insurance',
    fields: [
      { name: 'batteryWarrantyUntil', label: 'Battery warranty until', kind: 'date' },
      // Stored as vehicleWarrantyUntil; the showroom calls it the motor warranty.
      { name: 'vehicleWarrantyUntil', label: 'Motor-Controller-Charger warranty until', kind: 'date' },
      { name: 'insuranceProvider', label: 'Insurance company' },
      { name: 'insurancePolicyNumber', label: 'Policy number' },
      { name: 'insuranceValidUntil', label: 'Insurance valid until', kind: 'date' },
    ],
  },
]

const GENERIC_FIELDS = SECTIONS.flatMap((s) => s.fields)
const NUMBER_FIELDS = new Set<string>([...GENERIC_FIELDS.filter((f) => f.kind === 'number').map((f) => f.name), 'manufactureYear', 'vehicleModelId'])
const TEXT_KEYS: TextKey[] = [...GENERIC_FIELDS.map((f) => f.name), 'vehicleModelId', 'color', 'manufactureYear', 'category', 'status', 'remarks', 'soldBy']
const SPEED_MODES = Object.keys(SPEED_MODE_LABELS) as SpeedMode[]
const CATEGORIES = Object.keys(CATEGORY_LABELS) as VehicleCategory[]

/** purchase date + n months, as yyyy-mm-dd ("" if either is missing). Day overflow rolls back to month end. */
function addMonths(date: string, months: number | null): string {
  if (!date || months == null) return ''
  const [y, m, d] = date.split('-').map(Number)
  const target = new Date(y, m - 1 + months, 1)
  const lastDay = new Date(target.getFullYear(), target.getMonth() + 1, 0).getDate()
  target.setDate(Math.min(d, lastDay))
  return target.toLocaleDateString('en-CA')
}

const str = (value: number | null) => (value == null ? '' : String(value))
const OTHER_COLOUR = '__other__'

type FormState = Record<TextKey, string>

const today = () => new Date().toLocaleDateString('en-CA')

function toForm(v?: Vehicle): FormState {
  const form = {} as FormState
  for (const key of TEXT_KEYS) {
    const value = v?.[key]
    form[key] = value == null ? '' : String(value)
  }
  if (!v) {
    form.category = 'RTO'
    form.status = 'ACTIVE'
    form.soldBy = 'MAHADEV_EV'
    form.purchaseDate = today()
  }
  return form
}

function toInput(form: FormState, speedModes: SpeedMode[]): VehicleInput {
  const input: Record<string, unknown> = { speedModes }
  for (const [key, raw] of Object.entries(form)) {
    const value = raw.trim()
    input[key] = value === '' ? null : NUMBER_FIELDS.has(key) ? Number(value) : value
  }
  return input as unknown as VehicleInput
}

/** Route: /customers/:customerId/vehicles/new and /customers/:customerId/vehicles/:vehicleId/edit */
export function VehicleFormPage() {
  const params = useParams()
  const customerId = Number(params.customerId)
  const vehicleId = params.vehicleId ? Number(params.vehicleId) : undefined
  const customer = useCustomer(customerId)
  const vehicle = useVehicle(customerId, vehicleId)
  const models = useVehicleModels()

  if (customer.isPending || models.isPending || (vehicleId && vehicle.isPending)) return <Spinner />
  const error = customer.error ?? models.error ?? (vehicleId ? vehicle.error : null)
  if (error) return <ErrorBanner error={error} />
  return (
    <VehicleForm
      customerId={customerId}
      customerName={customer.data!.fullName}
      models={models.data!}
      vehicle={vehicleId ? vehicle.data : undefined}
    />
  )
}

interface FormProps {
  customerId: number
  customerName: string
  models: VehicleModel[]
  vehicle?: Vehicle
}

function VehicleForm({ customerId, customerName, models, vehicle }: FormProps) {
  const navigate = useNavigate()
  const [form, setForm] = useState<FormState>(() => toForm(vehicle))
  const [speedModes, setSpeedModes] = useState<SpeedMode[]>(() => vehicle?.speedModes ?? [])
  const save = useSaveVehicle(customerId, vehicle?.id)
  const uploadCopy = useUploadInsuranceCopy(customerId)
  const can = useCan()
  const deleteCopy = useDeleteInsuranceCopy(customerId)
  const [copy, setCopy] = useState<{ file: File | null; removeExisting: boolean; problem: string | null }>({
    file: null,
    removeExisting: false,
    problem: null,
  })
  const errors = fieldErrorsOf(save.error)
  const backTo = vehicle ? `/customers/${customerId}/vehicles/${vehicle.id}` : `/customers/${customerId}`

  // Discontinued models are offered only if this scooter already has one.
  const modelOptions = models.filter((m) => m.active || String(m.id) === form.vehicleModelId)
  const selectedModel = models.find((m) => String(m.id) === form.vehicleModelId)
  const colours = selectedModel?.colours ?? []
  // A saved colour that isn't in the model's list was typed by hand, so start in "Other" mode.
  const [customColour, setCustomColour] = useState(() => !!vehicle?.color && !colours.includes(vehicle.color))
  const nonRto = form.category === 'NON_RTO'

  const set = (name: TextKey) => (e: { target: { value: string } }) => setForm({ ...form, [name]: e.target.value })

  /** Picking a model fills in everything it knows; staff can still change any of it for this scooter. */
  function changeModel(id: string) {
    const m = models.find((x) => String(x.id) === id)
    if (!m) {
      setForm({ ...form, vehicleModelId: id })
      return
    }
    const keepColour = !customColour && m.colours.includes(form.color)
    setForm({
      ...form,
      vehicleModelId: id,
      category: m.category,
      registrationNumber: m.category === 'NON_RTO' ? '' : form.registrationNumber,
      color: customColour ? form.color : keepColour ? form.color : '',
      batteryType: m.batteryType ?? '',
      batteryCapacityKwh: str(m.batteryCapacityKwh),
      batteryVoltage: str(m.batteryVoltage),
      motorPowerWatts: str(m.motorPowerWatts),
      rangeKm: str(m.rangeKm),
      topSpeedKmph: str(m.topSpeedKmph),
      exShowroomPrice: str(m.exShowroomPrice),
      vehicleWarrantyUntil: addMonths(form.purchaseDate, m.vehicleWarrantyMonths),
      batteryWarrantyUntil: addMonths(form.purchaseDate, m.batteryWarrantyMonths),
    })
    setSpeedModes(m.speedModes)
  }

  /** Moving the purchase date moves warranty dates that still match the model's warranty. */
  function changePurchaseDate(purchaseDate: string) {
    const next = { ...form, purchaseDate }
    if (selectedModel) {
      for (const [field, months] of [
        ['vehicleWarrantyUntil', selectedModel.vehicleWarrantyMonths],
        ['batteryWarrantyUntil', selectedModel.batteryWarrantyMonths],
      ] as const) {
        if (form[field] === addMonths(form.purchaseDate, months)) next[field] = addMonths(purchaseDate, months)
      }
    }
    setForm(next)
  }

  function changeColour(value: string) {
    if (value === OTHER_COLOUR) {
      setCustomColour(true)
      setForm({ ...form, color: '' })
    } else {
      setCustomColour(false)
      setForm({ ...form, color: value })
    }
  }

  function changeCategory(category: string) {
    // Non-RTO scooters have no registration number.
    setForm({ ...form, category, registrationNumber: category === 'NON_RTO' ? '' : form.registrationNumber })
  }

  function toggleMode(mode: SpeedMode) {
    setSpeedModes((current) =>
      current.includes(mode) ? current.filter((m) => m !== mode) : SPEED_MODES.filter((m) => m === mode || current.includes(m)),
    )
  }

  function onSubmit(e: FormEvent) {
    e.preventDefault()
    if (copy.problem) return
    save.mutate(toInput(form, speedModes), {
      onSuccess: async (v) => {
        // The scooter is saved first; the PDF needs its id. If the upload fails the scooter page offers a retry.
        let notice: string | undefined
        try {
          if (copy.file) await uploadCopy.mutateAsync({ vehicleId: v.id, file: copy.file })
          else if (copy.removeExisting && vehicle?.insuranceCopy) await deleteCopy.mutateAsync(v.id)
        } catch (err) {
          notice = `The scooter was saved, but the insurance copy could not be ${copy.file ? 'uploaded' : 'removed'}: ${
            err instanceof Error ? err.message : 'unknown error'
          }. Try again below.`
        }
        navigate(`/customers/${customerId}/vehicles/${v.id}`, { state: notice ? { notice } : undefined })
      },
    })
  }

  function renderField(f: FieldDef) {
    const value = form[f.name]
    const invalid = !!errors[f.name]
    const disabled = f.name === 'registrationNumber' && nonRto
    let control
    if (f.options) {
      control = (
        <Select value={value} onChange={set(f.name)} aria-invalid={invalid}>
          <option value="">—</option>
          {Object.entries(f.options).map(([k, label]) => (
            <option key={k} value={k}>
              {label}
            </option>
          ))}
        </Select>
      )
    } else {
      const type = f.kind === 'number' ? 'number' : f.kind === 'date' ? 'date' : 'text'
      control = (
        <Input
          type={type}
          value={value}
          onChange={f.name === 'purchaseDate' ? (e) => changePurchaseDate(e.target.value) : set(f.name)}
          step={f.step}
          min={f.kind === 'number' ? 0 : undefined}
          max={f.name === 'purchaseDate' ? today() : undefined}
          className={`${f.kind === 'upper' ? 'uppercase' : ''} disabled:bg-slate-100 disabled:text-slate-400`}
          disabled={disabled}
          aria-invalid={invalid}
        />
      )
    }
    return (
      <Field
        key={f.name}
        label={f.label}
        required={f.required}
        error={errors[f.name]}
        hint={disabled ? 'Not needed for Non-RTO scooters' : f.hint}
      >
        {control}
      </Field>
    )
  }

  return (
    <form onSubmit={onSubmit} className="mx-auto max-w-3xl space-y-5" noValidate>
      <div>
        <Link to={backTo} className="text-sm text-slate-500 hover:text-slate-700">
          ← Back
        </Link>
        <h1 className="mt-1 text-xl font-semibold">{vehicle ? `Edit ${vehicleTitle(vehicle)}` : 'Add scooter'}</h1>
        <p className="text-sm text-slate-500">Owner: {customerName}</p>
      </div>

      <ErrorBanner error={save.error} />

      <Card title="Scooter">
        <div className="grid gap-4 sm:grid-cols-2">
          <Field
            label="Sold by"
            required
            error={errors.soldBy}
            className="sm:col-span-2"
            hint={
              form.soldBy === 'OUTSIDE'
                ? 'Bought elsewhere, brought in for service only: no purchase bill or free services. An approximate purchase date is fine.'
                : 'Sold by this showroom: gets the purchase bill and free services.'
            }
          >
            <div className="flex flex-wrap gap-4 pt-1">
              {(Object.keys(SOLD_BY_LABELS) as (keyof typeof SOLD_BY_LABELS)[]).map((s) => (
                <label key={s} className="inline-flex items-center gap-2 text-sm">
                  <input type="radio" name="soldBy" value={s} checked={form.soldBy === s} onChange={set('soldBy')} />
                  {SOLD_BY_LABELS[s]}
                </label>
              ))}
            </div>
          </Field>
          <Field
            label="Model"
            required
            error={errors.vehicleModelId}
            hint={
              selectedModel
                ? 'Details below were filled from this model. Change any that differ for this scooter.'
                : vehicle && !vehicle.vehicleModelId
                  ? `Was "${vehicle.modelName}". Pick its model to link it.`
                  : undefined
            }
          >
            <Select value={form.vehicleModelId} onChange={(e) => changeModel(e.target.value)} aria-invalid={!!errors.vehicleModelId}>
              <option value="">Select a model</option>
              {modelOptions.map((m) => (
                <option key={m.id} value={m.id}>
                  {m.name}
                  {m.active ? '' : ' (discontinued)'}
                </option>
              ))}
            </Select>
            {modelOptions.length === 0 && (
              <span className="mt-1 block text-xs text-amber-600">
                {can('editModels') ? (
                  <>
                    No models onboarded yet. <Link to="/vehicles/models/new" className="underline">Onboard one</Link> first.
                  </>
                ) : (
                  'No models onboarded yet. Ask the owner to add one first.'
                )}
              </span>
            )}
          </Field>
          <Field label="Category" required error={errors.category} hint={nonRto ? 'Low-speed, no registration needed' : 'Must be registered with the RTO'}>
            <Select value={form.category} onChange={(e) => changeCategory(e.target.value)} aria-invalid={!!errors.category}>
              {CATEGORIES.map((c) => (
                <option key={c} value={c}>
                  {CATEGORY_LABELS[c]}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Colour" error={errors.color} hint={!form.vehicleModelId ? 'Choose a model first' : undefined}>
            <Select value={customColour ? OTHER_COLOUR : form.color} onChange={(e) => changeColour(e.target.value)} disabled={!form.vehicleModelId}>
              <option value="">—</option>
              {colours.map((c) => (
                <option key={c} value={c}>
                  {c}
                </option>
              ))}
              <option value={OTHER_COLOUR}>Other (type it)</option>
            </Select>
          </Field>
          {customColour && (
            <Field label="Colour name" error={errors.color}>
              <Input value={form.color} onChange={set('color')} maxLength={50} autoFocus />
            </Field>
          )}
          <Field label="Manufacture year" error={errors.manufactureYear}>
            <Input type="number" value={form.manufactureYear} onChange={set('manufactureYear')} min={2000} />
          </Field>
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
                    <input type="checkbox" checked={checked} onChange={() => toggleMode(mode)} className="accent-brand-600" />
                    {SPEED_MODE_LABELS[mode]}
                  </label>
                )
              })}
            </div>
            <p className="mt-1 text-xs text-slate-500">Tick every riding mode this scooter offers.</p>
          </fieldset>
        </div>
      </Card>

      {SECTIONS.map((section) => (
        <Card key={section.title} title={section.title}>
          <div className="grid gap-4 sm:grid-cols-2">
            {section.fields.map(renderField)}
            {section.title === 'Warranty and insurance' && (
              <InsuranceCopyPicker
                existing={vehicle?.insuranceCopy ?? null}
                file={copy.file}
                removeExisting={copy.removeExisting}
                problem={copy.problem}
                onChange={setCopy}
              />
            )}
          </div>
        </Card>
      ))}

      <Card title="Status and remarks">
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Ownership status">
            <Select value={form.status} onChange={set('status')}>
              {Object.entries(STATUS_LABELS).map(([k, label]) => (
                <option key={k} value={k}>
                  {label}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Remarks" error={errors.remarks} className="sm:col-span-2">
            <Textarea rows={2} value={form.remarks} onChange={set('remarks')} maxLength={1000} />
          </Field>
        </div>
      </Card>

      <div className="flex justify-end gap-2">
        <Button variant="secondary" onClick={() => navigate(backTo)}>
          Cancel
        </Button>
        <Button type="submit" disabled={save.isPending || uploadCopy.isPending || deleteCopy.isPending}>
          {save.isPending || uploadCopy.isPending || deleteCopy.isPending ? 'Saving…' : vehicle ? 'Save changes' : 'Add scooter'}
        </Button>
      </div>
    </form>
  )
}
