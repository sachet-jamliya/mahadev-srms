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
import { EmployeeSelect } from '../employees/EmployeeSelect'
import { PAYMENT_MODES, type InvoiceInput } from './types'

type AmountKey = 'exShowroomPrice' | 'onRoadPrice'

const today = () => new Date().toLocaleDateString('en-CA')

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
    onRoadPrice: vehicle.onRoadPrice == null ? '' : String(vehicle.onRoadPrice),
  })
  const [paymentMode, setPaymentMode] = useState('')
  const [soldBy, setSoldBy] = useState('')
  const [remarks, setRemarks] = useState('')

  const exShowroom = Number(amounts.exShowroomPrice || 0)
  const onRoad = Number(amounts.onRoadPrice || 0)
  const primaryAddress = addresses.data?.find((a) => a.primary)

  const set = (key: AmountKey) => (e: { target: { value: string } }) => setAmounts({ ...amounts, [key]: e.target.value })

  function onSubmit(e: FormEvent) {
    e.preventDefault()
    const value = (key: AmountKey) => (amounts[key].trim() === '' ? null : Number(amounts[key]))
    const input: InvoiceInput = {
      invoiceDate,
      exShowroomPrice: value('exShowroomPrice'),
      onRoadPrice: value('onRoadPrice'),
      paymentMode: paymentMode || null,
      soldById: soldBy ? Number(soldBy) : null,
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
          One invoice number, printed as two copies: the RTO copy shows the ex-showroom price, the customer copy the
          on-road price. The customer's and scooter's details are copied as they are now; check them before issuing.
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
          <Field label="Ex-showroom price, incl. GST (₹)" required error={errors.exShowroomPrice} hint="Printed on the RTO copy">
            <Input type="number" min={0} step="0.01" value={amounts.exShowroomPrice} onChange={set('exShowroomPrice')} aria-invalid={!!errors.exShowroomPrice} />
          </Field>
          <Field label="On-road price (₹)" required error={errors.onRoadPrice} hint="Printed on the customer copy">
            <Input type="number" min={0} step="0.01" value={amounts.onRoadPrice} onChange={set('onRoadPrice')} aria-invalid={!!errors.onRoadPrice} />
          </Field>
          <Field label="Sold by" error={errors.soldById} hint="The sales executive who made the sale">
            <EmployeeSelect value={soldBy} onChange={setSoldBy} preferred={['SALES_EXECUTIVE', 'MANAGER', 'OWNER']} aria-label="Sold by" />
          </Field>
          <Field label="Remarks" error={errors.remarks} className="sm:col-span-2">
            <Textarea rows={2} value={remarks} onChange={(e) => setRemarks(e.target.value)} maxLength={500} />
          </Field>
        </div>

        <dl className="mt-5 grid gap-3 rounded-lg bg-slate-50 p-4 text-sm sm:grid-cols-2">
          <div>
            <dt className="text-slate-500">RTO copy shows</dt>
            <dd className="text-base font-semibold tabular-nums">{formatRupees(exShowroom)}</dd>
            <dd className="text-xs text-slate-500">Ex-showroom price, incl. GST</dd>
          </div>
          <div>
            <dt className="text-slate-500">Customer copy shows</dt>
            <dd className="text-base font-semibold tabular-nums">{formatRupees(onRoad)}</dd>
            <dd className="text-xs text-slate-500">On-road price</dd>
          </div>
        </dl>
        {onRoad > 0 && exShowroom > 0 && onRoad < exShowroom && (
          <p className="mt-2 text-xs text-amber-700">The on-road price is lower than the ex-showroom price. Check both before issuing.</p>
        )}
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
