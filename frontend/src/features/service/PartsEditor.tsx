import { Button, Input } from '../../components/ui'
import { formatRupees } from '../vehicles/labels'
import { emptyPart, rowAmount, type PartRow } from './parts'

interface Props {
  rows: PartRow[]
  onChange: (rows: PartRow[]) => void
  /** Labour charge as typed. */
  labour: number | null
  errors: Record<string, string>
  /** Prefix of backend field errors, e.g. "parts" or "job.parts". */
  errorPrefix: string
}

/** Parts fitted on the job, with the running total (labour + parts, no GST). */
export function PartsEditor({ rows, onChange, labour, errors, errorPrefix }: Props) {
  const set = (key: number, change: Partial<PartRow>) => onChange(rows.map((r) => (r.key === key ? { ...r, ...change } : r)))
  const partsTotal = rows.reduce((sum, r) => sum + rowAmount(r), 0)
  const err = (i: number, field: string) => errors[`${errorPrefix}[${i}].${field}`]

  return (
    <div className="space-y-3">
      {rows.length === 0 && <p className="text-sm text-slate-500">No parts added.</p>}
      {rows.length > 0 && (
        <div className="hidden grid-cols-[1fr_7rem_4.5rem_6.5rem_6.5rem_2rem] gap-2 text-xs font-medium uppercase tracking-wide text-slate-500 md:grid">
          <span>Part</span>
          <span>Part no.</span>
          <span className="text-right">Qty</span>
          <span className="text-right">Price (₹)</span>
          <span className="text-right">Amount</span>
          <span />
        </div>
      )}
      {rows.map((r, i) => (
        <div key={r.key} className="grid grid-cols-2 items-start gap-2 rounded-lg border border-slate-200 p-2 md:grid-cols-[1fr_7rem_4.5rem_6.5rem_6.5rem_2rem] md:border-0 md:p-0">
          <div className="col-span-2 md:col-span-1">
            <Input value={r.name} onChange={(e) => set(r.key, { name: e.target.value })} placeholder="e.g. Brake shoe" maxLength={150} aria-label="Part name" aria-invalid={!!err(i, 'name')} />
            <label className="mt-1 inline-flex items-center gap-1.5 text-xs text-slate-600">
              <input type="checkbox" checked={r.underWarranty} onChange={(e) => set(r.key, { underWarranty: e.target.checked })} />
              Under warranty (₹0)
            </label>
          </div>
          <Input value={r.partNumber} onChange={(e) => set(r.key, { partNumber: e.target.value })} placeholder="Part no." maxLength={50} aria-label="Part number" className="uppercase" />
          <Input type="number" min={1} max={999} value={r.quantity} onChange={(e) => set(r.key, { quantity: e.target.value })} aria-label="Quantity" className="text-right" aria-invalid={!!err(i, 'quantity')} />
          <Input type="number" min={0} step="0.01" value={r.unitPrice} onChange={(e) => set(r.key, { unitPrice: e.target.value })} placeholder="0.00" aria-label="Price of one" className="text-right" aria-invalid={!!err(i, 'unitPrice')} />
          <p className={`pt-2 text-right text-sm tabular-nums ${r.underWarranty ? 'text-slate-400' : ''}`}>{r.underWarranty ? 'Warranty' : formatRupees(rowAmount(r))}</p>
          <button type="button" onClick={() => onChange(rows.filter((x) => x.key !== r.key))} className="pt-1.5 text-lg leading-none text-slate-400 hover:text-red-600" aria-label="Remove part">
            ×
          </button>
          {(err(i, 'name') || err(i, 'quantity') || err(i, 'unitPrice')) && (
            <p className="col-span-full text-xs text-red-600">Fill the part name, a quantity of at least 1 and a price.</p>
          )}
        </div>
      ))}
      <Button variant="secondary" onClick={() => onChange([...rows, emptyPart()])} disabled={rows.length >= 50}>
        + Add part
      </Button>
      <dl className="ml-auto max-w-xs space-y-1 border-t border-slate-200 pt-3 text-sm">
        <div className="flex justify-between">
          <dt className="text-slate-500">Labour</dt>
          <dd className="tabular-nums">{labour == null ? 'To be decided' : formatRupees(labour)}</dd>
        </div>
        <div className="flex justify-between">
          <dt className="text-slate-500">Parts</dt>
          <dd className="tabular-nums">{formatRupees(partsTotal)}</dd>
        </div>
        <div className="flex justify-between text-base font-semibold">
          <dt>Total</dt>
          <dd className="tabular-nums">{formatRupees((labour ?? 0) + partsTotal)}</dd>
        </div>
        <p className="text-right text-xs text-slate-400">No GST on service</p>
      </dl>
    </div>
  )
}
