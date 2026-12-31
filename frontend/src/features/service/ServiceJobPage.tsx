import { useState, type FormEvent, type ReactNode } from 'react'
import { Link, useParams } from 'react-router'
import { Badge, Button, Card, ErrorBanner, Field, Input, Spinner, Textarea } from '../../components/ui'
import { fieldErrorsOf } from '../../lib/errors'
import { formatDate, formatDateTime } from '../../lib/format'
import { formatRupees, SOLD_BY_LABELS } from '../vehicles/labels'
import { useCan } from '../auth/permissions'
import { useChangeJobStatus, useServiceJob, useUpdateServiceJob } from './api'
import { JOB_STATUS_LABELS, JOB_STATUS_TONES, jobTypeLabel, MOVE_LABELS } from './labels'
import { toPartInputs, toRows } from './parts'
import { PartsEditor } from './PartsEditor'
import type { JobStatus, ServiceJob } from './types'
import { mechanicChoiceOf, mechanicInput, type MechanicChoice } from '../employees/employeeHelpers'
import { MechanicField } from '../employees/MechanicField'

/** Order of the status buttons; CANCELLED last and styled as a danger action. */
const MOVE_ORDER: JobStatus[] = ['IN_PROGRESS', 'READY', 'DELIVERED', 'OPEN', 'CANCELLED']

function Detail({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div>
      <dt className="text-xs font-medium uppercase tracking-wide text-slate-500">{label}</dt>
      <dd className="mt-0.5 text-sm text-slate-900">{children === null || children === '' || children === undefined ? '—' : children}</dd>
    </div>
  )
}

