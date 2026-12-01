import { createBrowserRouter, Navigate } from 'react-router'
import { AppLayout } from '../components/layout/AppLayout'
import { NotFoundPage } from '../pages/NotFoundPage'
import { PlaceholderPage } from '../pages/PlaceholderPage'
import { CustomerDetailPage } from '../features/customers/CustomerDetailPage'
import { CustomerFormPage } from '../features/customers/CustomerFormPage'
import { CustomerListPage } from '../features/customers/CustomerListPage'

export const router = createBrowserRouter([
  {
    path: '/',
    element: <AppLayout />,
    children: [
      { index: true, element: <Navigate to="/customers" replace /> },
      { path: 'customers', element: <CustomerListPage /> },
      { path: 'customers/new', element: <CustomerFormPage /> },
      { path: 'customers/:customerId', element: <CustomerDetailPage /> },
      { path: 'customers/:customerId/edit', element: <CustomerFormPage /> },
      { path: 'vehicles', element: <PlaceholderPage title="Vehicles" description="Vehicle stock will be added later." /> },
      { path: 'sales', element: <PlaceholderPage title="Sales" description="Sales will be added later." /> },
      { path: 'service', element: <PlaceholderPage title="Service" description="Service management will be added later." /> },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
])
