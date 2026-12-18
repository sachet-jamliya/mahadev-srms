import { useEffect, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { Badge, Button, ErrorBanner, Input, Select } from '../../components/ui'
import { formatDate } from '../../lib/format'
import { DownloadInvoiceLink } from '../invoices/DownloadInvoiceLink'
import { useEmployees } from './api'
import { initials } from './employeeHelpers'
import { DESIGNATIONS, designationLabel, type Designation, type EmployeeStatus } from './types'

const PAGE_SIZE = 20

export function EmployeeListPage() {
  const navigate = useNavigate()
  const [params, setParams] = useSearchParams()
  const q = params.get('q') ?? ''
  // Active employees by default; "all" shows those who left too.
  const status = (params.get('status') ?? 'ACTIVE') as EmployeeStatus | 'all'
  const designation = (params.get('designation') ?? '') as Designation | ''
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

  const { data, isPending, isFetching, error } = useEmployees({
    q,
    status: status === 'all' ? '' : status,
    designation,
    page,
    size: PAGE_SIZE,
  })

  return (
    <div className="mx-auto max-w-6xl">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold">Employees</h1>
          <p className="text-sm text-slate-500">
            {data ? `${data.totalElements} employee${data.totalElements === 1 ? '' : 's'}` : 'Showroom staff'}
          </p>
        </div>
        <Button onClick={() => navigate('/employees/new')}>+ New employee</Button>
      </div>

      <div className="mt-5 flex flex-col gap-3 sm:flex-row">
        <div className="flex-1">
          <Input
            type="search"
            placeholder="Search by name, mobile or employee code"
            value={searchText}
            onChange={(e) => setSearchText(e.target.value)}
            aria-label="Search employees"
          />
        </div>
        <div className="grid grid-cols-2 gap-3 sm:w-96">
          <Select value={status} onChange={(e) => update({ status: e.target.value === 'ACTIVE' ? '' : e.target.value, page: '' })} aria-label="Status">
            <option value="ACTIVE">Working</option>
            <option value="LEFT">Left</option>
            <option value="all">All</option>
          </Select>
          <Select value={designation} onChange={(e) => update({ designation: e.target.value, page: '' })} aria-label="Designation">
            <option value="">All designations</option>
            {DESIGNATIONS.map((d) => (
              <option key={d.value} value={d.value}>
                {d.label}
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
                <th className="px-4 py-3">Employee</th>
                <th className="px-4 py-3">Designation</th>
                <th className="px-4 py-3">Mobile</th>
                <th className="hidden px-4 py-3 md:table-cell">Joined</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Letters</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {isPending && (
                <tr>
                  <td colSpan={6} className="px-4 py-10 text-center text-slate-500">
                    Loading employees…
                  </td>
                </tr>
              )}
              {data?.content.length === 0 && (
                <tr>
                  <td colSpan={6} className="px-4 py-12 text-center text-slate-500">
                    {q || designation || status !== 'ACTIVE' ? 'No employees match these filters.' : 'No employees yet. Add the first one.'}
                  </td>
                </tr>
              )}
              {data?.content.map((e) => (
                <tr key={e.id} className="cursor-pointer hover:bg-slate-50" onClick={() => navigate(`/employees/${e.id}`)}>
                  <td className="px-4 py-3">
                    <div className="flex items-center gap-3">
                      <div className="flex h-9 w-9 shrink-0 items-center justify-center overflow-hidden rounded-full bg-slate-100 text-xs font-semibold text-slate-500">
                        {e.photoUrl ? <img src={e.photoUrl} alt="" className="h-9 w-9 object-cover" /> : initials(e.fullName)}
                      </div>
                      <div>
                        <Link to={`/employees/${e.id}`} className="whitespace-nowrap font-medium text-slate-900 hover:text-brand-700" onClick={(ev) => ev.stopPropagation()}>
                          {e.fullName}
                        </Link>
                        <p className="text-xs text-slate-500">{e.employeeCode}</p>
                      </div>
                    </div>
                  </td>
                  <td className="whitespace-nowrap px-4 py-3 text-slate-700">{designationLabel(e.designation)}</td>
                  <td className="px-4 py-3 tabular-nums">{e.primaryMobile}</td>
                  <td className="hidden whitespace-nowrap px-4 py-3 text-slate-600 md:table-cell">{formatDate(e.joiningDate)}</td>
                  <td className="whitespace-nowrap px-4 py-3">
                    {e.status === 'ACTIVE' ? <Badge tone="green">Working</Badge> : <Badge tone="slate">Left {formatDate(e.leavingDate)}</Badge>}
                  </td>
                  <td className="whitespace-nowrap px-4 py-3" onClick={(ev) => ev.stopPropagation()}>
                    <div className="flex flex-wrap items-center gap-2">
                      <DownloadInvoiceLink pdfUrl={e.joiningLetterUrl} label="Joining" />
                      {e.relievingLetterUrl && <DownloadInvoiceLink pdfUrl={e.relievingLetterUrl} label="Relieving" />}
                    </div>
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

