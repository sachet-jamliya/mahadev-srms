import type { ReactNode } from 'react'
import { createBrowserRouter } from 'react-router'
import { AppLayout } from '../components/layout/AppLayout'
import { NotFoundPage } from '../pages/NotFoundPage'
import { PlaceholderPage } from '../pages/PlaceholderPage'
import { CustomerDetailPage } from '../features/customers/CustomerDetailPage'
import { CustomerFormPage } from '../features/customers/CustomerFormPage'
import { CustomerListPage } from '../features/customers/CustomerListPage'
import { VehicleDetailPage } from '../features/vehicles/VehicleDetailPage'
import { VehicleFormPage } from '../features/vehicles/VehicleFormPage'
import { VehicleListPage } from '../features/vehicles/VehicleListPage'
import { InvoiceFormPage } from '../features/invoices/InvoiceFormPage'
import { InvoiceListPage } from '../features/invoices/InvoiceListPage'
import { ModelFormPage } from '../features/vehicle-models/ModelFormPage'
import { ModelListPage } from '../features/vehicle-models/ModelListPage'
import { DashboardPage } from '../features/dashboard/DashboardPage'
import { NewServiceJobPage } from '../features/service/NewServiceJobPage'
import { ServiceBoardPage } from '../features/service/ServiceBoardPage'
import { ServiceJobPage } from '../features/service/ServiceJobPage'
import { EmployeeDetailPage } from '../features/employees/EmployeeDetailPage'
import { EmployeeFormPage } from '../features/employees/EmployeeFormPage'
import { EmployeeListPage } from '../features/employees/EmployeeListPage'
import { ChangePasswordPage } from '../features/auth/ChangePasswordPage'
import { LoginPage } from '../features/auth/LoginPage'
import { Home, RequirePermission } from '../features/auth/RequirePermission'
import { RequireAuth } from '../features/auth/RequireAuth'
import type { Permission } from '../features/auth/permissions'
import { UsersPage } from '../features/users/UsersPage'

const only = (permission: Permission, page: ReactNode) => <RequirePermission permission={permission}>{page}</RequirePermission>

export const router = createBrowserRouter([
  { path: '/login', element: <LoginPage /> },
  {
    path: '/',
    element: (
      <RequireAuth>
        <AppLayout />
      </RequireAuth>
    ),
    children: [
      { index: true, element: <Home dashboard={<DashboardPage />} /> },
      { path: 'customers', element: only('customers', <CustomerListPage />) },
      { path: 'customers/new', element: only('customers', <CustomerFormPage />) },
      { path: 'customers/:customerId', element: only('customers', <CustomerDetailPage />) },
      { path: 'customers/:customerId/edit', element: only('customers', <CustomerFormPage />) },
      { path: 'customers/:customerId/vehicles/new', element: only('customers', <VehicleFormPage />) },
      { path: 'customers/:customerId/vehicles/:vehicleId', element: <VehicleDetailPage /> },
      { path: 'customers/:customerId/vehicles/:vehicleId/edit', element: only('customers', <VehicleFormPage />) },
      { path: 'customers/:customerId/vehicles/:vehicleId/invoice/new', element: only('invoices', <InvoiceFormPage />) },
      { path: 'invoices', element: only('invoices', <InvoiceListPage />) },
      { path: 'vehicles', element: <VehicleListPage /> },
      { path: 'vehicles/models', element: <ModelListPage /> },
      { path: 'vehicles/models/new', element: only('editModels', <ModelFormPage />) },
      { path: 'vehicles/models/:modelId/edit', element: only('editModels', <ModelFormPage />) },
      { path: 'employees', element: only('employees', <EmployeeListPage />) },
      { path: 'employees/new', element: only('employees', <EmployeeFormPage />) },
      { path: 'employees/:employeeId', element: only('employees', <EmployeeDetailPage />) },
      { path: 'employees/:employeeId/edit', element: only('employees', <EmployeeFormPage />) },
      { path: 'users', element: only('users', <UsersPage />) },
      { path: 'account/password', element: <ChangePasswordPage /> },
      { path: 'sales', element: only('dashboard', <PlaceholderPage title="Sales" description="Sales will be added later." />) },
      { path: 'service', element: <ServiceBoardPage /> },
      { path: 'service/new', element: <NewServiceJobPage /> },
      { path: 'service/:jobId', element: <ServiceJobPage /> },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
])
