import { Link } from 'react-router'
import { Card, ErrorBanner, Spinner } from '../../components/ui'
import { formatDateTime } from '../../lib/format'
import { DownloadInvoiceLink } from '../invoices/DownloadInvoiceLink'
import { useCustomerDocuments } from './api'
import { KYC_SLOTS } from './kyc'

/** Aadhaar (front/back) and PAN photos on the customer page, each with View and Download. */
export function KycDocumentsCard({ customerId }: { customerId: number }) {
  const { data: documents, error, isPending } = useCustomerDocuments(customerId)
  const missing = KYC_SLOTS.filter((slot) => !documents?.some((d) => d.documentType === slot.type)).length

  return (
    <Card
      title="KYC documents"
      actions={
        <Link
          to={`/customers/${customerId}/edit`}
          className="inline-flex items-center rounded-md border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
        >
          {missing > 0 ? 'Upload' : 'Replace'}
        </Link>
      }
    >
      <ErrorBanner error={error} />
      {isPending && <Spinner />}
      {documents && (
        <ul className="divide-y divide-slate-100">
          {KYC_SLOTS.map((slot) => {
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
