import { useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { Button, Card, ErrorBanner, Field, Input, Select, Spinner, Textarea } from '../../components/ui'
import { fieldErrorsOf } from '../../lib/errors'
import { formatDate } from '../../lib/format'
import { useAddresses } from '../customers/api'
import { useVehicle } from '../vehicles/api'
import { formatRupees, vehicleTitle } from '../vehicles/labels'
import type { Vehicle } from '../vehicles/types'
import { useIssueInvoice } from './api'
import { gstBreakdown, PAYMENT_MODES, type InvoiceInput } from './types'

type AmountKey = 'exShowroomPrice' | 'gstRate' | 'registrationCharges' | 'insuranceAmount' | 'accessoriesAmount' | 'discount'

const today = () => new Date().toLocaleDateString('en-CA')
const num = (value: string) => (value.trim() === '' ? 0 : Number(value))

/** Route: /customers/:customerId/vehicles/:vehicleId/invoice/new */
export function InvoiceFormPage() {
  const params = useParams()
  const customerId = Number(params.customerId)
  const vehicleId = Number(params.vehicleId)
  const vehicle = useVehicle(customerId, vehicleId)
  if (vehicle.isPending) return <Spinner />
  if (vehicle.error) return <ErrorBanner error={vehicle.error} />
  return <InvoiceForm customerId={customerId} vehicle={vehicle.data} />
}

function InvoiceForm({ customerId, vehicle }: { customerId: number; vehicle: Vehicle }) {
  const navigate = useNavigate()
  const addresses = useAddresses(customerId)
  const issue = useIssueInvoice(customerId, vehicle.id)
  const errors = fieldErrorsOf(issue.error)
  const backTo = `/customers/${customerId}/vehicles/${vehicle.id}`

  const [invoiceDate, setInvoiceDate] = useState(today())
  const [amounts, setAmounts] = useState<Record<AmountKey, string>>({
    exShowroomPrice: vehicle.exShowroomPrice == null ? '' : String(vehicle.exShowroomPrice),
    gstRate: '5',
    registrationCharges: '',
    insuranceAmount: '',
    accessoriesAmount: '',
    discount: '',
  })
  const [paymentMode, setPaymentMode] = useState('')
  const [remarks, setRemarks] = useState('')

  const price = num(amounts.exShowroomPrice)
  const rate = num(amounts.gstRate)
  const { taxable, cgst, sgst } = gstBreakdown(price, rate)
  const extras = num(amounts.registrationCharges) + num(amounts.insuranceAmount) + num(amounts.accessoriesAmount)
  const total = price + extras - num(amounts.discount)
  const primaryAddress = addresses.data?.find((a) => a.primary)

  const set = (key: AmountKey) => (e: { target: { value: string } }) => setAmounts({ ...amounts, [key]: e.target.value })

  function onSubmit(e: FormEvent) {
    e.preventDefault()
    const value = (key: AmountKey) => (amounts[key].trim() === '' ? null : Number(amounts[key]))
    const input: InvoiceInput = {
      invoiceDate,
      exShowroomPrice: value('exShowroomPrice'),
      gstRate: value('gstRate'),
      registrationCharges: value('registrationCharges'),
      insuranceAmount: value('insuranceAmount'),
      accessoriesAmount: value('accessoriesAmount'),
      discount: value('discount'),
      paymentMode: paymentMode || null,
      remarks: remarks.trim() || null,
    }
    issue.mutate(input, { onSuccess: () => navigate(backTo) })
  }

  return (
    <form onSubmit={onSubmit} className="mx-auto max-w-3xl space-y-5" noValidate>
      <div>
        <Link to={backTo} className="text-sm text-slate-500 hover:text-slate-700">
          ← {vehicleTitle(vehicle)}
        </Link>
        <h1 className="mt-1 text-xl font-semibold">Generate invoice</h1>
        <p className="text-sm text-slate-500">
          The invoice copies the customer's and scooter's details as they are now. Check them before issuing.
        </p>
      </div>

      <ErrorBanner error={issue.error} />

      <Card title="Billed to and scooter">
        <div className="grid gap-4 text-sm sm:grid-cols-2">
          <div>
            <p className="font-medium">{vehicle.owner.fullName}</p>
            <p className="text-slate-600">
              {vehicle.owner.customerCode} · {vehicle.owner.primaryMobile}
            </p>
            {addresses.isPending ? null : primaryAddress ? (
              <p className="text-slate-600">
                {[primaryAddress.line1, primaryAddress.line2, primaryAddress.city, `${primaryAddress.state} - ${primaryAddress.pinCode}`]
                  .filter(Boolean)
                  .join(', ')}
              </p>
            ) : (
              <p className="text-amber-600">
                No address on file. <Link to={`/customers/${customerId}`} className="underline">Add one</Link> to print it on the invoice.
              </p>
            )}
          </div>
          <div>
            <p className="font-medium">
              {vehicleTitle(vehicle)}
              {vehicle.color ? ` · ${vehicle.color}` : ''}
            </p>
            <p className="text-slate-600">Chassis {vehicle.chassisNumber}</p>
            <p className="text-slate-600">Motor {vehicle.motorNumber}</p>
            <p className="text-slate-600">Purchased {formatDate(vehicle.purchaseDate)}</p>
          </div>
        </div>
      </Card>

      <Card title="Amounts">
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Invoice date" required error={errors.invoiceDate}>
            <Input type="date" value={invoiceDate} max={today()} onChange={(e) => setInvoiceDate(e.target.value)} />
          </Field>
          <Field label="Payment mode" error={errors.paymentMode}>
            <Select value={paymentMode} onChange={(e) => setPaymentMode(e.target.value)}>
              <option value="">—</option>
              {PAYMENT_MODES.map((m) => (
                <option key={m} value={m}>
                  {m}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Ex-showroom price, incl. GST (₹)" required error={errors.exShowroomPrice} hint="Filled from the scooter">
            <Input type="number" min={0} step="0.01" value={amounts.exShowroomPrice} onChange={set('exShowroomPrice')} aria-invalid={!!errors.exShowroomPrice} />
          </Field>
          <Field label="GST rate (%)" required error={errors.gstRate} hint="5% for electric scooters">
            <Input type="number" min={0} step="0.01" value={amounts.gstRate} onChange={set('gstRate')} aria-invalid={!!errors.gstRate} />
          </Field>
          <Field label="Registration / RTO charges (₹)" error={errors.registrationCharges}>
            <Input type="number" min={0} step="0.01" value={amounts.registrationCharges} onChange={set('registrationCharges')} />
          </Field>
          <Field label="Insurance (₹)" error={errors.insuranceAmount}>
            <Input type="number" min={0} step="0.01" value={amounts.insuranceAmount} onChange={set('insuranceAmount')} />
          </Field>
          <Field label="Accessories (₹)" error={errors.accessoriesAmount}>
            <Input type="number" min={0} step="0.01" value={amounts.accessoriesAmount} onChange={set('accessoriesAmount')} />
          </Field>
          <Field label="Discount (₹)" error={errors.discount}>
            <Input type="number" min={0} step="0.01" value={amounts.discount} onChange={set('discount')} />
          </Field>
          <Field label="Remarks" error={errors.remarks} className="sm:col-span-2">
            <Textarea rows={2} value={remarks} onChange={(e) => setRemarks(e.target.value)} maxLength={500} />
          </Field>
        </div>

        <dl className="mt-5 space-y-1 rounded-lg bg-slate-50 p-4 text-sm">
          <div className="flex justify-between text-slate-500">
            <dt>Taxable value</dt>
            <dd className="tabular-nums">{formatRupees(taxable)}</dd>
          </div>
          <div className="flex justify-between text-slate-500">
            <dt>CGST @ {rate / 2}% + SGST @ {rate / 2}%</dt>
            <dd className="tabular-nums">
              {formatRupees(cgst)} + {formatRupees(sgst)}
            </dd>
          </div>
          <div className="flex justify-between text-slate-500">
            <dt>Registration + insurance + accessories</dt>
            <dd className="tabular-nums">{formatRupees(extras)}</dd>
          </div>
          {num(amounts.discount) > 0 && (
            <div className="flex justify-between text-slate-500">
              <dt>Discount</dt>
              <dd className="tabular-nums">−{formatRupees(num(amounts.discount))}</dd>
            </div>
          )}
          <div className="flex justify-between border-t border-slate-200 pt-2 text-base font-semibold">
            <dt>Grand total</dt>
            <dd className="tabular-nums">{formatRupees(total)}</dd>
          </div>
        </dl>
      </Card>

      <div className="flex justify-end gap-2">
        <Button variant="secondary" onClick={() => navigate(backTo)}>
          Cancel
        </Button>
        <Button type="submit" disabled={issue.isPending}>
          {issue.isPending ? 'Issuing…' : 'Issue invoice'}
        </Button>
      </div>
    </form>
  )
}
