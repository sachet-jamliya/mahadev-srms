import { useRef, useState } from 'react'
import { Button } from '../../components/ui'
import { useCan } from '../auth/permissions'
import { kycPhotoProblem, type KycChange, type KycSlot } from './kyc'
import type { CustomerDocument } from './types'

interface Props {
  slot: KycSlot<string>
  /** Photo already saved for this customer or employee (edit form), if any. */
  existing: Pick<CustomerDocument, 'downloadUrl' | 'fileName' | 'originalFileName'> | undefined
  change: KycChange
  onChange: (change: KycChange) => void
}

/** One optional KYC photo section (e.g. Aadhaar front) with a preview; uploaded when the form is saved. */
export function KycPhotoField({ slot, existing, change, onChange }: Props) {
  const can = useCan()
  const input = useRef<HTMLInputElement>(null)
  // Preview of the picked file, read when it is picked. Only shown while that file is still the chosen one.
  const [picked, setPicked] = useState<{ file: File; dataUrl: string } | null>(null)
  const preview = picked && picked.file === change.file ? picked.dataUrl : null

  function onPick(file: File | undefined) {
    if (input.current) input.current.value = ''
    if (!file) return
    const problem = kycPhotoProblem(file)
    if (!problem) {
      const reader = new FileReader()
      reader.onload = () => setPicked({ file, dataUrl: String(reader.result) })
      reader.readAsDataURL(file)
    }
    onChange({ file: problem ? null : file, remove: change.remove, problem })
  }

  const showExisting = existing && !change.file && !change.remove
  const image = preview ?? (showExisting ? `${existing.downloadUrl}?inline=true` : null)

  return (
    <section className="flex flex-col rounded-lg border border-slate-200 p-3">
      <h3 className="text-sm font-medium text-slate-800">{slot.title}</h3>
      <p className="text-xs text-slate-500">{slot.hint}</p>

      <button
        type="button"
        onClick={() => input.current?.click()}
        className="mt-2 flex aspect-[1.6] items-center justify-center overflow-hidden rounded-md border border-dashed border-slate-300 bg-slate-50 text-xs text-slate-500 hover:border-brand-600 hover:bg-brand-50/40"
        aria-label={`Choose ${slot.title} image`}
      >
        {image ? (
          <img src={image} alt={slot.title} className="h-full w-full object-contain" />
        ) : change.remove ? (
          'Will be removed when you save'
        ) : (
          'Click to choose an image'
        )}
      </button>

      <div className="mt-2 flex min-h-8 flex-wrap items-center gap-2 text-xs">
        {change.file ? (
          <span className="truncate text-slate-600" title={change.file.name}>
            {change.file.name} · uploads when you save
          </span>
        ) : showExisting ? (
          <a
            href={`${existing.downloadUrl}?inline=true`}
            target="_blank"
            rel="noreferrer"
            className="truncate text-brand-700 hover:underline"
            title={`${existing.fileName} (uploaded as ${existing.originalFileName})`}
          >
            {existing.fileName}
          </a>
        ) : (
          <span className="text-slate-400">Not uploaded</span>
        )}
        <span className="ml-auto flex gap-1">
          <Button variant="secondary" className="px-2 py-1 text-xs" onClick={() => input.current?.click()}>
            {change.file || showExisting ? 'Replace' : 'Choose'}
          </Button>
          {change.file && (
            <Button variant="ghost" className="px-2 py-1 text-xs" onClick={() => onChange({ file: null, remove: change.remove, problem: null })}>
              Clear
            </Button>
          )}
          {showExisting && can('remove') && (
            <Button variant="ghost" className="px-2 py-1 text-xs text-red-600" onClick={() => onChange({ file: null, remove: true, problem: null })}>
              Remove
            </Button>
          )}
          {change.remove && !change.file && (
            <Button variant="ghost" className="px-2 py-1 text-xs" onClick={() => onChange({ file: null, remove: false, problem: null })}>
              Undo
            </Button>
          )}
        </span>
      </div>
      {change.problem && <p className="mt-1 text-xs text-red-600">{change.problem}</p>}

      <input
        ref={input}
        type="file"
        accept="image/jpeg,image/png,.jpg,.jpeg,.png"
        className="hidden"
        onChange={(e) => onPick(e.target.files?.[0])}
      />
    </section>
  )
}
