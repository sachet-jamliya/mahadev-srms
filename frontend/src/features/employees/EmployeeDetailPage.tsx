import { useState, type FormEvent, type ReactNode } from 'react'
import { Link, useLocation, useParams } from 'react-router'
import { Badge, Button, Card, ErrorBanner, Field, Input, Spinner } from '../../components/ui'
import { fieldErrorsOf } from '../../lib/errors'
import { blankToNull, formatDate, formatDateTime, humanize } from '../../lib/format'
import { RELATION_LABELS } from '../customers/types'
import { DownloadInvoiceLink } from '../invoices/DownloadInvoiceLink'
import { formatRupees } from '../vehicles/labels'
import { useChangeEmployeeStatus, useEmployee, useEmployeeDocuments, useEmployeeWork } from './api'
import { EMPLOYEE_KYC_SLOTS, initials } from './employeeHelpers'
import { designationLabel, type Employee } from './types'

export function EmployeeDetailPage() {
  const id = Number(useParams().employeeId)
  const { data: employee, error, isPending } = useEmployee(id)
  const notice = (useLocation().state as { notice?: string } | null)?.notice

  if (isPending) return <Spinner />
  if (error) {
    return (
      <div className="mx-auto max-w-3xl space-y-4">
        <BackLink />
        <ErrorBanner error={error} />
      </div>
    )
  }

  return (
    <div className="mx-auto max-w-6xl space-y-5">
      <Header employee={employee} />
      {notice && (
        <div role="alert" className="rounded-md border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">
          {notice}
        </div>
      )}
      <div className="grid gap-5 lg:grid-cols-3">
        <div className="space-y-5 lg:col-span-2">
          <ProfileCard employee={employee} />
          <DocumentsCard employeeId={id} />
          <WorkCard employeeId={id} />
        </div>
        <div className="space-y-5">
          <LettersCard employee={employee} />
          <StatusCard employee={employee} />
        </div>
      </div>
    </div>
  )
}

function BackLink() {
  return (
    <Link to="/employees" className="text-sm text-slate-500 hover:text-slate-700">
      ← Employees
    </Link>
  )
}

function Header({ employee }: { employee: Employee }) {
  const working = employee.status === 'ACTIVE'
  return (
    <div>
      <BackLink />
      <div className="mt-1 flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-4">
          <div className="flex h-14 w-14 shrink-0 items-center justify-center overflow-hidden rounded-full bg-slate-100 text-base font-semibold text-slate-500">
            {employee.photoUrl ? <img src={employee.photoUrl} alt={employee.fullName} className="h-14 w-14 object-cover" /> : initials(employee.fullName)}
          </div>
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <h1 className="text-xl font-semibold">{employee.fullName}</h1>
              {working ? <Badge tone="green">Working</Badge> : <Badge tone="slate">Left</Badge>}
            </div>
            <p className="text-sm text-slate-500">
              {employee.employeeCode} · {designationLabel(employee.designation)} · Joined {formatDate(employee.joiningDate)}
            </p>
          </div>
        </div>
        <Link
          to={`/employees/${employee.id}/edit`}
          className="inline-flex items-center rounded-md bg-brand-600 px-3 py-2 text-sm font-medium text-white hover:bg-brand-700"
        >
          Edit
        </Link>
      </div>
    </div>
  )
}

function Detail({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div>
      <dt className="text-xs font-medium uppercase tracking-wide text-slate-500">{label}</dt>
      <dd className="mt-0.5 text-sm text-slate-900">{children || '—'}</dd>
    </div>
  )
}

function ProfileCard({ employee: e }: { employee: Employee }) {
  const address = [e.addressLine1, e.addressLine2, [e.city, e.state].filter(Boolean).join(', '), e.pinCode].filter(Boolean).join(', ')
  return (
    <Card title="Details">
      <dl className="grid gap-4 sm:grid-cols-2">
        <Detail label="Mobile">{e.primaryMobile}</Detail>
        <Detail label="Alternate mobile">{e.alternateMobile}</Detail>
        {e.relationType && <Detail label={RELATION_LABELS[e.relationType].name}>{e.relativeName}</Detail>}
        <Detail label="Gender">{e.gender && humanize(e.gender)}</Detail>
        <Detail label="Date of birth">{e.dateOfBirth && formatDate(e.dateOfBirth)}</Detail>
        <Detail label="Email">{e.email}</Detail>
        <Detail label="Monthly salary">{e.monthlySalary != null && formatRupees(e.monthlySalary)}</Detail>
        <Detail label="Emergency contact">
          {e.emergencyContactName || e.emergencyContactMobile
            ? [e.emergencyContactName, e.emergencyContactMobile].filter(Boolean).join(' · ')
            : null}
        </Detail>
        <div className="sm:col-span-2">
          <Detail label="Address">{address}</Detail>
        </div>
        {e.remarks && (
          <div className="sm:col-span-2">
            <Detail label="Remarks">{e.remarks}</Detail>
          </div>
        )}
      </dl>
    </Card>
  )
}