/** Route: /service/:jobId */
export function ServiceJobPage() {
  const can = useCan()
  const jobId = Number(useParams().jobId)
  const { data: job, error, isPending } = useServiceJob(jobId)
  const move = useChangeJobStatus(jobId)

  if (isPending) return <Spinner />
  if (error || !job) {
    return (
      <div className="mx-auto max-w-3xl space-y-4">
        <Link to="/service" className="text-sm text-slate-500 hover:text-slate-700">
          ← Service
        </Link>
        <ErrorBanner error={error} />
      </div>
    )
  }

  function onMove(status: JobStatus) {
    if (status === 'CANCELLED') {
      const reason = window.prompt(`Why is job ${job!.jobNumber} being cancelled? (required)`)
      if (reason && reason.trim()) move.mutate({ status, reason: reason.trim() })
      return
    }
    if (status === 'DELIVERED' && !window.confirm(`Deliver ${job!.vehicle.modelName} back to ${job!.customer.fullName}? The job is closed after this.`)) return
    move.mutate({ status })
  }

  const editable = job.nextStatuses.length > 0 && can('workOnJobs')

  return (
    <div className="mx-auto max-w-5xl space-y-5">
      <div>
        <Link to="/service" className="text-sm text-slate-500 hover:text-slate-700">
          ← Service
        </Link>
        <div className="mt-1 flex flex-wrap items-start justify-between gap-3">
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <h1 className="text-xl font-semibold tabular-nums">{job.jobNumber}</h1>
              <Badge tone={JOB_STATUS_TONES[job.status]}>{JOB_STATUS_LABELS[job.status]}</Badge>
            </div>
            <p className="text-sm text-slate-500">
              {jobTypeLabel(job)} · in {formatDate(job.dateIn)}
              {job.promisedDate ? ` · promised by ${formatDate(job.promisedDate)}` : ''}
            </p>
          </div>
          <div className="flex flex-wrap gap-2">
            <a
              href={`${job.jobCardPdfUrl}?inline=true`}
              target="_blank"
              rel="noreferrer"
              className="inline-flex items-center rounded-md border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              Print job card
            </a>
            {job.billPdfUrl && (
              <a
                href={`${job.billPdfUrl}?inline=true`}
                target="_blank"
                rel="noreferrer"
                className="inline-flex items-center rounded-md border border-brand-600 bg-white px-3 py-2 text-sm font-medium text-brand-700 hover:bg-brand-50"
              >
                Print bill
              </a>
            )}
            {MOVE_ORDER.filter((s) => can('workOnJobs') && job.nextStatuses.includes(s)).map((s) => (
              <Button
                key={s}
                variant={s === 'CANCELLED' ? 'danger' : s === 'OPEN' ? 'secondary' : 'primary'}
                onClick={() => onMove(s)}
                disabled={move.isPending}
              >
                {s === 'IN_PROGRESS' && job.status === 'READY' ? 'Back to work' : MOVE_LABELS[s]}
              </Button>
            ))}
          </div>
        </div>
      </div>

      <ErrorBanner error={move.error} />
      {job.status === 'CANCELLED' && (
        <div className="rounded-md border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          Cancelled {formatDateTime(job.cancelledAt)}: {job.cancelReason}
        </div>
      )}

      <div className="grid gap-5 lg:grid-cols-2">
        <Card title="Customer">
          <dl className="grid grid-cols-2 gap-4">
            <Detail label="Name">
              {can('customers') ? (
                <Link to={`/customers/${job.customer.id}`} className="text-brand-700 hover:underline">
                  {job.customer.fullName}
                </Link>
              ) : (
                job.customer.fullName
              )}
            </Detail>
            <Detail label="Mobile">{job.customer.primaryMobile}</Detail>
            <Detail label="Customer code">{job.customer.customerCode}</Detail>
          </dl>
        </Card>
        <Card title="Scooter">
          <dl className="grid grid-cols-2 gap-4">
            <Detail label="Model">
              <Link to={`/customers/${job.customer.id}/vehicles/${job.vehicle.id}`} className="text-brand-700 hover:underline">
                {job.vehicle.modelName}
              </Link>
            </Detail>
            <Detail label="Sold by">{SOLD_BY_LABELS[job.vehicle.soldBy]}</Detail>
            <Detail label="Registration">{job.vehicle.registrationNumber}</Detail>
            <Detail label="Chassis (VIN)">{job.vehicle.chassisNumber}</Detail>
          </dl>
        </Card>
      </div>

      {editable ? (
        <JobEditor key={job.id + job.status} job={job} />
      ) : (
        <Card title="Work">
          <dl className="grid gap-4 sm:grid-cols-2">
            <Detail label="Customer's complaints">
              <span className="whitespace-pre-wrap">{job.complaints}</span>
            </Detail>
            <Detail label="Work done">{job.workDone && <span className="whitespace-pre-wrap">{job.workDone}</span>}</Detail>
            <Detail label="Mechanic">{job.mechanicName}</Detail>
            <Detail label="Odometer">{job.odometerKm != null ? `${job.odometerKm} km` : null}</Detail>
            <Detail label="Labour charge">{job.labourCharge != null ? formatRupees(job.labourCharge) : null}</Detail>
            <Detail label="Delivered">{job.deliveredAt ? formatDateTime(job.deliveredAt) : null}</Detail>
          </dl>
        </Card>
      )}
      {!editable && <ChargesCard job={job} />}
    </div>
  )
}

