import { useQuery } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { Badge, Button, Card, ErrorBanner, Field, Input, Select, Spinner, Textarea } from '../../components/ui'
import { api } from '../../lib/api'
import { fieldErrorsOf } from '../../lib/errors'
import { formatDate } from '../../lib/format'
import type { Customer } from '../customers/types'
import { useVehicleModels } from '../vehicle-models/api'
import { useVehicle, useVehicleSearch } from '../vehicles/api'
import { CATEGORY_LABELS, formatRupees, SOLD_BY_LABELS } from '../vehicles/labels'
import type { SoldBy, Vehicle, VehicleCategory } from '../vehicles/types'
import { useOpenServiceJob, useQuickOpenServiceJob, useVehicleServiceStatus } from './api'
import { JOB_TYPE_LABELS } from './labels'
import { toPartInputs, type PartRow } from './parts'
import { PartsEditor } from './PartsEditor'
import { mechanicChoiceOf, mechanicInput, type MechanicChoice } from '../employees/employeeHelpers'
import { MechanicField } from '../employees/MechanicField'
import type { JobType, ServiceJobInput } from './types'

const today = () => new Date().toLocaleDateString('en-CA')
const MOBILE = /^[6-9]\d{9}$/
const blank = (v: string) => (v.trim() === '' ? null : v.trim())
const num = (v: string) => (v.trim() === '' ? null : Number(v))

interface JobForm {
  type: JobType
  dateIn: string
  odometerKm: string
  complaints: string
  promisedDate: string
  labourCharge: string
}

interface WalkInForm {
  mobile: string
  fullName: string
  vehicleModelId: string
  category: VehicleCategory
  chassisNumber: string
  motorNumber: string
  registrationNumber: string
  color: string
  purchaseDate: string
  soldBy: SoldBy
}