function LetterRow({ title, url, note }: { title: string; url: string | null; note?: string }) {
  return (
    <li className="space-y-2 py-3 first:pt-0 last:pb-0">
      <div>
        <p className="text-sm font-medium">{title}</p>
        {note && <p className="text-xs text-slate-500">{note}</p>}
      </div>
      {url && (
        <div className="flex items-center gap-3">
          <DownloadInvoiceLink pdfUrl={url} />
          <a href={`${url}?inline=true`} target="_blank" rel="noreferrer" className="text-xs text-slate-600 hover:underline">
            View
          </a>
        </div>
      )}
    </li>
  )
}

function LettersCard({ employee: e }: { employee: Employee }) {
  return (
    <Card title="Letters">
      <ul className="divide-y divide-slate-100">
        <LetterRow title="Joining letter" url={e.joiningLetterUrl} note={`Dated ${formatDate(e.joiningDate)}`} />
        <LetterRow
          title="Relieving letter"
          url={e.relievingLetterUrl}
          note={e.relievingLetterUrl ? `Dated ${formatDate(e.leavingDate)}` : 'Available after marking the employee as left'}
        />
      </ul>
    </Card>
  )
}

const today = () => new Date().toLocaleDateString('en-CA')

/** Mark as left (last working day + reason), or back to working when someone rejoins. */
function StatusCard({ employee: e }: { employee: Employee }) {
  const change = useChangeEmployeeStatus(e.id)
  const [open, setOpen] = useState(false)
  const [leavingDate, setLeavingDate] = useState(today())
  const [reason, setReason] = useState('')
  const errors = fieldErrorsOf(change.error)

  function markLeft(ev: FormEvent) {
    ev.preventDefault()
    change.mutate({ status: 'LEFT', leavingDate, reason: blankToNull(reason) }, { onSuccess: () => setOpen(false) })
  }

  if (e.status === 'LEFT') {
    return (
      <Card title="Employment">
        <dl className="space-y-3">
          <Detail label="Left on">{formatDate(e.leavingDate)}</Detail>
          <Detail label="Reason">{e.leavingReason}</Detail>
        </dl>
        <div className="mt-4">
          <ErrorBanner error={change.error} />
          <Button
            variant="secondary"
            disabled={change.isPending}
            onClick={() => {
              if (window.confirm(`Mark ${e.fullName} as working again? The leaving date and relieving letter are removed.`)) {
                change.mutate({ status: 'ACTIVE' })
              }
            }}
          >
            Rejoined — mark as working
          </Button>
        </div>
      </Card>
    )
  }

  return (
    <Card title="Employment">
      {!open ? (
        <div className="space-y-3">
          <p className="text-sm text-slate-600">Working since {formatDate(e.joiningDate)}.</p>
          <Button variant="danger" onClick={() => setOpen(true)}>
            Mark as left
          </Button>
        </div>
      ) : (
        <form onSubmit={markLeft} className="space-y-3" noValidate>
          <ErrorBanner error={change.error} />
          <Field label="Last working day" required error={errors.leavingDate}>
            <Input type="date" value={leavingDate} min={e.joiningDate} onChange={(ev) => setLeavingDate(ev.target.value)} />
          </Field>
          <Field label="Reason" error={errors.reason}>
            <Input value={reason} onChange={(ev) => setReason(ev.target.value)} maxLength={300} />
          </Field>
          <div className="flex gap-2">
            <Button type="submit" variant="danger" disabled={change.isPending || !leavingDate}>
              {change.isPending ? 'Saving…' : 'Mark as left'}
            </Button>
            <Button variant="ghost" onClick={() => setOpen(false)}>
              Cancel
            </Button>
          </div>
        </form>
      )}
    </Card>
  )
}

