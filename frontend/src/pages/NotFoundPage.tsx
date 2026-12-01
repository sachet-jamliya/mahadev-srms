import { Link } from 'react-router'

export function NotFoundPage() {
  return (
    <div className="mx-auto max-w-md py-20 text-center">
      <h1 className="text-xl font-semibold">Page not found</h1>
      <p className="mt-2 text-sm text-slate-500">The page you're looking for doesn't exist.</p>
      <Link to="/customers" className="mt-6 inline-block text-sm font-medium text-brand-700 hover:underline">
        Go to customers
      </Link>
    </div>
  )
}
