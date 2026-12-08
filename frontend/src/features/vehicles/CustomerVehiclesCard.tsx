import { Link } from 'react-router'
import { Badge, Card, ErrorBanner, Spinner } from '../../components/ui'
import { formatDate } from '../../lib/format'
import { DownloadInvoiceLink } from '../invoices/DownloadInvoiceLink'
import { useCustomerVehicles } from './api'
import { CATEGORY_LABELS, STATUS_LABELS, validity, vehicleTitle } from './labels'

/** "Vehicles purchased" section on the customer page. */
export function CustomerVehiclesCard({ customerId, canAdd }: { customerId: number; canAdd: boolean }) {
  const { data: vehicles, error, isPending } = useCustomerVehicles(customerId)

  return (
    <Card
      title={`Vehicles purchased${vehicles?.length ? ` (${vehicles.length})` : ''}`}
      actions={
        canAdd && (
          <Link
            to={`/customers/${customerId}/vehicles/new`}
            className="inline-flex items-center rounded-md border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            + Add vehicle
          </Link>
        )
      }
    >
      <div className="space-y-3">
        <ErrorBanner error={error} />
        {isPending && <Spinner />}
        {vehicles?.length === 0 && (
          <p className="text-sm text-slate-500">{canAdd ? 'No scooters recorded yet.' : 'No scooters recorded. Activate the customer to add one.'}</p>
        )}
        {vehicles?.map((v) => {
          const battery = validity(v.batteryWarrantyUntil)
          return (
            // The whole box opens the scooter (stretched title link); the download links sit above it.
            <div
              key={v.id}
              className="relative rounded-lg border border-slate-200 p-3 transition-colors hover:border-brand-600/40 hover:bg-slate-50"
            >
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <Link to={`/customers/${customerId}/vehicles/${v.id}`} className="text-sm font-medium after:absolute after:inset-0">
                    {vehicleTitle(v)}
                  </Link>
                  {v.color && <span className="text-xs text-slate-500">· {v.color}</span>}
                </div>
                <div className="flex gap-1.5">
                  <Badge tone="blue">{CATEGORY_LABELS[v.category]}</Badge>
                  <Badge tone={v.status === 'ACTIVE' ? 'green' : 'slate'}>{STATUS_LABELS[v.status]}</Badge>
                </div>
              </div>
              <div className="mt-1 grid gap-x-4 gap-y-0.5 text-xs text-slate-600 sm:grid-cols-3">
                <span>Reg: {v.category === 'NON_RTO' ? 'not required' : (v.registrationNumber ?? 'pending')}</span>
                <span>Chassis: {v.chassisNumber}</span>
                <span>Bought: {formatDate(v.purchaseDate)}</span>
                {battery && <span className={battery.expired ? 'text-red-600' : ''}>Battery warranty: {battery.text.toLowerCase()}</span>}
              </div>
              <div className="mt-2 flex flex-wrap items-center gap-2 border-t border-slate-100 pt-2 text-xs">
                <span className="text-slate-500">Insurance copy:</span>
                {v.insuranceCopy ? (
                  <>
                    <DownloadInvoiceLink pdfUrl={v.insuranceCopy.url} label="Download" className="relative z-10" />
                    <a
                      href={`${v.insuranceCopy.url}?inline=true`}
                      target="_blank"
                      rel="noreferrer"
                      className="relative z-10 text-slate-600 hover:underline"
                      title={v.insuranceCopy.fileName}
                    >
                      View
                    </a>
                  </>
                ) : (
                  <span className="text-slate-400">not uploaded</span>
                )}
              </div>
            </div>
          )
        })}
      </div>
    </Card>
  )
}