/** Route: /service/new, optionally ?customerId=&vehicleId= to start from a scooter's page. */
export function NewServiceJobPage() {
  const [params, setParams] = useSearchParams()
  const customerId = params.get('customerId') ? Number(params.get('customerId')) : undefined
  const vehicleId = params.get('vehicleId') ? Number(params.get('vehicleId')) : undefined
  const navigate = useNavigate()

  const selected = useVehicle(customerId ?? 0, vehicleId)
  const vehicle = vehicleId ? selected.data : undefined
  const status = useVehicleServiceStatus(customerId ?? 0, vehicleId ?? 0, vehicleId !== undefined)
  const [walkIn, setWalkIn] = useState(false)
  const [parts, setParts] = useState<PartRow[]>([])
  const [mechanic, setMechanic] = useState<MechanicChoice>(() => mechanicChoiceOf())

  const [job, setJob] = useState<JobForm>({
    type: 'PAID_SERVICE',
    dateIn: today(),
    odometerKm: '',
    complaints: '',
    promisedDate: '',
    labourCharge: '',
  })
  const [w, setW] = useState<WalkInForm>({
    mobile: '',
    fullName: '',
    vehicleModelId: '',
    category: 'RTO',
    chassisNumber: '',
    motorNumber: '',
    registrationNumber: '',
    color: '',
    purchaseDate: '',
    soldBy: 'OUTSIDE',
  })
  const setJ = (k: keyof JobForm) => (e: { target: { value: string } }) => setJob({ ...job, [k]: e.target.value })
  const setWk = (k: keyof WalkInForm) => (e: { target: { value: string } }) => setW({ ...w, [k]: e.target.value })

  const open = useOpenServiceJob()
  const quick = useQuickOpenServiceJob()
  const save = walkIn ? quick : open
  const errors = fieldErrorsOf(save.error)
  const err = (key: string) => errors[`job.${key}`] ?? errors[key]

  // Free service: only for scooters sold by Mahadev EV that have one left.
  const s = status.data
  const freeAllowed = walkIn ? w.soldBy === 'MAHADEV_EV' : !!s && s.soldBy === 'MAHADEV_EV' && s.nextFreeService != null
  const freeLabour = s?.freeServiceLabourCharge ?? 450
  const blocked = !walkIn && !!s?.activeJob

  function jobInput(): ServiceJobInput {
    return {
      type: job.type,
      freeServiceNumber: null,
      dateIn: job.dateIn,
      odometerKm: num(job.odometerKm),
      complaints: job.complaints,
      ...mechanicInput(mechanic),
      promisedDate: blank(job.promisedDate),
      labourCharge: num(job.labourCharge),
      parts: toPartInputs(parts),
    }
  }

  function onSubmit(e: FormEvent) {
    e.preventDefault()
    const done = { onSuccess: (j: { id: number }) => navigate(`/service/${j.id}`) }
    if (walkIn) {
      quick.mutate(
        {
          customerId: existing.data?.id ?? null,
          customer: existing.data ? null : { fullName: w.fullName, primaryMobile: w.mobile },
          vehicle: {
            vehicleModelId: num(w.vehicleModelId),
            category: w.category,
            chassisNumber: w.chassisNumber,
            motorNumber: w.motorNumber,
            registrationNumber: w.category === 'RTO' ? blank(w.registrationNumber) : null,
            color: blank(w.color),
            purchaseDate: w.purchaseDate,
            soldBy: w.soldBy,
            speedModes: [],
          },
          job: jobInput(),
        },
        done,
      )
    } else if (customerId && vehicleId) {
      open.mutate({ customerId, vehicleId, input: jobInput() }, done)
    }
  }

  // Walk-in: is the mobile number already a customer?
  const existing = useQuery({
    queryKey: ['customers', 'lookup', w.mobile],
    queryFn: () => api.get<Customer>('/customers/lookup', { mobile: w.mobile }),
    enabled: walkIn && MOBILE.test(w.mobile),
    retry: false,
  })
  const models = useVehicleModels(true)

  const pickScooter = (v: Vehicle) => {
    setWalkIn(false)
    setParams({ customerId: String(v.owner.id), vehicleId: String(v.id) }, { replace: true })
  }

  const haveScooter = walkIn || (vehicle !== undefined && s !== undefined)

  return (
    <form onSubmit={onSubmit} className="mx-auto max-w-3xl space-y-5" noValidate>
      <div>
        <Link to="/service" className="text-sm text-slate-500 hover:text-slate-700">
          ← Service
        </Link>
        <h1 className="mt-1 text-xl font-semibold">New service job</h1>
      </div>

      <ErrorBanner error={save.error} />

      <Card
        title="Scooter"
        actions={
          (vehicleId || walkIn) && (
            <Button
              variant="ghost"
              className="text-xs"
              onClick={() => {
                setWalkIn(false)
                setParams({}, { replace: true })
              }}
            >
              Change
            </Button>
          )
        }
      >
        {!vehicleId && !walkIn && <ScooterSearch onPick={pickScooter} onWalkIn={() => setWalkIn(true)} />}

        {vehicleId && !walkIn && (selected.isPending || status.isPending) && <Spinner />}
        {vehicleId && !walkIn && <ErrorBanner error={selected.error ?? status.error} />}
        {vehicle && s && !walkIn && (
          <div className="space-y-3 text-sm">
            <div className="flex flex-wrap items-center gap-2">
              <span className="font-medium">{vehicle.modelName}</span>
              <span className="text-slate-500">{vehicle.registrationNumber ?? vehicle.chassisNumber}</span>
              <Badge tone={vehicle.soldBy === 'OUTSIDE' ? 'blue' : 'green'}>{SOLD_BY_LABELS[vehicle.soldBy]}</Badge>
            </div>
            <p className="text-slate-600">
              {vehicle.owner.fullName} · {vehicle.owner.primaryMobile} · bought {formatDate(vehicle.purchaseDate)}
            </p>
            <p className="text-slate-600">
              Battery warranty:{' '}
              <WarrantyText w={s.batteryWarranty} /> · Motor warranty: <WarrantyText w={s.vehicleWarranty} />
            </p>
            {s.soldBy === 'MAHADEV_EV' && (
              <p className="text-slate-600">
                {s.nextFreeService != null
                  ? `Free service ${s.nextFreeService} of ${s.freeServices.length} available (from ${formatDate(
                      s.freeServices[s.nextFreeService - 1].dueDate,
                    )}).`
                  : `All ${s.freeServices.length} free services are used.`}
              </p>
            )}
            {s.activeJob && (
              <div role="alert" className="rounded-md border border-amber-200 bg-amber-50 px-3 py-2 text-amber-800">
                Already in the workshop on job{' '}
                <Link to={`/service/${s.activeJob.id}`} className="font-medium underline">
                  {s.activeJob.jobNumber}
                </Link>
                . Deliver or cancel it before opening a new one.
              </div>
            )}
          </div>
        )}

        {walkIn && (
          <div className="grid gap-4 sm:grid-cols-2">
            <p className="text-sm text-slate-500 sm:col-span-2">New customer or a scooter bought outside. Enter the mobile: an existing customer is picked up, otherwise a new one is added. The scooter is saved to the customer, then the job is opened.</p>
            <Field label="Customer mobile" required error={errors['customer.primaryMobile']}>
              <Input value={w.mobile} onChange={setWk('mobile')} inputMode="numeric" maxLength={10} autoFocus />
            </Field>
            {existing.data ? (
              <Field label="Customer">
                <p className="pt-2 text-sm">
                  {existing.data.fullName} <span className="text-slate-500">({existing.data.customerCode}, already a customer)</span>
                </p>
              </Field>
            ) : (
              <Field label="Customer name" required error={errors['customer.fullName']} hint={MOBILE.test(w.mobile) && !existing.isPending ? 'New customer' : undefined}>
                <Input value={w.fullName} onChange={setWk('fullName')} maxLength={150} />
              </Field>
            )}
            <Field label="Sold by" required className="sm:col-span-2">
              <div className="flex flex-wrap gap-4 pt-1">
                {(Object.keys(SOLD_BY_LABELS) as SoldBy[]).map((k) => (
                  <label key={k} className="inline-flex items-center gap-2 text-sm">
                    <input type="radio" name="soldBy" value={k} checked={w.soldBy === k} onChange={setWk('soldBy')} />
                    {SOLD_BY_LABELS[k]}
                  </label>
                ))}
              </div>
            </Field>
            <Field label="Model" required error={errors['vehicle.vehicleModelId']}>
              <Select
                value={w.vehicleModelId}
                onChange={(e) => {
                  const m = models.data?.find((x) => String(x.id) === e.target.value)
                  setW({ ...w, vehicleModelId: e.target.value, category: m?.category ?? w.category })
                }}
              >
                <option value="">Select a model</option>
                {models.data?.map((m) => (
                  <option key={m.id} value={m.id}>
                    {m.name}
                  </option>
                ))}
              </Select>
            </Field>
            <Field label="Category" required>
              <Select value={w.category} onChange={setWk('category')}>
                {(Object.keys(CATEGORY_LABELS) as VehicleCategory[]).map((c) => (
                  <option key={c} value={c}>
                    {CATEGORY_LABELS[c]}
                  </option>
                ))}
              </Select>
            </Field>
            <Field label="Chassis number (VIN)" required error={errors['vehicle.chassisNumber']}>
              <Input value={w.chassisNumber} onChange={setWk('chassisNumber')} className="uppercase" maxLength={30} />
            </Field>
            <Field label="Motor number" required error={errors['vehicle.motorNumber']}>
              <Input value={w.motorNumber} onChange={setWk('motorNumber')} className="uppercase" maxLength={30} />
            </Field>
            {w.category === 'RTO' && (
              <Field label="Registration number" error={errors['vehicle.registrationNumber']}>
                <Input value={w.registrationNumber} onChange={setWk('registrationNumber')} className="uppercase" maxLength={20} />
              </Field>
            )}
            <Field label="Colour">
              <Input value={w.color} onChange={setWk('color')} maxLength={50} />
            </Field>
            <Field label="Purchase date" required error={errors['vehicle.purchaseDate']} hint="Approximate is fine">
              <Input type="date" value={w.purchaseDate} onChange={setWk('purchaseDate')} max={today()} />
            </Field>
          </div>
        )}
      </Card>

      {haveScooter && (
        <Card title="Job">
          <div className="grid gap-4 sm:grid-cols-2">
            <Field
              label="Job type"
              required
              error={err('type')}
              hint={
                job.type === 'FREE_SERVICE'
                  ? `Usual labour charge ${formatRupees(freeLabour)}; change it below if needed`
                  : !freeAllowed
                    ? 'Free service: only for scooters sold by Mahadev EV with one left'
                    : undefined
              }
            >
              <Select
                value={job.type}
                onChange={(e) => {
                  const type = e.target.value as JobType
                  // A free service starts at the usual labour charge; it can still be changed.
                  const labourCharge = type === 'FREE_SERVICE' && job.labourCharge.trim() === '' ? String(freeLabour) : job.labourCharge
                  setJob({ ...job, type, labourCharge })
                }}
              >
                {(Object.keys(JOB_TYPE_LABELS) as JobType[]).map((t) => (
                  <option key={t} value={t} disabled={t === 'FREE_SERVICE' && !freeAllowed}>
                    {t === 'FREE_SERVICE' && !walkIn && s?.nextFreeService ? `Free service ${s.nextFreeService}` : JOB_TYPE_LABELS[t]}
                  </option>
                ))}
              </Select>
            </Field>
            <Field label="Date in" required error={err('dateIn')}>
              <Input type="date" value={job.dateIn} onChange={setJ('dateIn')} max={today()} />
            </Field>
            <Field label="Odometer (km)" error={err('odometerKm')}>
              <Input type="number" min={0} value={job.odometerKm} onChange={setJ('odometerKm')} />
            </Field>
            <Field label="Promised by" error={err('promisedDate')}>
              <Input type="date" value={job.promisedDate} onChange={setJ('promisedDate')} min={job.dateIn} />
            </Field>
            <Field label="Customer's complaints" required error={err('complaints')} className="sm:col-span-2">
              <Textarea rows={3} value={job.complaints} onChange={setJ('complaints')} maxLength={1000} placeholder="e.g. Battery drains fast, brake noise" />
            </Field>
            <MechanicField value={mechanic} onChange={setMechanic} error={err('mechanicName') ?? err('mechanicId')} />
            <Field label="Labour charge (₹)" error={err('labourCharge')} hint="Can be filled in or changed later. No GST on service.">
              <Input type="number" min={0} step="0.01" value={job.labourCharge} onChange={setJ('labourCharge')} />
            </Field>
          </div>
        </Card>
      )}

      {haveScooter && (
        <Card title="Parts used">
          <PartsEditor
            rows={parts}
            onChange={setParts}
            labour={num(job.labourCharge)}
            errors={errors}
            errorPrefix={walkIn ? 'job.parts' : 'parts'}
          />
        </Card>
      )}

      {haveScooter && (
        <div className="flex justify-end gap-2">
          <Button variant="secondary" onClick={() => navigate('/service')}>
            Cancel
          </Button>
          <Button type="submit" disabled={save.isPending || blocked}>
            {save.isPending ? 'Opening…' : 'Open job'}
          </Button>
        </div>
      )}
    </form>
  )
}

