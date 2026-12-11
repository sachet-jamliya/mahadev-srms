import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { Badge, Button, ErrorBanner, Input, Select } from '../../components/ui'
import { formatDate } from '../../lib/format'
import { useCustomer } from '../customers/api'
import { formatRupees } from '../vehicles/labels'
import { useInvoices } from './api'
import { InvoiceCopyLinks } from './InvoiceCopyLinks'
import type { InvoiceStatus } from './types'

const PAGE_SIZE = 20

/** Every invoice issued, searchable, filterable by status, date range and customer. */
export function InvoiceListPage() {
  const [params, setParams] = useSearchParams()
  const q = params.get('q') ?? ''
  const status = (params.get('status') ?? '') as InvoiceStatus | ''
  const from = params.get('from') ?? ''
  const to = params.get('to') ?? ''
  const customerId = params.get('customerId') ? Number(params.get('customerId')) : undefined
  const page = Number(params.get('page') ?? 0)
  const customer = useCustomer(customerId ?? 0)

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

  const { data, isPending, isFetching, error } = useInvoices({ q, status, customerId, from, to, page, size: PAGE_SIZE })
  const filtered = q || status || from || to || customerId

  return (
    <div className="mx-auto max-w-6xl">
      <div>
        <h1 className="text-xl font-semibold">Invoices</h1>
        <p className="text-sm text-slate-500">
          {data ? `${data.totalElements} invoice${data.totalElements === 1 ? '' : 's'}` : 'All invoices issued'}. Issue new ones from a
          customer's scooter.
        </p>
      </div>

      {customerId !== undefined && (
        <div className="mt-4 inline-flex items-center gap-2 rounded-full bg-brand-50 py-1 pl-3 pr-1 text-sm text-brand-700">
          Customer: {customer.data ? `${customer.data.fullName} (${customer.data.customerCode})` : `#${customerId}`}
          <button type="button" onClick={() => update({ customerId: '', page: '' })} className="rounded-full px-1.5 hover:bg-brand-100" aria-label="Clear customer filter">
            ×
          </button>
        </div>
      )}

      <div className="mt-4 grid gap-3 sm:grid-cols-[1fr_auto_auto_auto]">
        <Input
          type="search"
          placeholder="Search by invoice no., customer, mobile, model, chassis or registration"
          value={searchText}
          onChange={(e) => setSearchText(e.target.value)}
          aria-label="Search invoices"
        />
        <Select value={status} onChange={(e) => update({ status: e.target.value, page: '' })} aria-label="Status">
          <option value="">All statuses</option>
          <option value="ISSUED">Issued</option>
          <option value="CANCELLED">Cancelled</option>
        </Select>
        <Input type="date" value={from} onChange={(e) => update({ from: e.target.value, page: '' })} aria-label="From date" title="From date" />
        <Input type="date" value={to} onChange={(e) => update({ to: e.target.value, page: '' })} aria-label="To date" title="To date" />
      </div>

      <div className="mt-4">
        <ErrorBanner error={error} />
      </div>

      <div className={`mt-4 overflow-hidden rounded-xl border border-slate-200 bg-white ${isFetching ? 'opacity-70' : ''}`}>
        <div className="overflow-x-auto">
          <table className="min-w-full divide-y divide-slate-200 text-sm">
            <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-4 py-3">Invoice</th>
                <th className="px-4 py-3">Customer</th>
                <th className="hidden px-4 py-3 md:table-cell">Scooter</th>
                <th className="px-4 py-3 text-right">On-road price</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3" />
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {isPending && (
                <tr>
                  <td colSpan={6} className="px-4 py-10 text-center text-slate-500">
                    Loading invoices…
                  </td>
                </tr>
              )}
              {data?.content.length === 0 && (
                <tr>
                  <td colSpan={6} className="px-4 py-12 text-center text-slate-500">
                    {filtered ? 'No invoices match these filters.' : 'No invoices issued yet.'}
                  </td>
                </tr>
              )}
              {data?.content.map((inv) => (
                <tr key={inv.id} className={inv.status === 'CANCELLED' ? 'text-slate-400' : ''}>
                  <td className="px-4 py-3">
                    <p className="font-medium tabular-nums">{inv.invoiceNumber}</p>
                    <p className="text-xs text-slate-500">{formatDate(inv.invoiceDate)}</p>
                  </td>
                  <td className="px-4 py-3">
                    <Link to={`/customers/${inv.customerId}`} className="hover:text-brand-700">
                      {inv.customerName}
                    </Link>
                    <p className="text-xs text-slate-500">
                      {inv.customerCode} · {inv.customerMobile}
                    </p>
                  </td>
                  <td className="hidden px-4 py-3 md:table-cell">
                    <Link to={`/customers/${inv.customerId}/vehicles/${inv.vehicleId}`} className="hover:text-brand-700">
                      {inv.modelName}
                    </Link>
                    <p className="text-xs text-slate-500">{inv.registrationNumber ?? inv.chassisNumber}</p>
                  </td>
                  <td className="px-4 py-3 text-right tabular-nums">{formatRupees(inv.onRoadPrice)}</td>
                  <td className="px-4 py-3">
                    <Badge tone={inv.status === 'ISSUED' ? 'green' : 'slate'}>{inv.status === 'ISSUED' ? 'Issued' : 'Cancelled'}</Badge>
                  </td>
                  <td className="whitespace-nowrap px-4 py-3 text-right">
                    <InvoiceCopyLinks rtoPdfUrl={inv.rtoPdfUrl} customerPdfUrl={inv.customerPdfUrl} className="items-end" />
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
