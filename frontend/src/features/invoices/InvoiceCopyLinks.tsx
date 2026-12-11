import { DownloadInvoiceLink } from './DownloadInvoiceLink'

/** Download and view links for both printed copies of one invoice: RTO (ex-showroom) and customer (on-road). */
export function InvoiceCopyLinks({ rtoPdfUrl, customerPdfUrl, className = '' }: { rtoPdfUrl: string; customerPdfUrl: string; className?: string }) {
  return (
    <div className={`flex flex-col items-start gap-1 ${className}`}>
      <CopyRow label="RTO copy" url={rtoPdfUrl} title="Ex-showroom price, for vehicle registration" />
      <CopyRow label="Customer copy" url={customerPdfUrl} title="On-road price, for the customer" />
    </div>
  )
}

function CopyRow({ label, url, title }: { label: string; url: string; title: string }) {
  return (
    <div className="flex items-center gap-2" title={title}>
      <DownloadInvoiceLink pdfUrl={url} label={label} className="min-w-[8.5rem]" />
      <a href={`${url}&inline=true`} target="_blank" rel="noreferrer" className="text-xs text-slate-600 hover:underline" onClick={(e) => e.stopPropagation()}>
        View
      </a>
    </div>
  )
}