/** Work details, editable while the scooter is in the workshop. */
function JobEditor({ job }: { job: ServiceJob }) {
  const save = useUpdateServiceJob(job.id)
  const str = (v: number | string | null) => (v == null ? '' : String(v))
  const [form, setForm] = useState({
    odometerKm: str(job.odometerKm),
    complaints: job.complaints,
    workDone: str(job.workDone),
    promisedDate: str(job.promisedDate),
    labourCharge: str(job.labourCharge),
  })
  const [parts, setParts] = useState(() => toRows(job.parts))
  const [mechanic, setMechanic] = useState<MechanicChoice>(() => mechanicChoiceOf(job))
  const [saved, setSaved] = useState(false)
  const set = (k: keyof typeof form) => (e: { target: { value: string } }) => {
    setSaved(false)
    setForm({ ...form, [k]: e.target.value })
  }
  const errors = fieldErrorsOf(save.error)

  function onSubmit(e: FormEvent) {
    e.preventDefault()
    const blank = (v: string) => (v.trim() === '' ? null : v.trim())
    save.mutate(
      {
        odometerKm: form.odometerKm.trim() === '' ? null : Number(form.odometerKm),
        complaints: form.complaints,
        workDone: blank(form.workDone),
        ...mechanicInput(mechanic),
        promisedDate: blank(form.promisedDate),
        labourCharge: form.labourCharge.trim() === '' ? null : Number(form.labourCharge),
        parts: toPartInputs(parts),
      },
      { onSuccess: () => setSaved(true) },
    )
  }

  return (
    <form onSubmit={onSubmit} noValidate>
      <Card title="Work">
        <div className="grid gap-4 sm:grid-cols-2">
          <div className="sm:col-span-2">
            <ErrorBanner error={save.error} />
          </div>
          <Field label="Customer's complaints" required error={errors.complaints} className="sm:col-span-2">
            <Textarea rows={3} value={form.complaints} onChange={set('complaints')} maxLength={1000} />
          </Field>
          <Field label="Work done" error={errors.workDone} className="sm:col-span-2">
            <Textarea rows={4} value={form.workDone} onChange={set('workDone')} maxLength={2000} placeholder="What the mechanic checked, repaired or replaced" />
          </Field>
          <MechanicField
            value={mechanic}
            onChange={(m) => {
              setSaved(false)
              setMechanic(m)
            }}
            current={job.mechanicId != null && job.mechanicName ? { id: job.mechanicId, name: job.mechanicName } : null}
            error={errors.mechanicName ?? errors.mechanicId}
          />
          <Field label="Odometer (km)" error={errors.odometerKm}>
            <Input type="number" min={0} value={form.odometerKm} onChange={set('odometerKm')} />
          </Field>
          <Field label="Promised by" error={errors.promisedDate}>
            <Input type="date" value={form.promisedDate} onChange={set('promisedDate')} min={job.dateIn} />
          </Field>
          <Field label="Labour charge (₹)" error={errors.labourCharge} hint="No GST on service">
            <Input type="number" min={0} step="0.01" value={form.labourCharge} onChange={set('labourCharge')} />
          </Field>
          <div className="border-t border-slate-200 pt-4 sm:col-span-2">
            <h3 className="mb-3 text-sm font-semibold text-slate-700">Parts used</h3>
            <PartsEditor
              rows={parts}
              onChange={(rows) => {
                setSaved(false)
                setParts(rows)
              }}
              labour={form.labourCharge.trim() === '' ? null : Number(form.labourCharge)}
              errors={errors}
              errorPrefix="parts"
            />
          </div>
          <div className="flex items-center justify-end gap-3 sm:col-span-2">
            {saved && <span className="text-sm text-brand-700">Saved</span>}
            <Button type="submit" disabled={save.isPending}>
              {save.isPending ? 'Saving…' : 'Save'}
            </Button>
          </div>
        </div>
      </Card>
    </form>
  )
}

/** Read-only bill for a delivered or cancelled job: labour, parts and total. */
function ChargesCard({ job }: { job: ServiceJob }) {
  return (
    <Card title={job.status === 'DELIVERED' ? 'Bill' : 'Charges'}>
      <table className="min-w-full text-sm">
        <thead className="text-left text-xs font-medium uppercase tracking-wide text-slate-500">
          <tr>
            <th className="py-2">Description</th>
            <th className="py-2 text-right">Qty</th>
            <th className="py-2 text-right">Rate</th>
            <th className="py-2 text-right">Amount</th>
          </tr>
        </thead>
        <tbody className="divide-y divide-slate-100">
          <tr>
            <td className="py-2">{job.type === 'FREE_SERVICE' ? `Labour (free service ${job.freeServiceNumber})` : 'Labour'}</td>
            <td />
            <td />
            <td className="py-2 text-right tabular-nums">{job.labourCharge == null ? '—' : formatRupees(job.labourCharge)}</td>
          </tr>
          {job.parts.map((p) => (
            <tr key={p.id}>
              <td className="py-2">
                {p.name}
                {p.partNumber && <span className="text-slate-500"> ({p.partNumber})</span>}
              </td>
              <td className="py-2 text-right tabular-nums">{p.quantity}</td>
              <td className="py-2 text-right tabular-nums">{formatRupees(p.unitPrice)}</td>
              <td className="py-2 text-right tabular-nums">{p.underWarranty ? <span className="text-slate-500">Warranty · ₹0</span> : formatRupees(p.amount)}</td>
            </tr>
          ))}
        </tbody>
        <tfoot>
          <tr className="border-t border-slate-200 text-base font-semibold">
            <td className="pt-3" colSpan={3}>
              Total <span className="text-xs font-normal text-slate-400">(no GST)</span>
            </td>
            <td className="pt-3 text-right tabular-nums">{formatRupees(job.totalAmount)}</td>
          </tr>
        </tfoot>
      </table>
    </Card>
  )
}
