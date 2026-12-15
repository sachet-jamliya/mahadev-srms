import type { ServicePart, ServicePartInput } from './types'

/** A part row while it is being typed; numbers stay strings until saved. */
export interface PartRow {
  key: number
  name: string
  partNumber: string
  quantity: string
  unitPrice: string
  underWarranty: boolean
}

let nextKey = 1
export const emptyPart = (): PartRow => ({ key: nextKey++, name: '', partNumber: '', quantity: '1', unitPrice: '', underWarranty: false })

export const toRows = (parts: ServicePart[]): PartRow[] =>
  parts.map((p) => ({
    key: nextKey++,
    name: p.name,
    partNumber: p.partNumber ?? '',
    quantity: String(p.quantity),
    unitPrice: String(p.unitPrice),
    underWarranty: p.underWarranty,
  }))

/** Rows with nothing typed are dropped. */
export const toPartInputs = (rows: PartRow[]): ServicePartInput[] =>
  rows
    .filter((r) => r.name.trim() || r.unitPrice.trim())
    .map((r) => ({
      name: r.name.trim(),
      partNumber: r.partNumber.trim() || null,
      quantity: Number(r.quantity || 0),
      unitPrice: Number(r.unitPrice || 0),
      underWarranty: r.underWarranty,
    }))

export const rowAmount = (r: PartRow) => (r.underWarranty ? 0 : Number(r.quantity || 0) * Number(r.unitPrice || 0))
