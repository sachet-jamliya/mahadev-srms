import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { ErrorBanner, Select, Spinner } from '../../components/ui'
import { formatDate, formatDateTime, humanize } from '../../lib/format'
import { formatRupees } from '../vehicles/labels'
import { useDashboard } from './api'
import type { AttentionList, Dashboard, DashboardRange, MonthSales, Period } from './types'

const SHOWROOM_NAME = 'Mahadev Electrical Vehicle'

const RANGE_LABELS: Record<DashboardRange, string> = {
  THIS_MONTH: 'This month',
  LAST_MONTH: 'Last month',
  THIS_FY: 'This financial year',
}

const monthShort = new Intl.DateTimeFormat('en-IN', { month: 'short' })
const monthLong = new Intl.DateTimeFormat('en-IN', { month: 'long', year: 'numeric' })
const todayLong = new Intl.DateTimeFormat('en-IN', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric', timeZone: 'Asia/Kolkata' })
const timeNow = new Intl.DateTimeFormat('en-IN', { hour: 'numeric', minute: '2-digit', second: '2-digit', hour12: true, timeZone: 'Asia/Kolkata' })

/** "2026-04-01" -> local Date without timezone shifts. */
function toDate(value: string): Date {
  const [y, m, d] = value.split('-').map(Number)
  return new Date(y, m - 1, d ?? 1)
}

/** ₹11.8 L / ₹1.2 Cr for big figures, full rupees below a lakh. */
function compactRupees(value: number): string {
  if (value >= 1_00_00_000) return `₹${(value / 1_00_00_000).toFixed(1)} Cr`
  if (value >= 1_00_000) return `₹${(value / 1_00_000).toFixed(1)} L`
  return formatRupees(Math.round(value))
}

function greeting(): string {
  const hour = Number(new Intl.DateTimeFormat('en-IN', { hour: 'numeric', hour12: false, timeZone: 'Asia/Kolkata' }).format(new Date()))
  return hour < 12 ? 'Good morning' : hour < 17 ? 'Good afternoon' : 'Good evening'
}

/** "Nov 2026" for a month, "FY 2025-26" for a financial year. */
function previousLabel(range: DashboardRange, previous: Period): string {
  if (range === 'THIS_FY') {
    const start = toDate(previous.from).getFullYear()
    return `FY ${start}-${String((start + 1) % 100).padStart(2, '0')}`
  }
  return monthLong.format(toDate(previous.from))
}

/** The home page: sales for the chosen period, things to act on, the year's trend and the latest activity. */
export function DashboardPage() {
  const [range, setRange] = useState<DashboardRange>('THIS_MONTH')
  const { data, isPending, isFetching, error } = useDashboard(range)

  return (
    <div className="mx-auto max-w-6xl">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold">
            {greeting()}, {SHOWROOM_NAME}
          </h1>
          <LiveDateTime />
        </div>
        <div className="flex gap-2">
          <Select value={range} onChange={(e) => setRange(e.target.value as DashboardRange)} aria-label="Period">
            {Object.entries(RANGE_LABELS).map(([value, label]) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </Select>
          <Link
            to="/customers/new"
            className="inline-flex shrink-0 items-center justify-center rounded-md bg-brand-600 px-3 py-2 text-sm font-medium text-white hover:bg-brand-700"
          >
            + New customer
          </Link>
        </div>
      </div>

      <div className="mt-4">
        <ErrorBanner error={error} />
      </div>

      {isPending && <Spinner label="Loading dashboard…" />}

      {data && (
        <div className={`mt-4 space-y-4 transition-opacity ${isFetching ? 'opacity-70' : ''}`}>
          <KpiCards data={data} />
          <div className="grid gap-4 lg:grid-cols-2">
            <NeedsAttention data={data} />
            <TopModels data={data} />
          </div>
          <MonthlyChart months={data.monthlySales} financialYear={data.financialYear} today={data.today} />
          <ServiceSection data={data} />
          <ActivityFeed data={data} />
        </div>
      )}
    </div>
  )
}

// ---- Date and time -----------------------------------------------------------------------------------------

/** Today's date and a ticking clock (showroom time), highlighted under the greeting. */
function LiveDateTime() {
  const [now, setNow] = useState(() => new Date())
  useEffect(() => {
    const timer = setInterval(() => setNow(new Date()), 1000)
    return () => clearInterval(timer)
  }, [])
  return (
    <div className="mt-2 inline-flex flex-wrap items-center gap-x-3 gap-y-1 rounded-lg bg-brand-50 px-3 py-1.5 text-sm font-medium text-brand-700 ring-1 ring-inset ring-brand-600/20">
      <span className="inline-flex items-center gap-1.5">
        <svg viewBox="0 0 20 20" fill="currentColor" className="h-4 w-4" aria-hidden="true">
          <path fillRule="evenodd" d="M5.75 2a.75.75 0 0 1 .75.75V4h7V2.75a.75.75 0 0 1 1.5 0V4h.25A2.75 2.75 0 0 1 18 6.75v8.5A2.75 2.75 0 0 1 15.25 18H4.75A2.75 2.75 0 0 1 2 15.25v-8.5A2.75 2.75 0 0 1 4.75 4H5V2.75A.75.75 0 0 1 5.75 2Zm-1 5.5c-.69 0-1.25.56-1.25 1.25v6.5c0 .69.56 1.25 1.25 1.25h10.5c.69 0 1.25-.56 1.25-1.25v-6.5c0-.69-.56-1.25-1.25-1.25H4.75Z" clipRule="evenodd" />
        </svg>
        {todayLong.format(now)}
      </span>
      <span className="h-4 w-px bg-brand-600/30" aria-hidden="true" />
      <span className="inline-flex items-center gap-1.5 tabular-nums">
        <svg viewBox="0 0 20 20" fill="currentColor" className="h-4 w-4" aria-hidden="true">
          <path fillRule="evenodd" d="M10 18a8 8 0 1 0 0-16 8 8 0 0 0 0 16Zm.75-13a.75.75 0 0 0-1.5 0v5c0 .2.08.39.22.53l3 3a.75.75 0 1 0 1.06-1.06l-2.78-2.78V5Z" clipRule="evenodd" />
        </svg>
        <time dateTime={now.toISOString()}>{timeNow.format(now)}</time>
      </span>
    </div>
  )
}

// ---- KPI cards -------------------------------------------------------------------------------------------

function KpiCards({ data }: { data: Dashboard }) {
  const { kpis, range, period, previousPeriod } = data
  const vs = `vs ${previousLabel(range, previousPeriod)}`
  const invoicesLink = `/invoices?status=ISSUED&from=${period.from}&to=${period.to}`
  return (
    <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
      <Kpi label="Vehicles sold" value={String(kpis.vehiclesSold)} to={invoicesLink}
        change={countChange(kpis.vehiclesSold, kpis.vehiclesSoldPrevious)} vs={vs} />
      <Kpi label="Sales value" value={compactRupees(kpis.salesValue)} to={invoicesLink} title={formatRupees(kpis.salesValue)}
        change={percentChange(kpis.salesValue, kpis.salesValuePrevious)} vs={vs} />
      <Kpi label="New customers" value={String(kpis.newCustomers)} to="/customers"
        change={countChange(kpis.newCustomers, kpis.newCustomersPrevious)} vs={vs} />
      <Kpi label="Vehicles on road" value={String(kpis.vehiclesOnRoad)} to="/vehicles" note="With customers, all time" />
    </div>
  )
}

interface Change {
  text: string
  direction: 'up' | 'down' | 'flat'
}

function countChange(now: number, before: number): Change {
  const diff = now - before
  return { text: diff === 0 ? 'No change' : `${diff > 0 ? '+' : '−'}${Math.abs(diff)}`, direction: diff > 0 ? 'up' : diff < 0 ? 'down' : 'flat' }
}

function percentChange(now: number, before: number): Change {
  if (before === 0) return now === 0 ? { text: 'No change', direction: 'flat' } : { text: 'New', direction: 'up' }
  const pct = Math.round(((now - before) / before) * 100)
  return { text: pct === 0 ? 'No change' : `${pct > 0 ? '+' : '−'}${Math.abs(pct)}%`, direction: pct > 0 ? 'up' : pct < 0 ? 'down' : 'flat' }
}

const CHANGE_COLORS = { up: 'text-brand-700', down: 'text-red-600', flat: 'text-slate-500' }
const CHANGE_ARROWS = { up: '↑', down: '↓', flat: '' }

function Kpi({ label, value, title, change, vs, note, to }: {
  label: string
  value: string
  title?: string
  change?: Change
  vs?: string
  note?: string
  to: string
}) {
  return (
    <Link to={to} className="rounded-xl border border-slate-200 bg-white px-4 py-3 transition-colors hover:border-brand-600/40">
      <p className="text-xs font-medium text-slate-500">{label}</p>
      <p className="mt-1 text-2xl font-semibold tabular-nums" title={title}>
        {value}
      </p>
      {change ? (
        <p className="mt-0.5 text-xs">
          <span className={CHANGE_COLORS[change.direction]}>
            {CHANGE_ARROWS[change.direction]} {change.text}
          </span>{' '}
          <span className="text-slate-400">{vs}</span>
        </p>
      ) : (
        <p className="mt-0.5 text-xs text-slate-400">{note}</p>
      )}
    </Link>
  )
}

// ---- Service -----------------------------------------------------------------------------------------------

/** Workshop at a glance: what is in, what is late, what was delivered and earned, and free services to call about. */
function ServiceSection({ data }: { data: Dashboard }) {
  const s = data.service
  const vs = `vs ${previousLabel(data.range, data.previousPeriod)}`
  const inWorkshop = s.open + s.inProgress + s.ready
  return (
    <section className="rounded-xl border border-slate-200 bg-white">
      <header className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-200 px-5 py-3">
        <h2 className="text-sm font-semibold">Service</h2>
        <div className="flex items-center gap-3 text-sm">
          <Link to="/service" className="text-slate-500 hover:text-brand-700">
            Service board →
          </Link>
          <Link to="/service/new" className="rounded-md bg-brand-600 px-2.5 py-1 text-xs font-medium text-white hover:bg-brand-700">
            + New service job
          </Link>
        </div>
      </header>
      <div className="grid grid-cols-2 gap-3 p-4 md:grid-cols-5">
        <ServiceTile label="In workshop" value={String(inWorkshop)} to="/service" note={`${s.open} open · ${s.inProgress} in progress`} />
        <ServiceTile label="Ready for pickup" value={String(s.ready)} to="/service?tab=READY" note="Call the customer" tone={s.ready ? 'green' : undefined} />
        <ServiceTile label="Overdue" value={String(s.overdueCount)} to="/service" note="Past the promised date" tone={s.overdueCount ? 'red' : undefined} />
        <ServiceTile label="Delivered" value={String(s.delivered)} to="/service?tab=DELIVERED" change={countChange(s.delivered, s.deliveredPrevious)} vs={vs} />
        <ServiceTile
          label="Service revenue"
          value={compactRupees(s.revenue)}
          title={formatRupees(s.revenue)}
          to="/service?tab=DELIVERED"
          change={percentChange(s.revenue, s.revenuePrevious)}
          vs={vs}
          note="Labour + parts, no GST"
        />
      </div>
      <div className="grid gap-4 border-t border-slate-100 p-4 lg:grid-cols-2">
        <div>
          <h3 className="text-xs font-medium uppercase tracking-wide text-slate-500">Overdue jobs</h3>
          {s.overdue.length === 0 ? (
            <p className="py-3 text-sm text-slate-400">No job is past its promised date.</p>
          ) : (
            <ul className="mt-1 divide-y divide-slate-100">
              {s.overdue.map((j) => (
                <li key={j.jobId} className="flex flex-wrap items-center justify-between gap-x-4 gap-y-1 py-2 text-sm">
                  <div className="min-w-0">
                    <Link to={`/service/${j.jobId}`} className="font-medium tabular-nums hover:text-brand-700">
                      {j.jobNumber}
                    </Link>
                    <span className="text-xs text-slate-500"> · {j.customerName} · </span>
                    <a href={`tel:${j.mobile}`} className="text-xs text-slate-500 hover:text-brand-700">
                      {j.mobile}
                    </a>
                    <p className="text-xs text-slate-500">{j.vehicle}</p>
                  </div>
                  <span className="text-xs text-red-700">{j.promisedDate ? `Promised ${formatDate(j.promisedDate)}` : ''}</span>
                </li>
              ))}
            </ul>
          )}
          {s.overdueCount > s.overdue.length && <p className="pt-1 text-xs text-slate-500">Showing the first {s.overdue.length} of {s.overdueCount}.</p>}
        </div>
        <div>
          <h3 className="text-xs font-medium uppercase tracking-wide text-slate-500">
            Free services due <span className="normal-case tracking-normal text-slate-400">· call to book</span>
          </h3>
          {s.freeServicesDue.count === 0 ? (
            <p className="py-3 text-sm text-slate-400">No free service due in the next {data.attention.windowDays} days.</p>
          ) : (
            <ul className="mt-1 divide-y divide-slate-100">
              {s.freeServicesDue.items.map((item) => (
                <li key={item.vehicleId} className="flex flex-wrap items-center justify-between gap-x-4 gap-y-1 py-2 text-sm">
                  <div className="min-w-0">
                    <Link to={`/customers/${item.customerId}/vehicles/${item.vehicleId}`} className="font-medium hover:text-brand-700">
                      {item.customerName}
                    </Link>
                    <span className="text-xs text-slate-500"> · </span>
                    <a href={`tel:${item.mobile}`} className="text-xs text-slate-500 hover:text-brand-700">
                      {item.mobile}
                    </a>
                    <p className="text-xs text-slate-500">{item.vehicle}</p>
                  </div>
                  <FreeServiceDue detail={item.detail} date={item.date!} today={data.today} />
                </li>
              ))}
            </ul>
          )}
          {s.freeServicesDue.count > s.freeServicesDue.items.length && (
            <p className="pt-1 text-xs text-slate-500">
              Showing the first {s.freeServicesDue.items.length} of {s.freeServicesDue.count}.
            </p>
          )}
        </div>
      </div>
    </section>
  )
}

function FreeServiceDue({ detail, date, today }: { detail: string; date: string; today: string }) {
  const days = Math.round((toDate(date).getTime() - toDate(today).getTime()) / 86_400_000)
  const when = days < 0 ? `due since ${formatDate(date)}` : days === 0 ? 'due today' : `due ${formatDate(date)} (${days} day${days === 1 ? '' : 's'})`
  return <span className={`text-xs ${days <= 0 ? 'text-amber-800' : 'text-slate-600'}`}>{detail} {when}</span>
}

const TILE_TONES = { green: 'text-brand-700', red: 'text-red-600' }

function ServiceTile({ label, value, title, note, change, vs, to, tone }: {
  label: string
  value: string
  title?: string
  note?: string
  change?: Change
  vs?: string
  to: string
  tone?: keyof typeof TILE_TONES
}) {
  return (
    <Link to={to} className="rounded-lg border border-slate-200 px-3 py-2.5 transition-colors hover:border-brand-600/40">
      <p className="text-xs font-medium text-slate-500">{label}</p>
      <p className={`mt-1 text-xl font-semibold tabular-nums ${tone ? TILE_TONES[tone] : ''}`} title={title}>
        {value}
      </p>
      {change && (
        <p className="mt-0.5 text-xs">
          <span className={CHANGE_COLORS[change.direction]}>
            {CHANGE_ARROWS[change.direction]} {change.text}
          </span>{' '}
          <span className="text-slate-400">{vs}</span>
        </p>
      )}
      {note && <p className="mt-0.5 text-xs text-slate-400">{note}</p>}
    </Link>
  )
}

// ---- Needs attention -------------------------------------------------------------------------------------

type AttentionKey = 'insuranceExpiring' | 'warrantyEnding' | 'missingKyc' | 'notInvoiced'

const ATTENTION_TONES = {
  red: { dot: 'bg-red-500', pill: 'bg-red-50 text-red-700 ring-red-600/20' },
  amber: { dot: 'bg-amber-500', pill: 'bg-amber-50 text-amber-800 ring-amber-600/20' },
  blue: { dot: 'bg-sky-500', pill: 'bg-sky-50 text-sky-700 ring-sky-600/20' },
}

function NeedsAttention({ data }: { data: Dashboard }) {
  const [open, setOpen] = useState<AttentionKey | null>(null)
  const days = data.attention.windowDays
  const rows: { key: AttentionKey; label: string; hint: string; tone: keyof typeof ATTENTION_TONES }[] = [
    { key: 'insuranceExpiring', label: 'Insurance to renew', hint: `Expired in the last ${days} days or expiring in the next ${days}`, tone: 'red' },
    { key: 'warrantyEnding', label: 'Warranty ending', hint: `Vehicle or battery warranty ending in the next ${days} days`, tone: 'amber' },
    { key: 'missingKyc', label: 'Customers missing KYC', hint: 'Active customers without an Aadhaar or PAN photo', tone: 'amber' },
    { key: 'notInvoiced', label: 'Vehicles not invoiced', hint: 'Bought in the last 90 days with no issued invoice', tone: 'blue' },
  ]
  return (
    <section className="rounded-xl border border-slate-200 bg-white">
      <header className="border-b border-slate-200 px-5 py-3">
        <h2 className="text-sm font-semibold">Needs attention</h2>
      </header>
      <ul className="divide-y divide-slate-100">
        {rows.map((row) => {
          const list = data.attention[row.key]
          const isOpen = open === row.key
          const tone = ATTENTION_TONES[row.tone]
          return (
            <li key={row.key}>
              <button
                type="button"
                onClick={() => setOpen(isOpen ? null : row.key)}
                disabled={list.count === 0}
                aria-expanded={isOpen}
                title={row.hint}
                className="flex w-full items-center gap-3 px-5 py-3 text-left text-sm hover:bg-slate-50 disabled:cursor-default disabled:hover:bg-transparent"
              >
                <span className={`h-2 w-2 shrink-0 rounded-full ${list.count ? tone.dot : 'bg-slate-300'}`} />
                <span className={`flex-1 ${list.count ? '' : 'text-slate-400'}`}>{row.label}</span>
                <span className={`rounded-full px-2 py-0.5 text-xs font-medium ring-1 ring-inset ${list.count ? tone.pill : 'bg-slate-50 text-slate-400 ring-slate-200'}`}>
                  {list.count}
                </span>
                <span className="w-3 text-xs text-slate-400">{list.count ? (isOpen ? '▴' : '▾') : ''}</span>
              </button>
              {isOpen && <AttentionItems list={list} today={data.today} kind={row.key} />}
            </li>
          )
        })}
      </ul>
    </section>
  )
}

function AttentionItems({ list, today, kind }: { list: AttentionList; today: string; kind: AttentionKey }) {
  return (
    <div className="bg-slate-50 px-5 pb-3 pt-1">
      <ul className="divide-y divide-slate-200/70">
        {list.items.map((item) => (
          <li key={`${item.customerId}-${item.vehicleId ?? ''}`} className="flex flex-wrap items-center justify-between gap-x-4 gap-y-1 py-2 text-sm">
            <div className="min-w-0">
              <Link to={`/customers/${item.customerId}`} className="font-medium hover:text-brand-700">
                {item.customerName}
              </Link>
              <span className="text-xs text-slate-500"> · {item.customerCode} · </span>
              <a href={`tel:${item.mobile}`} className="text-xs text-slate-500 hover:text-brand-700">
                {item.mobile}
              </a>
              {item.vehicleId && (
                <p className="text-xs text-slate-500">
                  <Link to={`/customers/${item.customerId}/vehicles/${item.vehicleId}`} className="hover:text-brand-700">
                    {item.vehicle}
                  </Link>
                </p>
              )}
            </div>
            <DueLabel kind={kind} detail={item.detail} date={item.date} today={today} />
          </li>
        ))}
      </ul>
      {list.count > list.items.length && (
        <p className="pt-2 text-xs text-slate-500">
          Showing the first {list.items.length} of {list.count}.
        </p>
      )}
    </div>
  )
}

function DueLabel({ kind, detail, date, today }: { kind: AttentionKey; detail: string; date: string | null; today: string }) {
  if (!date) return <span className="text-xs text-amber-800">{detail}</span>
  if (kind === 'notInvoiced') return <span className="text-xs text-slate-500">Bought {formatDate(date)}</span>
  const days = Math.round((toDate(date).getTime() - toDate(today).getTime()) / 86_400_000)
  const when = days < 0 ? `expired ${formatDate(date)}` : days === 0 ? 'ends today' : `ends ${formatDate(date)} (${days} day${days === 1 ? '' : 's'})`
  const color = days < 0 ? 'text-red-700' : days <= 7 ? 'text-amber-800' : 'text-slate-600'
  return (
    <span className={`text-xs ${color}`}>
      {detail} {when}
    </span>
  )
}

// ---- Top models ------------------------------------------------------------------------------------------

function TopModels({ data }: { data: Dashboard }) {
  const max = Math.max(1, ...data.topModels.map((m) => m.count))
  return (
    <section className="rounded-xl border border-slate-200 bg-white">
      <header className="flex items-center justify-between border-b border-slate-200 px-5 py-3">
        <h2 className="text-sm font-semibold">Top models</h2>
        <span className="text-xs text-slate-500">FY {data.financialYear}</span>
      </header>
      <div className="p-5">
        {data.topModels.length === 0 ? (
          <p className="py-6 text-center text-sm text-slate-500">No vehicles invoiced this financial year yet.</p>
        ) : (
          <ul className="space-y-3">
            {data.topModels.map((m) => (
              <li key={m.modelName}>
                <div className="flex justify-between text-sm">
                  <span>{m.modelName}</span>
                  <span className="tabular-nums text-slate-500">{m.count}</span>
                </div>
                <div className="mt-1 h-1.5 rounded-full bg-slate-100">
                  <div className="h-1.5 rounded-full bg-brand-600" style={{ width: `${(m.count / max) * 100}%` }} />
                </div>
              </li>
            ))}
          </ul>
        )}
      </div>
    </section>
  )
}

// ---- Monthly chart ---------------------------------------------------------------------------------------

function MonthlyChart({ months, financialYear, today }: { months: MonthSales[]; financialYear: string; today: string }) {
  const max = Math.max(1, ...months.map((m) => m.count))
  const current = today.slice(0, 7)
  const total = months.reduce((sum, m) => sum + m.count, 0)
  return (
    <section className="rounded-xl border border-slate-200 bg-white">
      <header className="flex items-center justify-between border-b border-slate-200 px-5 py-3">
        <h2 className="text-sm font-semibold">Vehicles sold by month</h2>
        <span className="text-xs text-slate-500">
          FY {financialYear} · {total} sold
        </span>
      </header>
      <div className="flex h-52 items-end gap-2 px-5 pb-3 pt-5">
        {months.map((m) => {
          const future = m.month > current
          const date = toDate(m.month)
          return (
            <div
              key={m.month}
              className="flex h-full flex-1 flex-col items-center justify-end gap-1"
              title={`${monthLong.format(date)}: ${m.count} sold, ${formatRupees(m.value)}`}
            >
              <span className="text-xs tabular-nums text-slate-500">{m.count > 0 ? m.count : ''}</span>
              <div
                className={`w-full max-w-10 rounded-t ${m.month === current ? 'bg-brand-600' : future ? 'bg-slate-100' : 'bg-brand-100'}`}
                style={{ height: `${Math.max((m.count / max) * 100, m.count > 0 ? 4 : 1)}%` }}
              />
              <span className={`text-xs ${m.month === current ? 'font-medium text-slate-700' : 'text-slate-400'}`}>
                {monthShort.format(date)}
              </span>
            </div>
          )
        })}
      </div>
    </section>
  )
}

// ---- Recent activity -------------------------------------------------------------------------------------

function ActivityFeed({ data }: { data: Dashboard }) {
  return (
    <section className="rounded-xl border border-slate-200 bg-white">
      <header className="border-b border-slate-200 px-5 py-3">
        <h2 className="text-sm font-semibold">Recent activity</h2>
      </header>
      {data.recentActivity.length === 0 ? (
        <p className="px-5 py-8 text-center text-sm text-slate-500">Nothing yet. Activity appears here as customers are added.</p>
      ) : (
        <ul className="divide-y divide-slate-100">
          {data.recentActivity.map((a, i) => (
            <li key={i} className="flex items-start gap-3 px-5 py-3 text-sm">
              <span className="mt-0.5 shrink-0 rounded-full bg-slate-100 px-2 py-0.5 text-xs font-medium text-slate-600">
                {humanize(a.activityType)}
              </span>
              <div className="min-w-0 flex-1">
                <Link to={`/customers/${a.customerId}`} className="font-medium hover:text-brand-700">
                  {a.customerName}
                </Link>
                <span className="text-xs text-slate-500"> · {a.customerCode}</span>
                {a.description && <p className="truncate text-xs text-slate-500">{a.description}</p>}
              </div>
              <span className="shrink-0 text-xs text-slate-400">{formatDateTime(a.occurredAt)}</span>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
