import { Link } from 'react-router'
import { Badge, Button, Card, ErrorBanner, Spinner } from '../../components/ui'
import { formatDate } from '../../lib/format'
import { formatRupees } from '../vehicles/labels'
import { useCancelInvoice, useVehicleInvoices } from './api'
import { InvoiceCopyLinks } from './InvoiceCopyLinks'
import { InvoiceMailStatus } from './InvoiceMailStatus'

/** Invoice section on a scooter's page: issue, download, view or cancel. */
export function VehicleInvoiceCard({ customerId, vehicleId }: { customerId: number; vehicleId: number }) {
  const { data: invoices, error, isPending } = useVehicleInvoices(customerId, vehicleId)
  const cancel = useCancelInvoice()
  const issued = invoices?.find((i) => i.status === 'ISSUED')

  function onCancel(id: number, number: string) {
    const reason = window.prompt(`Why is invoice ${number} being cancelled? (required)`)
    if (reason && reason.trim()) cancel.mutate({ id, reason: reason.trim() })
  }

  return (
    <Card
      title="Invoice"
      actions={
        !isPending &&
        !issued && (
          <Link
            to={`/customers/${customerId}/vehicles/${vehicleId}/invoice/new`}
            className="inline-flex items-center rounded-md bg-brand-600 px-3 py-2 text-sm font-medium text-white hover:bg-brand-700"
          >
            Generate invoice
          </Link>
        )
      }
    >
      <div className="space-y-3">
        <ErrorBanner error={error ?? cancel.error} />
        {isPending && <Spinner />}
        {invoices?.length === 0 && <p className="text-sm text-slate-500">No invoice issued for this scooter yet.</p>}
        {invoices?.map((inv) => (
          <div
            key={inv.id}
            className={`flex flex-wrap items-center justify-between gap-3 rounded-lg border p-3 ${
              inv.status === 'ISSUED' ? 'border-slate-200' : 'border-dashed border-slate-200 bg-slate-50 text-slate-500'
            }`}
          >
            <div>
              <div className="flex items-center gap-2">
                <span className="font-medium tabular-nums">{inv.invoiceNumber}</span>
                <Badge tone={inv.status === 'ISSUED' ? 'green' : 'slate'}>{inv.status === 'ISSUED' ? 'Issued' : 'Cancelled'}</Badge>
              </div>
              <p className="text-xs text-slate-500">
                {formatDate(inv.invoiceDate)} · Ex-showroom {formatRupees(inv.exShowroomPrice)} · On-road {formatRupees(inv.onRoadPrice)}
                {inv.paymentMode ? ` · ${inv.paymentMode}` : ''}
                {inv.cancelReason ? ` · Cancelled: ${inv.cancelReason}` : ''}
              </p>
              {inv.status === 'ISSUED' && <InvoiceMailStatus invoiceId={inv.id} issuedAt={inv.createdAt} />}
            </div>
            <div className="flex items-center gap-2">
              <InvoiceCopyLinks rtoPdfUrl={inv.rtoPdfUrl} customerPdfUrl={inv.customerPdfUrl} />
              {inv.status === 'ISSUED' && (
                <Button variant="ghost" className="text-xs text-red-600" onClick={() => onCancel(inv.id, inv.invoiceNumber)} disabled={cancel.isPending}>
                  Cancel invoice
                </Button>
              )}
            </div>
          </div>
        ))}
      </div>
    </Card>
  )
}
