import { Badge, Button } from '../../components/ui'
import { formatDateTime } from '../../lib/format'
import { useInvoiceMails, useSendInvoiceMail } from './api'
import type { MailLog } from './types'

const LABELS: Record<MailLog['status'], { text: string; tone: 'green' | 'slate' | 'blue' | 'red' }> = {
  PENDING: { text: 'Sending email…', tone: 'blue' },
  SENT: { text: 'Emailed', tone: 'green' },
  FAILED: { text: 'Email failed', tone: 'red' },
  SKIPPED: { text: 'Not emailed', tone: 'slate' },
}

/** Whether the customer copy reached the customer by email, with a button to send it (again). */
export function InvoiceMailStatus({ invoiceId, issuedAt }: { invoiceId: number; issuedAt: string }) {
  const { data: mails } = useInvoiceMails(invoiceId, issuedAt)
  const send = useSendInvoiceMail(invoiceId)
  const latest = mails?.[0]
  const label = latest ? LABELS[latest.status] : null

  return (
    <div className="mt-1 flex flex-wrap items-center gap-2 text-xs text-slate-500">
      {label && <Badge tone={label.tone}>{label.text}</Badge>}
      {latest?.status === 'SENT' && (
        <span>
          to {latest.recipient} · {formatDateTime(latest.sentAt)}
        </span>
      )}
      {latest?.error && <span title={latest.error}>{latest.error}</span>}
      {latest?.status !== 'PENDING' && (
        <Button variant="ghost" className="px-2 py-1 text-xs" onClick={() => send.mutate()} disabled={send.isPending}>
          {send.isPending ? 'Sending…' : latest?.status === 'SENT' ? 'Send again' : 'Email to customer'}
        </Button>
      )}
      {send.error && <span className="text-red-600">{send.error.message}</span>}
    </div>
  )
}
