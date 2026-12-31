import { useState, type FormEvent, type ReactNode } from 'react'
import { Link, useLocation, useParams } from 'react-router'
import { Badge, Button, Card, ErrorBanner, Spinner, Textarea } from '../../components/ui'
import { fieldErrorsOf } from '../../lib/errors'
import { blankToNull, formatDate, formatDateTime, humanize } from '../../lib/format'
import { useCan } from '../auth/permissions'
import { AddressFields } from './AddressFields'
import { KycDocumentsCard } from './KycDocumentsCard'
import { EMPTY_ADDRESS, type AddressForm } from './addressForm'
import {
  useAddNote,
  useAddresses,
  useChangeStatus,
  useCustomer,
  useDeleteAddress,
  useDeleteNote,
  useNotes,
  useSaveAddress,
  useTimeline,
} from './api'
import { RELATION_LABELS, type Address, type Customer } from './types'
import { CustomerVehiclesCard } from '../vehicles/CustomerVehiclesCard'

export function CustomerDetailPage() {
  const id = Number(useParams().customerId)
  const { data: customer, error, isPending } = useCustomer(id)
  // Set by the customer form when the customer saved but a KYC photo didn't.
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
      <Header customer={customer} />
      {notice && (
        <div role="alert" className="rounded-md border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">
          {notice}
        </div>
      )}
      <div className="grid gap-5 lg:grid-cols-3">
        <div className="space-y-5 lg:col-span-2">
          <ProfileCard customer={customer} />
          <CustomerVehiclesCard customerId={id} canAdd={customer.status === 'ACTIVE'} />
          <AddressesCard customerId={id} />
          <KycDocumentsCard customerId={id} />
          <NotesCard customerId={id} />
        </div>
        <TimelineCard customerId={id} />
      </div>
    </div>
  )
}

function BackLink() {
  return (
    <Link to="/customers" className="text-sm text-slate-500 hover:text-slate-700">
      ← Customers
    </Link>
  )
}