function WarrantyText({ w }: { w: { validUntil: string | null; valid: boolean } }) {
  if (!w.validUntil) return <span className="text-slate-400">not recorded</span>
  return <span className={w.valid ? 'text-brand-700' : 'text-red-600'}>{w.valid ? `valid till ${formatDate(w.validUntil)}` : `expired ${formatDate(w.validUntil)}`}</span>
}

/** Finds the scooter by mobile, chassis, registration or name; or starts a walk-in. */
function ScooterSearch({ onPick, onWalkIn }: { onPick: (v: Vehicle) => void; onWalkIn: () => void }) {
  const [q, setQ] = useState('')
  const search = useVehicleSearch({ q, status: '', page: 0, size: 8 })
  const enough = q.trim().length >= 3

  return (
    <div className="space-y-3">
      <Input
        type="search"
        value={q}
        onChange={(e) => setQ(e.target.value)}
        placeholder="Search Mahadev EV customers by mobile, chassis no., registration no. or name"
        autoFocus
        aria-label="Find the scooter"
      />
      {enough && search.data && (
        <ul className="divide-y divide-slate-100 rounded-lg border border-slate-200">
          {search.data.content.length === 0 && <li className="px-3 py-3 text-sm text-slate-500">No scooter found.</li>}
          {search.data.content.map((v) => (
            <li key={v.id}>
              <button type="button" onClick={() => onPick(v)} className="flex w-full flex-wrap items-center justify-between gap-2 px-3 py-2 text-left text-sm hover:bg-slate-50">
                <span>
                  <span className="font-medium">{v.modelName}</span>{' '}
                  <span className="text-slate-500">{v.registrationNumber ?? v.chassisNumber}</span>
                  {v.soldBy === 'OUTSIDE' && (
                    <span className="ml-2">
                      <Badge tone="blue">Outside</Badge>
                    </span>
                  )}
                </span>
                <span className="text-slate-500">
                  {v.owner.fullName} · {v.owner.primaryMobile}
                </span>
              </button>
            </li>
          ))}
        </ul>
      )}
      <p className="text-sm text-slate-500">
        Not found?{' '}
        <button type="button" onClick={onWalkIn} className="font-medium text-brand-700 hover:underline">
          Add new customer / outside scooter
        </button>
      </p>
    </div>
  )
}
