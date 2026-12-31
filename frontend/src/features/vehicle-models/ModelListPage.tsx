import { Link } from 'react-router'
import { Badge, Button, ErrorBanner } from '../../components/ui'
import { CATEGORY_LABELS, formatRupees } from '../vehicles/labels'
import { VehiclesTabs } from '../vehicles/VehiclesTabs'
import { useCan } from '../auth/permissions'
import { useSetVehicleModelActive, useVehicleModels } from './api'

const months = (value: number | null) => (value == null ? '—' : value % 12 === 0 ? `${value / 12} yr` : `${value} mo`)

/** Scooter models the showroom sells; each is onboarded once and picked when adding a customer's scooter. */
export function ModelListPage() {
  const { data: models, error, isPending } = useVehicleModels()
  const setActive = useSetVehicleModelActive()
  const canEdit = useCan()('editModels')

  return (
    <div className="mx-auto max-w-6xl">
      <VehiclesTabs />
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold">Vehicle models</h1>
          <p className="text-sm text-slate-500">
            {canEdit
              ? "Set up each model once. Its details are filled in automatically when you add a customer's scooter."
              : 'Models the showroom sells, with prices and warranty.'}
          </p>
        </div>
        {canEdit && (
          <Link
            to="/vehicles/models/new"
            className="inline-flex items-center rounded-md bg-brand-600 px-3 py-2 text-sm font-medium text-white hover:bg-brand-700"
          >
            + Onboard model
          </Link>
        )}
      </div>

      <div className="mt-4 space-y-3">
        <ErrorBanner error={error ?? setActive.error} />
      </div>

      <div className="mt-4 overflow-hidden rounded-xl border border-slate-200 bg-white">
        <div className="overflow-x-auto">
          <table className="min-w-full divide-y divide-slate-200 text-sm">
            <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-4 py-3">Model</th>
                <th className="px-4 py-3">Category</th>
                <th className="hidden px-4 py-3 lg:table-cell">Colours</th>
                <th className="hidden px-4 py-3 md:table-cell">Ex-showroom</th>
                <th className="hidden px-4 py-3 md:table-cell">Warranty (battery / motor)</th>
                <th className="px-4 py-3">Sold</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3" />
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {isPending && (
                <tr>
                  <td colSpan={8} className="px-4 py-10 text-center text-slate-500">
                    Loading models…
                  </td>
                </tr>
              )}
              {models?.length === 0 && (
                <tr>
                  <td colSpan={8} className="px-4 py-12 text-center text-slate-500">
                    No models yet. Onboard the first one.
                  </td>
                </tr>
              )}
              {models?.map((m) => (
                <tr key={m.id} className={m.active ? '' : 'bg-slate-50 text-slate-500'}>
                  <td className="px-4 py-3">
                    {canEdit ? (
                      <Link to={`/vehicles/models/${m.id}/edit`} className="font-medium hover:text-brand-700">
                        {m.name}
                      </Link>
                    ) : (
                      <span className="font-medium">{m.name}</span>
                    )}
                    {m.batteryCapacityKwh == null && m.exShowroomPrice == null && (
                      <p className="text-xs text-amber-600">Specs and price not filled in yet</p>
                    )}
                  </td>
                  <td className="px-4 py-3">
                    <Badge tone="blue">{CATEGORY_LABELS[m.category]}</Badge>
                  </td>
                  <td className="hidden max-w-64 px-4 py-3 text-slate-600 lg:table-cell">
                    <span className="line-clamp-2">{m.colours.join(', ') || '—'}</span>
                  </td>
                  <td className="hidden px-4 py-3 tabular-nums md:table-cell">{formatRupees(m.exShowroomPrice) || '—'}</td>
                  <td className="hidden px-4 py-3 md:table-cell">
                    {months(m.batteryWarrantyMonths)} / {months(m.vehicleWarrantyMonths)}
                  </td>
                  <td className="px-4 py-3 tabular-nums">{m.scootersSold}</td>
                  <td className="px-4 py-3">
                    <Badge tone={m.active ? 'green' : 'slate'}>{m.active ? 'Selling' : 'Discontinued'}</Badge>
                  </td>
                  <td className="whitespace-nowrap px-4 py-3 text-right">
                    {canEdit && (
                      <>
                        <Link to={`/vehicles/models/${m.id}/edit`} className="mr-1 rounded-md px-2 py-1 text-sm text-slate-600 hover:bg-slate-100">
                          Edit
                        </Link>
                        <Button
                          variant="ghost"
                          disabled={setActive.isPending}
                          onClick={() => {
                            if (!m.active || window.confirm(`Stop selling ${m.name}? It will no longer appear when adding a scooter. Scooters already sold are not affected.`)) {
                              setActive.mutate({ id: m.id, active: !m.active })
                            }
                          }}
                        >
                          {m.active ? 'Discontinue' : 'Resume selling'}
                        </Button>
                      </>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  )
}
