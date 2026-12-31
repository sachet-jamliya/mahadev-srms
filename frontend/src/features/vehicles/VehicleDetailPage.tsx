import type { ReactNode } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import { Badge, Button, Card, ErrorBanner, Spinner } from '../../components/ui'
import { formatDate, formatDateTime } from '../../lib/format'
import { VehicleInvoiceCard } from '../invoices/VehicleInvoiceCard'
import { useCan } from '../auth/permissions'
import { useDeleteVehicle, useVehicle } from './api'
import { InsuranceCopyRow } from './InsuranceCopyRow'
import { BATTERY_LABELS, CATEGORY_LABELS, formatRupees, SOLD_BY_LABELS, SPEED_MODE_LABELS, STATUS_LABELS, validity, vehicleTitle } from './labels'
import { VehicleServiceCard } from '../service/VehicleServiceCard'

function Detail({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div>
      <dt className="text-xs font-medium uppercase tracking-wide text-slate-500">{label}</dt>
      <dd className="mt-0.5 text-sm text-slate-900">{children === null || children === '' || children === undefined ? '—' : children}</dd>
    </div>
  )
}

function Validity({ date }: { date: string | null }) {
  const v = validity(date)
  if (!v) return <>—</>
  return <span className={v.expired ? 'text-red-600' : ''}>{v.text}</span>
}

const unit = (value: number | null, suffix: string) => (value == null ? null : `${value} ${suffix}`)