function Header({ customer }: { customer: Customer }) {
  const can = useCan()
  const changeStatus = useChangeStatus(customer.id)
  const active = customer.status === 'ACTIVE'

  function toggleStatus() {
    const next = active ? 'INACTIVE' : 'ACTIVE'
    const reason = window.prompt(`Reason for marking ${customer.fullName} as ${next.toLowerCase()} (optional)`)
    if (reason === null) return
    changeStatus.mutate({ status: next, reason: blankToNull(reason) ?? undefined })
  }

  return (
    <div>
      <BackLink />
      <div className="mt-1 flex flex-wrap items-start justify-between gap-3">
        <div>
          <div className="flex flex-wrap items-center gap-2">
            <h1 className="text-xl font-semibold">{customer.fullName}</h1>
            <Badge tone={active ? 'green' : 'slate'}>{humanize(customer.status)}</Badge>
            <Badge tone={customer.customerType === 'BUSINESS' ? 'blue' : 'slate'}>{humanize(customer.customerType)}</Badge>
          </div>
          <p className="text-sm text-slate-500">
            {customer.customerCode} · Customer since {formatDate(customer.customerSince)}
          </p>
        </div>
        <div className="flex gap-2">
          {can('remove') && (
            <Button variant={active ? 'danger' : 'secondary'} onClick={toggleStatus} disabled={changeStatus.isPending}>
              {active ? 'Deactivate' : 'Activate'}
            </Button>
          )}
          <Link
            to={`/customers/${customer.id}/edit`}
            className="inline-flex items-center rounded-md bg-brand-600 px-3 py-2 text-sm font-medium text-white hover:bg-brand-700"
          >
            Edit profile
          </Link>
        </div>
      </div>
      {changeStatus.error && (
        <div className="mt-3">
          <ErrorBanner error={changeStatus.error} />
        </div>
      )}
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

function ProfileCard({ customer: c }: { customer: Customer }) {
  return (
    <Card title="Profile">
      <dl className="grid gap-4 sm:grid-cols-3">
        {c.relationType && <Detail label={RELATION_LABELS[c.relationType].name}>{c.relativeName}</Detail>}
        <Detail label="Primary mobile">{c.primaryMobile}</Detail>
        <Detail label="Alternate mobile">{c.alternateMobile}</Detail>
        <Detail label="Email">{c.email}</Detail>
        <Detail label="Date of birth">{c.dateOfBirth && formatDate(c.dateOfBirth)}</Detail>
        {c.customerType === 'BUSINESS' && (
          <>
            <Detail label="Business name">{c.businessName}</Detail>
            <Detail label="GSTIN">{c.gstin}</Detail>
          </>
        )}
        <Detail label="Last updated">{formatDateTime(c.updatedAt)}</Detail>
      </dl>
    </Card>
  )
}

function formatAddress(a: Address) {
  return [a.line1, a.line2, a.landmark, `${a.city}, ${a.state} ${a.pinCode}`].filter(Boolean).join(', ')
}

function toAddressForm(a: Address): AddressForm {
  return {
    addressType: a.addressType,
    line1: a.line1,
    line2: a.line2 ?? '',
    landmark: a.landmark ?? '',
    city: a.city,
    state: a.state,
    pinCode: a.pinCode,
  }
}

function AddressesCard({ customerId }: { customerId: number }) {
  const can = useCan()
  const { data: addresses, error, isPending } = useAddresses(customerId)
  const save = useSaveAddress(customerId)
  const remove = useDeleteAddress(customerId)
  /** null = closed, 'new' = adding, number = editing that address. */
  const [editing, setEditing] = useState<null | 'new' | number>(null)
  const [form, setForm] = useState<AddressForm>(EMPTY_ADDRESS)

  function open(target: 'new' | Address) {
    save.reset()
    setEditing(target === 'new' ? 'new' : target.id)
    setForm(target === 'new' ? EMPTY_ADDRESS : toAddressForm(target))
  }

  function submit(e: FormEvent) {
    e.preventDefault()
    const existing = addresses?.find((a) => a.id === editing)
    save.mutate(
      {
        addressId: typeof editing === 'number' ? editing : undefined,
        input: {
          ...form,
          line2: blankToNull(form.line2),
          landmark: blankToNull(form.landmark),
          primary: existing?.primary,
        },
      },
      { onSuccess: () => setEditing(null) },
    )
  }

  function makePrimary(a: Address) {
    save.mutate({ addressId: a.id, input: { ...a, primary: true } })
  }

  function onDelete(a: Address) {
    if (window.confirm(`Remove this ${a.addressType.toLowerCase()} address?`)) remove.mutate(a.id)
  }

  return (
    <Card
      title="Addresses"
      actions={
        editing === null && (
          <Button variant="secondary" onClick={() => open('new')}>
            + Add address
          </Button>
        )
      }
    >
      <div className="space-y-3">
        <ErrorBanner error={error ?? remove.error ?? (editing === null ? save.error : null)} />
        {isPending && <Spinner />}
        {addresses?.length === 0 && editing === null && <p className="text-sm text-slate-500">No addresses yet.</p>}

        {addresses?.map((a) =>
          editing === a.id ? null : (
            <div key={a.id} className="flex flex-wrap items-start justify-between gap-3 rounded-lg border border-slate-200 p-3">
              <div className="min-w-0">
                <div className="flex items-center gap-2">
                  <span className="text-sm font-medium">{humanize(a.addressType)}</span>
                  {a.primary && <Badge tone="green">Primary</Badge>}
                </div>
                <p className="mt-0.5 text-sm text-slate-600">{formatAddress(a)}</p>
              </div>
              <div className="flex gap-1">
                {!a.primary && (
                  <Button variant="ghost" onClick={() => makePrimary(a)} disabled={save.isPending}>
                    Make primary
                  </Button>
                )}
                <Button variant="ghost" onClick={() => open(a)}>
                  Edit
                </Button>
                {can('remove') && (
                  <Button variant="ghost" className="text-red-600" onClick={() => onDelete(a)} disabled={remove.isPending}>
                    Remove
                  </Button>
                )}
              </div>
            </div>
          ),
        )}

        {editing !== null && (
          <form onSubmit={submit} className="space-y-4 rounded-lg border border-brand-100 bg-brand-50/40 p-4" noValidate>
            <ErrorBanner error={save.error} />
            <AddressFields value={form} onChange={setForm} errors={fieldErrorsOf(save.error)} />
            <div className="flex justify-end gap-2">
              <Button variant="secondary" onClick={() => setEditing(null)}>
                Cancel
              </Button>
              <Button type="submit" disabled={save.isPending}>
                {save.isPending ? 'Saving…' : 'Save address'}
              </Button>
            </div>
          </form>
        )}
      </div>
    </Card>
  )
}

function NotesCard({ customerId }: { customerId: number }) {
  const can = useCan()
  const { data: notes, error, isPending } = useNotes(customerId)
  const add = useAddNote(customerId)
  const remove = useDeleteNote(customerId)
  const [content, setContent] = useState('')

  function submit(e: FormEvent) {
    e.preventDefault()
    if (!content.trim()) return
    add.mutate(content.trim(), { onSuccess: () => setContent('') })
  }

  return (
    <Card title="Notes">
      <form onSubmit={submit} className="space-y-2">
        <Textarea rows={2} placeholder="Add a note about this customer…" value={content} onChange={(e) => setContent(e.target.value)} maxLength={2000} />
        <div className="flex justify-end">
          <Button type="submit" disabled={add.isPending || !content.trim()}>
            {add.isPending ? 'Adding…' : 'Add note'}
          </Button>
        </div>
      </form>
      <div className="mt-3 space-y-3">
        <ErrorBanner error={error ?? add.error ?? remove.error} />
        {isPending && <Spinner />}
        {notes?.length === 0 && <p className="text-sm text-slate-500">No notes yet.</p>}
        {notes?.map((n) => (
          <div key={n.id} className="group rounded-lg bg-slate-50 p-3">
            <p className="whitespace-pre-wrap text-sm">{n.content}</p>
            <div className="mt-1 flex items-center justify-between text-xs text-slate-500">
              <span>
                {n.createdBy ? `${n.createdBy} · ` : ''}
                {formatDateTime(n.createdAt)}
              </span>
              {can('remove') && (
                <button
                  type="button"
                  className="text-red-600 hover:underline"
                  onClick={() => window.confirm('Delete this note?') && remove.mutate(n.id)}
                >
                  Delete
                </button>
              )}
            </div>
          </div>
        ))}
      </div>
    </Card>
  )
}

function TimelineCard({ customerId }: { customerId: number }) {
  const { data, error, isPending } = useTimeline(customerId)
  return (
    <Card title="Activity timeline">
      <ErrorBanner error={error} />
      {isPending && <Spinner />}
      {data?.content.length === 0 && <p className="text-sm text-slate-500">No activity yet.</p>}
      <ol className="relative space-y-4 border-l border-slate-200 pl-4">
        {data?.content.map((a) => (
          <li key={a.id} className="relative">
            <span className="absolute -left-[21px] top-1.5 h-2.5 w-2.5 rounded-full border-2 border-white bg-brand-600" />
            <p className="text-sm font-medium">{humanize(a.activityType)}</p>
            <p className="text-sm text-slate-600">{a.description}</p>
            <p className="text-xs text-slate-400">{formatDateTime(a.occurredAt)}</p>
          </li>
        ))}
      </ol>
    </Card>
  )
}
