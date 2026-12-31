import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { Badge, Button, ErrorBanner, Input } from '../../components/ui'
import { formatDate } from '../../lib/format'
import { formatRupees } from '../vehicles/labels'
import { useCan } from '../auth/permissions'
import { useServiceJobCounts, useServiceJobs } from './api'
import { JOB_STATUS_LABELS, JOB_STATUS_TONES, jobTypeLabel } from './labels'
import type { JobStatus } from './types'

const PAGE_SIZE = 20
const ACTIVE: JobStatus[] = ['OPEN', 'IN_PROGRESS', 'READY']

/** Tabs: '' = in the workshop now, 'ALL' = every job, otherwise one status. */
const TABS: { key: JobStatus | '' | 'ALL'; label: string }[] = [
  { key: '', label: 'In workshop' },
  { key: 'OPEN', label: 'Open' },
  { key: 'IN_PROGRESS', label: 'In progress' },
  { key: 'READY', label: 'Ready' },
  { key: 'DELIVERED', label: 'Delivered' },
  { key: 'CANCELLED', label: 'Cancelled' },
  { key: 'ALL', label: 'All' },
]

/** Workshop board: every job card, by status, searchable. */
export function ServiceBoardPage() {
  const can = useCan()
  const [params, setParams] = useSearchParams()
  const q = params.get('q') ?? ''
  const tab = (params.get('tab') ?? '') as JobStatus | '' | 'ALL'
  const page = Number(params.get('page') ?? 0)

  const [searchText, setSearchText] = useState(q)
  useEffect(() => {
    const handle = setTimeout(() => {
      if (searchText !== q) update({ q: searchText, page: '' })
    }, 300)
    return () => clearTimeout(handle)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [searchText])

  function update(changes: Record<string, string>) {
    const next = new URLSearchParams(params)
    for (const [key, value] of Object.entries(changes)) {
      if (value) next.set(key, value)
      else next.delete(key)
    }
    setParams(next, { replace: true })
  }

  const counts = useServiceJobCounts()
  const { data, isPending, isFetching, error } = useServiceJobs({
    q,
    status: tab === '' || tab === 'ALL' ? '' : tab,
    active: tab === '',
    type: '',
    page,
    size: PAGE_SIZE,
  })

  function count(key: JobStatus | '' | 'ALL') {
    const c = counts.data
    if (!c) return null
    if (key === '') return ACTIVE.reduce((sum, s) => sum + c[s], 0)
    if (key === 'ALL') return Object.values(c).reduce((sum, n) => sum + n, 0)
    return c[key]
  }

  return (
    <div className="mx-auto max-w-6xl">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold">Service</h1>
          <p className="text-sm text-slate-500">Job cards for scooters in the workshop.</p>
        </div>
        <Link to="/service/new" className="inline-flex items-center rounded-md bg-brand-600 px-3 py-2 text-sm font-medium text-white hover:bg-brand-700">
          New service job
        </Link>
      </div>

      <div className="mt-4 flex flex-wrap gap-1 border-b border-slate-200">
        {TABS.map((t) => (
          <button
            key={t.key}
            type="button"
            onClick={() => update({ tab: t.key, page: '' })}
            className={`-mb-px border-b-2 px-3 py-2 text-sm font-medium ${
              tab === t.key ? 'border-brand-600 text-brand-700' : 'border-transparent text-slate-500 hover:text-slate-700'
            }`}
          >
            {t.label}
            {count(t.key) != null && <span className="ml-1.5 rounded-full bg-slate-100 px-1.5 text-xs text-slate-600">{count(t.key)}</span>}
          </button>
        ))}
      </div>

      <div className="mt-4">
        <Input
          type="search"
          placeholder="Search by job no., customer, mobile, model, chassis or registration"
          value={searchText}
          onChange={(e) => setSearchText(e.target.value)}
          aria-label="Search service jobs"
        />
      </div>

      <div className="mt-4">
        <ErrorBanner error={error} />
      </div>

      <div className={`mt-4 overflow-hidden rounded-xl border border-slate-200 bg-white ${isFetching ? 'opacity-70' : ''}`}>
        <div className="overflow-x-auto">
          <table className="min-w-full divide-y divide-slate-200 text-sm">
            <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-4 py-3">Job</th>
                <th className="px-4 py-3">Customer</th>
                <th className="hidden px-4 py-3 md:table-cell">Scooter</th>
                <th className="px-4 py-3">Type</th>
                <th className="hidden px-4 py-3 sm:table-cell">Promised</th>
                <th className="px-4 py-3 text-right">Total</th>
                <th className="px-4 py-3">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {isPending && (
                <tr>
                  <td colSpan={7} className="px-4 py-10 text-center text-slate-500">
                    Loading jobs…
                  </td>
                </tr>
              )}
              {data?.content.length === 0 && (
                <tr>
                  <td colSpan={7} className="px-4 py-12 text-center text-slate-500">
                    {q ? 'No jobs match this search.' : tab === '' ? 'No scooters in the workshop right now.' : 'No jobs here.'}
                  </td>
                </tr>
              )}
              {data?.content.map((j) => (
                <tr key={j.id} className={j.status === 'CANCELLED' ? 'text-slate-400' : ''}>
                  <td className="px-4 py-3">
                    <Link to={`/service/${j.id}`} className="font-medium tabular-nums hover:text-brand-700">
                      {j.jobNumber}
                    </Link>
                    <p className="text-xs text-slate-500">In {formatDate(j.dateIn)}</p>
                  </td>
                  <td className="px-4 py-3">
                    {can('customers') ? (
                      <Link to={`/customers/${j.customer.id}`} className="hover:text-brand-700">
                        {j.customer.fullName}
                      </Link>
                    ) : (
                      j.customer.fullName
                    )}
                    <p className="text-xs text-slate-500">{j.customer.primaryMobile}</p>
                  </td>
                  <td className="hidden px-4 py-3 md:table-cell">
                    <Link to={`/customers/${j.customer.id}/vehicles/${j.vehicle.id}`} className="hover:text-brand-700">
                      {j.vehicle.modelName}
                    </Link>
                    {j.vehicle.soldBy === 'OUTSIDE' && (
                      <span className="ml-2">
                        <Badge tone="blue">Outside</Badge>
                      </span>
                    )}
                    <p className="text-xs text-slate-500">{j.vehicle.registrationNumber ?? j.vehicle.chassisNumber}</p>
                  </td>
                  <td className="px-4 py-3">{jobTypeLabel(j)}</td>
                  <td className="hidden px-4 py-3 sm:table-cell">{j.promisedDate ? formatDate(j.promisedDate) : '—'}</td>
                  <td className="px-4 py-3 text-right tabular-nums">{formatRupees(j.totalAmount)}</td>
                  <td className="px-4 py-3">
                    <Badge tone={JOB_STATUS_TONES[j.status]}>{JOB_STATUS_LABELS[j.status]}</Badge>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {data && data.totalPages > 1 && (
          <div className="flex items-center justify-between border-t border-slate-200 px-4 py-3 text-sm">
            <span className="text-slate-500">
              Page {data.page + 1} of {data.totalPages}
            </span>
            <div className="flex gap-2">
              <Button variant="secondary" disabled={page === 0} onClick={() => update({ page: String(page - 1) })}>
                Previous
              </Button>
              <Button variant="secondary" disabled={page + 1 >= data.totalPages} onClick={() => update({ page: String(page + 1) })}>
                Next
              </Button>
            </div>
          </div>
        )}
      </div>
    </div>
  )
}
