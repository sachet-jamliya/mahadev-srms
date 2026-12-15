import { Link } from 'react-router'
import { Badge, Card, ErrorBanner, Spinner } from '../../components/ui'
import { formatDate } from '../../lib/format'
import { formatRupees } from '../vehicles/labels'
import { useVehicleServiceJobs, useVehicleServiceStatus } from './api'
import { JOB_STATUS_LABELS, JOB_STATUS_TONES, jobTypeLabel } from './labels'

const FREE_TONES = { USED: 'slate', DUE: 'green', UPCOMING: 'blue' } as const

/** Service section on a scooter's page: free services, warranty, current job and history. */
export function VehicleServiceCard({ customerId, vehicleId }: { customerId: number; vehicleId: number }) {
  const status = useVehicleServiceStatus(customerId, vehicleId)
  const jobs = useVehicleServiceJobs(customerId, vehicleId)
  const s = status.data

  return (
    <Card
      title="Service"
      actions={
        s &&
        !s.activeJob && (
          <Link
            to={`/service/new?customerId=${customerId}&vehicleId=${vehicleId}`}
            className="inline-flex items-center rounded-md bg-brand-600 px-3 py-2 text-sm font-medium text-white hover:bg-brand-700"
          >
            New service job
          </Link>
        )
      }
    >
      <div className="space-y-4">
        <ErrorBanner error={status.error ?? jobs.error} />
        {(status.isPending || jobs.isPending) && <Spinner />}
        {s?.activeJob && (
          <div className="rounded-lg border border-sky-200 bg-sky-50 px-3 py-2 text-sm text-sky-800">
            In the workshop now on job{' '}
            <Link to={`/service/${s.activeJob.id}`} className="font-medium underline">
              {s.activeJob.jobNumber}
            </Link>
          </div>
        )}
        {s && (
          <div className="grid gap-3 sm:grid-cols-2">
            <div>
              <p className="text-xs font-medium uppercase tracking-wide text-slate-500">Free services</p>
              {s.soldBy === 'OUTSIDE' ? (
                <p className="mt-1 text-sm text-slate-500">None: bought outside (paid service and repairs only).</p>
              ) : (
                <ul className="mt-1 space-y-1 text-sm">
                  {s.freeServices.map((f) => (
                    <li key={f.number} className="flex flex-wrap items-center gap-2">
                      <span className="w-28">Free service {f.number}</span>
                      <Badge tone={FREE_TONES[f.status]}>{f.status === 'USED' ? 'Used' : f.status === 'DUE' ? 'Due' : 'Upcoming'}</Badge>
                      {f.job ? (
                        <Link to={`/service/${f.job.id}`} className="text-xs text-slate-500 hover:text-brand-700">
                          {f.job.jobNumber}
                        </Link>
                      ) : (
                        <span className="text-xs text-slate-500">from {formatDate(f.dueDate)}</span>
                      )}
                    </li>
                  ))}
                  <li className="text-xs text-slate-500">Usual labour charge {formatRupees(s.freeServiceLabourCharge)} on a free service.</li>
                </ul>
              )}
            </div>
            <div>
              <p className="text-xs font-medium uppercase tracking-wide text-slate-500">Warranty today</p>
              <ul className="mt-1 space-y-1 text-sm">
                {(
                  [
                    ['Battery', s.batteryWarranty],
                    ['Motor', s.vehicleWarranty],
                  ] as const
                ).map(([label, w]) => (
                  <li key={label} className="flex items-center gap-2">
                    <span className="w-16">{label}</span>
                    {w.validUntil ? (
                      <span className={w.valid ? 'text-brand-700' : 'text-red-600'}>
                        {w.valid ? 'Valid till' : 'Expired'} {formatDate(w.validUntil)}
                      </span>
                    ) : (
                      <span className="text-slate-400">Not recorded</span>
                    )}
                  </li>
                ))}
              </ul>
            </div>
          </div>
        )}
        {jobs.data && (
          <div>
            <p className="text-xs font-medium uppercase tracking-wide text-slate-500">History</p>
            {jobs.data.length === 0 ? (
              <p className="mt-1 text-sm text-slate-500">No service visits yet.</p>
            ) : (
              <ul className="mt-1 divide-y divide-slate-100 text-sm">
                {jobs.data.map((j) => (
                  <li key={j.id} className="flex flex-wrap items-center justify-between gap-2 py-2">
                    <div>
                      <Link to={`/service/${j.id}`} className="font-medium tabular-nums hover:text-brand-700">
                        {j.jobNumber}
                      </Link>
                      <span className="ml-2 text-slate-500">
                        {formatDate(j.dateIn)} · {jobTypeLabel(j)}
                        {j.odometerKm != null ? ` · ${j.odometerKm} km` : ''}
                      </span>
                    </div>
                    <Badge tone={JOB_STATUS_TONES[j.status]}>{JOB_STATUS_LABELS[j.status]}</Badge>
                  </li>
                ))}
              </ul>
            )}
          </div>
        )}
      </div>
    </Card>
  )
}