function DocumentsCard({ employeeId }: { employeeId: number }) {
  const { data: documents, error, isPending } = useEmployeeDocuments(employeeId)
  return (
    <Card
      title="Photo and KYC"
      actions={
        <Link
          to={`/employees/${employeeId}/edit`}
          className="inline-flex items-center rounded-md border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
        >
          Upload / replace
        </Link>
      }
    >
      <ErrorBanner error={error} />
      {isPending && <Spinner />}
      {documents && (
        <ul className="divide-y divide-slate-100">
          {EMPLOYEE_KYC_SLOTS.map((slot) => {
            const doc = documents.find((d) => d.documentType === slot.type)
            const view = doc ? `${doc.downloadUrl}?inline=true` : null
            return (
              <li key={slot.type} className="flex flex-wrap items-center gap-3 py-3 first:pt-0 last:pb-0">
                <div className="flex h-12 w-20 shrink-0 items-center justify-center overflow-hidden rounded border border-slate-200 bg-slate-50">
                  {view ? (
                    <a href={view} target="_blank" rel="noreferrer" title={`Open ${slot.title}`}>
                      <img src={view} alt={slot.title} className="h-12 w-20 object-cover" />
                    </a>
                  ) : (
                    <span className="text-[10px] text-slate-400">No image</span>
                  )}
                </div>
                <div className="min-w-0 flex-1">
                  <p className="text-sm font-medium">{slot.title}</p>
                  {doc ? (
                    <p className="truncate text-xs text-slate-500" title={`${doc.fileName} (uploaded as ${doc.originalFileName})`}>
                      {doc.fileName} · {formatDateTime(doc.uploadedAt)}
                    </p>
                  ) : (
                    <p className="text-xs text-slate-400">Not uploaded</p>
                  )}
                </div>
                {doc && view && (
                  <div className="flex items-center gap-2">
                    <DownloadInvoiceLink pdfUrl={doc.downloadUrl} />
                    <a href={view} target="_blank" rel="noreferrer" className="text-xs text-slate-600 hover:underline">
                      View
                    </a>
                  </div>
                )}
              </li>
            )
          })}
        </ul>
      )}
    </Card>
  )
}

function WorkCard({ employeeId }: { employeeId: number }) {
  const { data, error, isPending } = useEmployeeWork(employeeId)
  return (
    <Card title="Work">
      <ErrorBanner error={error} />
      {isPending && <Spinner />}
      {data && (
        <div className="space-y-5">
          <dl className="grid grid-cols-2 gap-3">
            <div className="rounded-lg bg-slate-50 p-3">
              <dt className="text-xs text-slate-500">Scooters sold</dt>
              <dd className="text-xl font-semibold tabular-nums">{data.scootersSold}</dd>
            </div>
            <div className="rounded-lg bg-slate-50 p-3">
              <dt className="text-xs text-slate-500">Service jobs</dt>
              <dd className="text-xl font-semibold tabular-nums">{data.serviceJobs}</dd>
            </div>
          </dl>
          {data.recentSales.length > 0 && (
            <div>
              <h3 className="mb-2 text-xs font-medium uppercase tracking-wide text-slate-500">Recent sales</h3>
              <ul className="divide-y divide-slate-100 text-sm">
                {data.recentSales.map((s) => (
                  <li key={s.invoiceId} className="flex flex-wrap items-center justify-between gap-2 py-2">
                    <span>
                      <Link to={`/customers/${s.customerId}`} className="font-medium hover:text-brand-700">
                        {s.customerName}
                      </Link>{' '}
                      <span className="text-slate-500">· {s.modelName}</span>
                    </span>
                    <span className="text-xs tabular-nums text-slate-500">
                      {s.invoiceNumber} · {formatDate(s.invoiceDate)}
                      {s.status !== 'ISSUED' && ` · ${humanize(s.status)}`}
                    </span>
                  </li>
                ))}
              </ul>
            </div>
          )}
          {data.recentJobs.length > 0 && (
            <div>
              <h3 className="mb-2 text-xs font-medium uppercase tracking-wide text-slate-500">Recent service jobs</h3>
              <ul className="divide-y divide-slate-100 text-sm">
                {data.recentJobs.map((j) => (
                  <li key={j.jobId} className="flex flex-wrap items-center justify-between gap-2 py-2">
                    <span>
                      <Link to={`/service/${j.jobId}`} className="font-medium hover:text-brand-700">
                        {j.jobNumber}
                      </Link>{' '}
                      <span className="text-slate-500">
                        · {j.customerName} · {j.modelName}
                      </span>
                    </span>
                    <span className="text-xs text-slate-500">
                      {formatDate(j.dateIn)} · {humanize(j.status)}
                    </span>
                  </li>
                ))}
              </ul>
            </div>
          )}
          {data.recentSales.length === 0 && data.recentJobs.length === 0 && (
            <p className="text-sm text-slate-500">
              No sales or service jobs yet. Pick this employee as "Sold by" on an invoice or as the mechanic on a job card.
            </p>
          )}
        </div>
      )}
    </Card>
  )
}
