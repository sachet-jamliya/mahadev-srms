import { useRef } from 'react'
import { Button } from '../../components/ui'
import { useCan } from '../auth/permissions'
import { fileSize, insuranceCopyProblem } from './insuranceCopy'
import type { InsuranceCopy } from './types'

interface Props {
  /** Copy already saved on the scooter (edit form), if any. */
  existing: InsuranceCopy | null
  /** File chosen in this form, uploaded after the scooter is saved. */
  file: File | null
  /** True when the saved copy should be removed on save. */
  removeExisting: boolean
  problem: string | null
  onChange: (change: { file: File | null; removeExisting: boolean; problem: string | null }) => void
}

/** Choose the insurance copy PDF in the scooter form; the form uploads it once the scooter is saved. */
export function InsuranceCopyPicker({ existing, file, removeExisting, problem, onChange }: Props) {
  const can = useCan()
  const input = useRef<HTMLInputElement>(null)

  function onPick(picked: File | undefined) {
    if (input.current) input.current.value = ''
    if (!picked) return
    const issue = insuranceCopyProblem(picked)
    onChange({ file: issue ? null : picked, removeExisting, problem: issue })
  }

  const showExisting = existing && !file && !removeExisting
  return (
    <div className="sm:col-span-2">
      <span className="mb-1 block text-sm font-medium text-slate-700">Insurance copy (PDF)</span>
      <div className="flex flex-wrap items-center gap-2 rounded-md border border-dashed border-slate-300 bg-slate-50 px-3 py-2 text-sm">
        {file ? (
          <span className="font-medium">
            {file.name} <span className="font-normal text-slate-500">({fileSize(file.size)}, uploads when you save)</span>
          </span>
        ) : showExisting ? (
          <a href={`${existing.url}?inline=true`} target="_blank" rel="noreferrer" className="font-medium text-brand-700 hover:underline">
            {existing.fileName}
          </a>
        ) : (
          <span className="text-slate-500">{removeExisting ? 'Will be removed when you save' : 'No file chosen'}</span>
        )}
        <span className="ml-auto flex gap-2">
          <Button variant="secondary" className="text-xs" onClick={() => input.current?.click()}>
            {file || showExisting ? 'Replace' : 'Choose PDF'}
          </Button>
          {file && (
            <Button variant="ghost" className="text-xs" onClick={() => onChange({ file: null, removeExisting, problem: null })}>
              Clear
            </Button>
          )}
          {showExisting && can('remove') && (
            <Button variant="ghost" className="text-xs text-red-600" onClick={() => onChange({ file: null, removeExisting: true, problem: null })}>
              Remove
            </Button>
          )}
          {removeExisting && !file && (
            <Button variant="ghost" className="text-xs" onClick={() => onChange({ file: null, removeExisting: false, problem: null })}>
              Undo
            </Button>
          )}
        </span>
        <input ref={input} type="file" accept="application/pdf,.pdf" className="hidden" onChange={(e) => onPick(e.target.files?.[0])} />
      </div>
      {problem ? (
        <span className="mt-1 block text-xs text-red-600">{problem}</span>
      ) : (
        <span className="mt-1 block text-xs text-slate-500">The customer's policy document. PDF only, up to 5 MB.</span>
      )}
    </div>
  )
}
