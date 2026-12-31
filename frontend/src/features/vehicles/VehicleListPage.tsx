import { useEffect, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { Badge, Button, ErrorBanner, Input, Select } from '../../components/ui'
import { formatDate } from '../../lib/format'
import { useCan } from '../auth/permissions'
import { useVehicleSearch } from './api'
import { STATUS_LABELS, vehicleTitle } from './labels'
import type { VehicleStatus } from './types'
import { VehiclesTabs } from './VehiclesTabs'

const PAGE_SIZE = 20

/** All sold scooters, searchable by chassis/registration number, model or owner. */
export function VehicleListPage() {
  const can = useCan()
  const navigate = useNavigate()
  const [params, setParams] = useSearchParams()
  const q = params.get('q') ?? ''
  const status = (params.get('status') ?? '') as VehicleStatus | ''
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

  const { data, isPending, isFetching, error } = useVehicleSearch({ q, status, page, size: PAGE_SIZE })

  return (
    <div className="mx-auto max-w-6xl">
      <VehiclesTabs />
      <div>
        <h1 className="text-xl font-semibold">Sold scooters</h1>
        <p className="text-sm text-slate-500">
          {data ? `${data.totalElements} scooter${data.totalElements === 1 ? '' : 's'} sold` : 'Scooters sold to customers'}
          . Add new ones from the customer's page.
        </p>
      </div>

      <div className="mt-5 flex flex-col gap-3 sm:flex-row">
        <div className="flex-1">
          <Input
            type="search"
            placeholder="Search by registration, chassis, motor or battery number, model, or owner"
            value={searchText}
            onChange={(e) => setSearchText(e.target.value)}
            aria-label="Search vehicles"
          />
        </div>
        <div className="sm:w-48">
          <Select value={status} onChange={(e) => update({ status: e.target.value, page: '' })} aria-label="Status">
            <option value="">All statuses</option>
            {Object.entries(STATUS_LABELS).map(([k, label]) => (
              <option key={k} value={k}>
                {label}
              </option>
            ))}
          </Select>
        </div>
      </div>

      <div className="mt-4">
        <ErrorBanner error={error} />
      </div>

      <div className={`mt-4 overflow-hidden rounded-xl border border-slate-200 bg-white ${isFetching ? 'opacity-70' : ''}`}>
        <div className="overflow-x-auto">
          <table className="min-w-full divide-y divide-slate-200 text-sm">
            <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-4 py-3">Scooter</th>
                <th className="px-4 py-3">Registration</th>
                <th className="hidden px-4 py-3 md:table-cell">Chassis</th>
                <th className="px-4 py-3">Owner</th>
                <th className="hidden px-4 py-3 lg:table-cell">Purchased</th>
                <th className="px-4 py-3">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {isPending && (
                <tr>
                  <td colSpan={6} className="px-4 py-10 text-center text-slate-500">
                    Loading vehicles…
                  </td>
                </tr>
              )}
              {data?.content.length === 0 && (
                <tr>
                  <td colSpan={6} className="px-4 py-12 text-center text-slate-500">
                    {q || status ? 'No scooters match these filters.' : 'No scooters recorded yet.'}
                  </td>
                </tr>
              )}
              {data?.content.map((v) => (
                <tr
                  key={v.id}
                  className="cursor-pointer hover:bg-slate-50"
                  onClick={() => navigate(`/customers/${v.owner.id}/vehicles/${v.id}`)}
                >
                  <td className="px-4 py-3">
                    <p className="font-medium">{vehicleTitle(v)}</p>
                    {v.color && <p className="text-xs text-slate-500">{v.color}</p>}
                  </td>
                  <td className="px-4 py-3 tabular-nums">{v.category === 'NON_RTO' ? <span className="text-slate-500">Non-RTO</span> : (v.registrationNumber ?? '—')}</td>
                  <td className="hidden px-4 py-3 tabular-nums text-slate-600 md:table-cell">{v.chassisNumber}</td>
                  <td className="px-4 py-3">
                    {can('customers') ? (
                      <Link to={`/customers/${v.owner.id}`} className="hover:text-brand-700" onClick={(e) => e.stopPropagation()}>
                        {v.owner.fullName}
                      </Link>
                    ) : (
                      v.owner.fullName
                    )}
                    <p className="text-xs text-slate-500">{v.owner.primaryMobile}</p>
                  </td>
                  <td className="hidden px-4 py-3 text-slate-600 lg:table-cell">{formatDate(v.purchaseDate)}</td>
                  <td className="px-4 py-3">
                    <Badge tone={v.status === 'ACTIVE' ? 'green' : 'slate'}>{STATUS_LABELS[v.status]}</Badge>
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
