/** Downloads the invoice PDF straight from the backend (the browser saves it as MEV-2026-27-0001.pdf). */
export function DownloadInvoiceLink({ pdfUrl, label = 'Download', className = '' }: { pdfUrl: string; label?: string; className?: string }) {
  return (
    <a
      href={pdfUrl}
      download
      onClick={(e) => e.stopPropagation()}
      className={`inline-flex items-center gap-1 rounded-md border border-slate-300 bg-white px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50 ${className}`}
    >
      <svg aria-hidden="true" viewBox="0 0 16 16" className="h-3.5 w-3.5" fill="none" stroke="currentColor" strokeWidth="1.6">
        <path d="M8 2v8m0 0L5 7m3 3 3-3M3 13h10" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
      {label}
    </a>
  )
}
