import { useRef, useState } from 'react'
import { Button, ErrorBanner } from '../../components/ui'
import { formatDateTime } from '../../lib/format'
import { useCan } from '../auth/permissions'
import { useDeleteInsuranceCopy, useUploadInsuranceCopy } from './api'
import { fileSize, insuranceCopyProblem } from './insuranceCopy'
import type { Vehicle } from './types'

/** Insurance copy (PDF) on the scooter page: view, download, upload, replace or remove. */
export function InsuranceCopyRow({ vehicle }: { vehicle: Vehicle }) {
  const can = useCan()
  const input = useRef<HTMLInputElement>(null)
  const upload = useUploadInsuranceCopy(vehicle.owner.id)
  const remove = useDeleteInsuranceCopy(vehicle.owner.id)
  const [problem, setProblem] = useState<string | null>(null)
  const copy = vehicle.insuranceCopy

  function onPick(picked: File | undefined) {
    if (input.current) input.current.value = ''
    if (!picked) return
    const issue = insuranceCopyProblem(picked)
    setProblem(issue)
    if (!issue) upload.mutate({ vehicleId: vehicle.id, file: picked })
  }

  return (
    <div className="col-span-2">
      <dt className="text-xs font-medium uppercase tracking-wide text-slate-500">Insurance copy (PDF)</dt>
      <dd className="mt-1 space-y-2 text-sm">
        {copy ? (
          <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
            <a href={`${copy.url}?inline=true`} target="_blank" rel="noreferrer" className="font-medium text-brand-700 hover:underline">
              {copy.fileName}
            </a>
            <span className="text-xs text-slate-500">
              {fileSize(copy.size)} · uploaded {formatDateTime(copy.uploadedAt)}
            </span>
            <a href={copy.url} download className="text-xs text-slate-600 hover:underline">
              Download
            </a>
          </div>
        ) : (
          <p className="text-slate-500">Not uploaded</p>
        )}
        <div className="flex gap-2">
          <Button variant="secondary" className="text-xs" onClick={() => input.current?.click()} disabled={upload.isPending}>
            {upload.isPending ? 'Uploading…' : copy ? 'Replace PDF' : 'Upload PDF'}
          </Button>
          {copy && can('remove') && (
            <Button
              variant="ghost"
              className="text-xs text-red-600"
              disabled={remove.isPending}
              onClick={() => window.confirm(`Remove ${copy.fileName}?`) && remove.mutate(vehicle.id)}
            >
              Remove
            </Button>
          )}
          <input ref={input} type="file" accept="application/pdf,.pdf" className="hidden" onChange={(e) => onPick(e.target.files?.[0])} />
        </div>
        {problem && <p className="text-xs text-red-600">{problem}</p>}
        <ErrorBanner error={upload.error ?? remove.error} />
      </dd>
    </div>
  )
}
