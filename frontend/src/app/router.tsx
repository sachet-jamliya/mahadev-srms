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
import { RequireAuth } from '../features/auth/RequireAuth'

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
      { index: true, element: <DashboardPage /> },
      { path: 'customers', element: <CustomerListPage /> },
      { path: 'customers/new', element: <CustomerFormPage /> },
      { path: 'customers/:customerId', element: <CustomerDetailPage /> },
      { path: 'customers/:customerId/edit', element: <CustomerFormPage /> },
      { path: 'customers/:customerId/vehicles/new', element: <VehicleFormPage /> },
      { path: 'customers/:customerId/vehicles/:vehicleId', element: <VehicleDetailPage /> },
      { path: 'customers/:customerId/vehicles/:vehicleId/edit', element: <VehicleFormPage /> },
      { path: 'customers/:customerId/vehicles/:vehicleId/invoice/new', element: <InvoiceFormPage /> },
      { path: 'invoices', element: <InvoiceListPage /> },
      { path: 'vehicles', element: <VehicleListPage /> },
      { path: 'vehicles/models', element: <ModelListPage /> },
      { path: 'vehicles/models/new', element: <ModelFormPage /> },
      { path: 'vehicles/models/:modelId/edit', element: <ModelFormPage /> },
      { path: 'employees', element: <EmployeeListPage /> },
      { path: 'employees/new', element: <EmployeeFormPage /> },
      { path: 'employees/:employeeId', element: <EmployeeDetailPage /> },
      { path: 'employees/:employeeId/edit', element: <EmployeeFormPage /> },
      { path: 'account/password', element: <ChangePasswordPage /> },
      { path: 'sales', element: <PlaceholderPage title="Sales" description="Sales will be added later." /> },
      { path: 'service', element: <ServiceBoardPage /> },
      { path: 'service/new', element: <NewServiceJobPage /> },
      { path: 'service/:jobId', element: <ServiceJobPage /> },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
])
