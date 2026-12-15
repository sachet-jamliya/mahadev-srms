export type DashboardRange = 'THIS_MONTH' | 'LAST_MONTH' | 'THIS_FY'

export interface Period {
  from: string
  to: string
}

export interface Kpis {
  vehiclesSold: number
  vehiclesSoldPrevious: number
  salesValue: number
  salesValuePrevious: number
  newCustomers: number
  newCustomersPrevious: number
  vehiclesOnRoad: number
}

export interface AttentionItem {
  customerId: number
  customerCode: string
  customerName: string
  mobile: string
  vehicleId: number | null
  vehicle: string | null
  date: string | null
  detail: string
}

export interface AttentionList {
  count: number
  items: AttentionItem[]
}

export interface Attention {
  windowDays: number
  insuranceExpiring: AttentionList
  warrantyEnding: AttentionList
  missingKyc: AttentionList
  notInvoiced: AttentionList
}

export interface MonthSales {
  /** "2026-04" */
  month: string
  count: number
  value: number
}

export interface ModelSales {
  modelName: string
  count: number
}

export interface RecentActivity {
  customerId: number
  customerCode: string
  customerName: string
  activityType: string
  description: string | null
  occurredAt: string
}

export interface JobItem {
  jobId: number
  jobNumber: string
  status: string
  customerId: number
  customerName: string
  mobile: string
  vehicleId: number
  vehicle: string
  promisedDate: string | null
}

/** Workshop figures; delivered and revenue are for the chosen period (labour + parts, no GST). */
export interface Workshop {
  open: number
  inProgress: number
  ready: number
  overdueCount: number
  overdue: JobItem[]
  delivered: number
  deliveredPrevious: number
  revenue: number
  revenuePrevious: number
  freeServicesDue: AttentionList
}

export interface Dashboard {
  today: string
  range: DashboardRange
  period: Period
  previousPeriod: Period
  kpis: Kpis
  attention: Attention
  financialYear: string
  monthlySales: MonthSales[]
  topModels: ModelSales[]
  recentActivity: RecentActivity[]
  service: Workshop
}
