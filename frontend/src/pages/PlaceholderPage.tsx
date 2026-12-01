interface PlaceholderPageProps {
  title: string
  description: string
}

/** Stand-in for screens that will be built in later steps. */
export function PlaceholderPage({ title, description }: PlaceholderPageProps) {
  return (
    <div className="mx-auto max-w-5xl">
      <h1 className="text-xl font-semibold">{title}</h1>
      <div className="mt-6 rounded-xl border border-dashed border-slate-300 bg-white p-10 text-center">
        <p className="text-sm text-slate-500">{description}</p>
      </div>
    </div>
  )
}
