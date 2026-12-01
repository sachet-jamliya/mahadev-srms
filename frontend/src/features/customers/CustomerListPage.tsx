import { useEffect, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { Badge, Button, ErrorBanner, Input, Select } from '../../components/ui'
import { formatDate, humanize } from '../../lib/format'
import type { InvoiceLink } from '../invoices/types'
import { useInvoicesByCustomers } from '../invoices/api'
import { DownloadInvoiceLink } from '../invoices/DownloadInvoiceLink'
import { useInsuranceCopiesByCustomers } from '../vehicles/api'
import type { InsuranceCopyLink } from '../vehicles/types'
import { useCustomers } from './api'
import type { CustomerStatus, CustomerType } from './types'

const PAGE_SIZE = 20

export function CustomerListPage() {
  const navigate = useNavigate()
  const [params, setParams] = useSearchParams()
  const q = params.get('q') ?? ''
  const status = (params.get('status') ?? '') as CustomerStatus | ''
  const type = (params.get('type') ?? '') as CustomerType | ''
  const page = Number(params.get('page') ?? 0)

  // Debounce typing so we don't call the API on every keystroke.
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

  const { data, isPending, isFetching, error } = useCustomers({ q, status, type, page, size: PAGE_SIZE })
  // One request for the invoices of every customer on this page.
  const pageIds = data?.content.map((c) => c.id) ?? []
  const invoices = useInvoicesByCustomers(pageIds)
  const insuranceCopies = useInsuranceCopiesByCustomers(pageIds)

  return (
    <div className="mx-auto max-w-6xl">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold">Customers</h1>
          <p className="text-sm text-slate-500">
            {data ? `${data.totalElements} customer${data.totalElements === 1 ? '' : 's'}` : 'Search and manage customers'}
          </p>
        </div>
        <Button onClick={() => navigate('/customers/new')}>+ New customer</Button>
      </div>

      <div className="mt-5 flex flex-col gap-3 sm:flex-row">
        <div className="flex-1">
          <Input
            type="search"
            placeholder="Search by name, mobile, email or customer code"
            value={searchText}
            onChange={(e) => setSearchText(e.target.value)}
            aria-label="Search customers"
          />
        </div>
        <div className="grid grid-cols-2 gap-3 sm:w-80">
          <Select value={status} onChange={(e) => update({ status: e.target.value, page: '' })} aria-label="Status">
            <option value="">All statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="INACTIVE">Inactive</option>
          </Select>
          <Select value={type} onChange={(e) => update({ type: e.target.value, page: '' })} aria-label="Type">
            <option value="">All types</option>
            <option value="INDIVIDUAL">Individual</option>
            <option value="BUSINESS">Business</option>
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
                <th className="px-4 py-3">Customer</th>
                <th className="px-4 py-3">Mobile</th>
                <th className="hidden px-4 py-3 lg:table-cell">City</th>
                <th className="px-4 py-3">Type</th>
                <th className="px-4 py-3">Status</th>
                <th className="hidden px-4 py-3 md:table-cell">Since</th>
                <th className="px-4 py-3">Invoice</th>
                <th className="px-4 py-3">Insurance copy</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {isPending && (
                <tr>
                  <td colSpan={8} className="px-4 py-10 text-center text-slate-500">
                    Loading customers…
                  </td>
                </tr>
              )}
              {data?.content.length === 0 && (
                <tr>
                  <td colSpan={8} className="px-4 py-12 text-center text-slate-500">
                    {q || status || type ? 'No customers match these filters.' : 'No customers yet. Add the first one.'}
                  </td>
                </tr>
              )}
              {data?.content.map((c) => (
                <tr key={c.id} className="cursor-pointer hover:bg-slate-50" onClick={() => navigate(`/customers/${c.id}`)}>
                  <td className="px-4 py-3">
                    <Link to={`/customers/${c.id}`} className="font-medium text-slate-900 hover:text-brand-700" onClick={(e) => e.stopPropagation()}>
                      {c.fullName}
                    </Link>
                    <p className="text-xs text-slate-500">
                      {c.customerCode}
                      {c.businessName ? ` · ${c.businessName}` : ''}
                    </p>
                  </td>
                  <td className="px-4 py-3 tabular-nums">{c.primaryMobile}</td>
                  <td className="hidden px-4 py-3 text-slate-600 lg:table-cell">{c.primaryAddress?.city ?? '—'}</td>
                  <td className="px-4 py-3">
                    <Badge tone={c.customerType === 'BUSINESS' ? 'blue' : 'slate'}>{humanize(c.customerType)}</Badge>
                  </td>
                  <td className="px-4 py-3">
                    <Badge tone={c.status === 'ACTIVE' ? 'green' : 'slate'}>{humanize(c.status)}</Badge>
                  </td>
                  <td className="hidden px-4 py-3 text-slate-600 md:table-cell">{formatDate(c.customerSince)}</td>
                  <td className="whitespace-nowrap px-4 py-3" onClick={(e) => e.stopPropagation()}>
                    <InvoiceCell customerId={c.id} links={invoices.data?.[String(c.id)]} loading={invoices.isPending} />
                  </td>
                  <td className="whitespace-nowrap px-4 py-3" onClick={(e) => e.stopPropagation()}>
                    <InsuranceCopyCell customerId={c.id} copies={insuranceCopies.data?.[String(c.id)]} loading={insuranceCopies.isPending} />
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

/** Latest issued invoice to download; with several, a link to see them all. */
function InvoiceCell({ customerId, links, loading }: { customerId: number; links?: InvoiceLink[]; loading: boolean }) {
  if (loading) return <span className="text-xs text-slate-400">…</span>
  if (!links?.length) return <span className="text-slate-400">—</span>
  const [latest] = links
  return (
    <div className="flex flex-col items-start gap-1">
      <div className="flex items-center gap-2">
        <DownloadInvoiceLink pdfUrl={latest.pdfUrl} label={links.length > 1 ? 'Latest' : 'Download'} />
        <a href={`${latest.pdfUrl}?inline=true`} target="_blank" rel="noreferrer" className="text-xs text-slate-600 hover:underline">
          View
        </a>
        {links.length > 1 && (
          <Link to={`/invoices?customerId=${customerId}`} className="text-xs text-brand-700 hover:underline">
            All {links.length}
          </Link>
        )}
      </div>
      <span className="text-xs tabular-nums text-slate-500" title={latest.modelName}>
        {latest.invoiceNumber}
      </span>
    </div>
  )
}

/** Latest scooter's insurance copy to download or view; with several scooters, a link to the customer's page. */
function InsuranceCopyCell({ customerId, copies, loading }: { customerId: number; copies?: InsuranceCopyLink[]; loading: boolean }) {
  if (loading) return <span className="text-xs text-slate-400">…</span>
  if (!copies?.length) return <span className="text-slate-400">—</span>
  const [latest] = copies
  return (
    <div className="flex items-center gap-2" title={`${latest.modelName} · ${latest.chassisNumber} · ${latest.fileName}`}>
      <DownloadInvoiceLink pdfUrl={latest.url} label={copies.length > 1 ? 'Latest' : 'Download'} />
      <a href={`${latest.url}?inline=true`} target="_blank" rel="noreferrer" className="text-xs text-slate-600 hover:underline">
        View
      </a>
      {copies.length > 1 && (
        <Link to={`/customers/${customerId}`} className="text-xs text-brand-700 hover:underline">
          All {copies.length}
        </Link>
      )}
    </div>
  )
}