export function VehicleDetailPage() {
  const can = useCan()
  const params = useParams()
  const customerId = Number(params.customerId)
  const vehicleId = Number(params.vehicleId)
  const navigate = useNavigate()
  const { data: v, error, isPending } = useVehicle(customerId, vehicleId)
  const remove = useDeleteVehicle(customerId)
  // Set by the scooter form when the scooter saved but its insurance copy didn't upload.
  const notice = (useLocation().state as { notice?: string } | null)?.notice

  if (isPending) return <Spinner />
  if (error) {
    return (
      <div className="mx-auto max-w-3xl space-y-4">
        <Link to={can('customers') ? `/customers/${customerId}` : '/vehicles'} className="text-sm text-slate-500 hover:text-slate-700">
          ← Back
        </Link>
        <ErrorBanner error={error} />
      </div>
    )
  }

  function onDelete() {
    if (window.confirm(`Remove ${vehicleTitle(v!)} (${v!.chassisNumber}) from ${v!.owner.fullName}? Use this only for an entry made by mistake.`)) {
      remove.mutate(vehicleId, { onSuccess: () => navigate(`/customers/${customerId}`) })
    }
  }

  return (
    <div className="mx-auto max-w-5xl space-y-5">
      <div>
        <Link to={can('customers') ? `/customers/${customerId}` : '/vehicles'} className="text-sm text-slate-500 hover:text-slate-700">
          ← {can('customers') ? v.owner.fullName : 'Sold scooters'}
        </Link>
        <div className="mt-1 flex flex-wrap items-start justify-between gap-3">
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <h1 className="text-xl font-semibold">{vehicleTitle(v)}</h1>
              <Badge tone={v.status === 'ACTIVE' ? 'green' : 'slate'}>{STATUS_LABELS[v.status]}</Badge>
              {v.soldBy === 'OUTSIDE' && <Badge tone="blue">Outside</Badge>}
            </div>
            <p className="text-sm text-slate-500">
              {v.category === 'NON_RTO' ? 'Non-RTO' : (v.registrationNumber ?? 'Not registered yet')} · Chassis {v.chassisNumber}
              {!can('customers') && ` · ${v.owner.fullName}, ${v.owner.primaryMobile}`}
            </p>
          </div>
          <div className="flex gap-2">
            {can('remove') && (
              <Button variant="danger" onClick={onDelete} disabled={remove.isPending}>
                Remove
              </Button>
            )}
            {can('customers') && (
              <Link
                to={`/customers/${customerId}/vehicles/${vehicleId}/edit`}
                className="inline-flex items-center rounded-md bg-brand-600 px-3 py-2 text-sm font-medium text-white hover:bg-brand-700"
              >
                Edit
              </Link>
            )}
          </div>
        </div>
      </div>

      <ErrorBanner error={remove.error} />
      {notice && (
        <div role="alert" className="rounded-md border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">
          {notice}
        </div>
      )}

      {v.soldBy !== 'OUTSIDE' && can('invoices') && <VehicleInvoiceCard customerId={customerId} vehicleId={vehicleId} />}
      <VehicleServiceCard customerId={customerId} vehicleId={vehicleId} />

      <div className="grid gap-5 lg:grid-cols-2">
        <Card title="Scooter">
          <dl className="grid grid-cols-2 gap-4">
            <Detail label="Model">{v.modelName}</Detail>
            <Detail label="Category">{CATEGORY_LABELS[v.category]}</Detail>
            <Detail label="Colour">{v.color}</Detail>
            <Detail label="Manufacture year">{v.manufactureYear}</Detail>
            <Detail label="Speed modes">{v.speedModes.map((m) => SPEED_MODE_LABELS[m]).join(', ')}</Detail>
          </dl>
        </Card>
        <Card title="Identity numbers">
          <dl className="grid grid-cols-2 gap-4">
            <Detail label="Chassis (VIN)">{v.chassisNumber}</Detail>
            <Detail label="Motor">{v.motorNumber}</Detail>
            <Detail label="Registration">{v.registrationNumber}</Detail>
            <Detail label="Key">{v.keyNumber}</Detail>
          </dl>
        </Card>
        <Card title="Battery and motor">
          <dl className="grid grid-cols-2 gap-4">
            <Detail label="Battery serial">{v.batteryNumber}</Detail>
            <Detail label="Battery type">{v.batteryType && BATTERY_LABELS[v.batteryType]}</Detail>
            <Detail label="Capacity">{unit(v.batteryCapacityKwh, 'kWh')}</Detail>
            <Detail label="Voltage">{unit(v.batteryVoltage, 'V')}</Detail>
            <Detail label="Charger serial">{v.chargerNumber}</Detail>
            <Detail label="Motor power">{unit(v.motorPowerWatts, 'W')}</Detail>
            <Detail label="Range">{unit(v.rangeKm, 'km')}</Detail>
            <Detail label="Top speed">{unit(v.topSpeedKmph, 'km/h')}</Detail>
          </dl>
        </Card>
        <Card title="Purchase">
          <dl className="grid grid-cols-2 gap-4">
            <Detail label="Sold by">{SOLD_BY_LABELS[v.soldBy]}</Detail>
            <Detail label="Purchase date">{formatDate(v.purchaseDate)}</Detail>
            <Detail label="Delivery date">{v.deliveryDate ? formatDate(v.deliveryDate) : 'Not delivered'}</Detail>
            {can('salePrices') && (
              <>
                <Detail label="Invoice number">{v.invoiceNumber}</Detail>
                <Detail label="Ex-showroom price">{formatRupees(v.exShowroomPrice)}</Detail>
                <Detail label="On-road price">{formatRupees(v.onRoadPrice)}</Detail>
              </>
            )}
          </dl>
        </Card>
        <Card title={can('salePrices') ? 'Warranty and insurance' : 'Warranty'}>
          <dl className="grid grid-cols-2 gap-4">
            <Detail label="Battery warranty">
              <Validity date={v.batteryWarrantyUntil} />
            </Detail>
            <Detail label="Motor warranty">
              <Validity date={v.vehicleWarrantyUntil} />
            </Detail>
            {can('salePrices') && (
              <>
                <Detail label="Insurance company">{v.insuranceProvider}</Detail>
                <Detail label="Policy number">{v.insurancePolicyNumber}</Detail>
                <Detail label="Insurance">
                  <Validity date={v.insuranceValidUntil} />
                </Detail>
                <InsuranceCopyRow vehicle={v} />
              </>
            )}
          </dl>
        </Card>
        <Card title="Other">
          <dl className="grid gap-4">
            <Detail label="Remarks">{v.remarks && <span className="whitespace-pre-wrap">{v.remarks}</span>}</Detail>
            <Detail label="Last updated">{formatDateTime(v.updatedAt)}</Detail>
          </dl>
        </Card>
      </div>
    </div>
  )
}
