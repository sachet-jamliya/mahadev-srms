import { useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { Button, Card, ErrorBanner, Field, Input, Select, Spinner, Textarea } from '../../components/ui'
import { fieldErrorsOf } from '../../lib/errors'
import { blankToNull } from '../../lib/format'
import { DEFAULT_STATE } from '../../lib/indiaLocations'
import { AddressFields } from '../customers/AddressFields'
import type { AddressForm } from '../customers/addressForm'
import { NO_KYC_CHANGE, type KycChange } from '../customers/kyc'
import { KycPhotoField } from '../customers/KycPhotoField'
import { RELATION_LABELS, type RelationType } from '../customers/types'
import { useDeleteEmployeeDocument, useEmployee, useEmployeeDocuments, useSaveEmployee, useUploadEmployeeDocument } from './api'
import { EMPLOYEE_KYC_SLOTS } from './employeeHelpers'
import { DESIGNATIONS, type Designation, type Employee, type EmployeeDocumentType, type EmployeeInput, type Gender } from './types'

interface Form {
  fullName: string
  relationType: RelationType
  relativeName: string
  gender: Gender | ''
  dateOfBirth: string
  primaryMobile: string
  alternateMobile: string
  email: string
  emergencyContactName: string
  emergencyContactMobile: string
  designation: Designation
  joiningDate: string
  monthlySalary: string
  remarks: string
}

const today = () => new Date().toLocaleDateString('en-CA')

function toForm(e?: Employee): Form {
  return {
    fullName: e?.fullName ?? '',
    relationType: e?.relationType ?? 'FATHER',
    relativeName: e?.relativeName ?? '',
    gender: e?.gender ?? '',
    dateOfBirth: e?.dateOfBirth ?? '',
    primaryMobile: e?.primaryMobile ?? '',
    alternateMobile: e?.alternateMobile ?? '',
    email: e?.email ?? '',
    emergencyContactName: e?.emergencyContactName ?? '',
    emergencyContactMobile: e?.emergencyContactMobile ?? '',
    designation: e?.designation ?? 'SALES_EXECUTIVE',
    joiningDate: e?.joiningDate ?? today(),
    monthlySalary: e?.monthlySalary == null ? '' : String(e.monthlySalary),
    remarks: e?.remarks ?? '',
  }
}

function toAddress(e?: Employee): AddressForm {
  return {
    addressType: 'HOME',
    line1: e?.addressLine1 ?? '',
    line2: e?.addressLine2 ?? '',
    landmark: '',
    city: e?.city ?? '',
    state: e?.state ?? DEFAULT_STATE,
    pinCode: e?.pinCode ?? '',
  }
}

function toInput(f: Form, a: AddressForm): EmployeeInput {
  const hasAddress = [a.line1, a.line2, a.city, a.pinCode].some((v) => v.trim() !== '')
  return {
    fullName: f.fullName.trim(),
    relationType: blankToNull(f.relativeName) ? f.relationType : null,
    relativeName: blankToNull(f.relativeName),
    gender: f.gender || null,
    dateOfBirth: blankToNull(f.dateOfBirth),
    primaryMobile: f.primaryMobile.trim(),
    alternateMobile: blankToNull(f.alternateMobile),
    email: blankToNull(f.email),
    addressLine1: blankToNull(a.line1),
    addressLine2: blankToNull(a.line2),
    city: blankToNull(a.city),
    // The state dropdown always has a value; keep it only when some address was entered.
    state: hasAddress ? blankToNull(a.state) : null,
    pinCode: blankToNull(a.pinCode),
    emergencyContactName: blankToNull(f.emergencyContactName),
    emergencyContactMobile: blankToNull(f.emergencyContactMobile),
    designation: f.designation,
    joiningDate: f.joiningDate,
    monthlySalary: f.monthlySalary.trim() === '' ? null : Number(f.monthlySalary),
    remarks: blankToNull(f.remarks),
  }
}

/** Route wrapper: loads the employee when editing, then renders the form. */
export function EmployeeFormPage() {
  const { employeeId } = useParams()
  if (!employeeId) return <EmployeeForm />
  return <EditEmployee id={Number(employeeId)} />
}

function EditEmployee({ id }: { id: number }) {
  const { data, error, isPending } = useEmployee(id)
  if (isPending) return <Spinner />
  if (error) return <ErrorBanner error={error} />
  return <EmployeeForm employee={data} />
}

function EmployeeForm({ employee }: { employee?: Employee }) {
  const navigate = useNavigate()
  const [form, setForm] = useState<Form>(() => toForm(employee))
  const [address, setAddress] = useState<AddressForm>(() => toAddress(employee))
  const save = useSaveEmployee(employee?.id)
  const documents = useEmployeeDocuments(employee?.id ?? 0)
  const upload = useUploadEmployeeDocument()
  const remove = useDeleteEmployeeDocument()
  const [kyc, setKyc] = useState<Record<EmployeeDocumentType, KycChange>>({
    PHOTO: NO_KYC_CHANGE,
    AADHAAR_FRONT: NO_KYC_CHANGE,
    AADHAAR_BACK: NO_KYC_CHANGE,
    PAN_FRONT: NO_KYC_CHANGE,
  })
  const saving = save.isPending || upload.isPending || remove.isPending
  const errors = fieldErrorsOf(save.error)
  const addressErrors = {
    line1: errors.addressLine1,
    line2: errors.addressLine2,
    city: errors.city,
    state: errors.state,
    pinCode: errors.pinCode,
  } as Record<string, string>
  const set = (key: keyof Form) => (e: { target: { value: string } }) => setForm({ ...form, [key]: e.target.value })
  const backTo = employee ? `/employees/${employee.id}` : '/employees'

  /** After saving: upload chosen images and remove cleared ones, then open the employee. */
  async function saveImagesAndOpen(employeeId: number) {
    const failed: string[] = []
    for (const slot of EMPLOYEE_KYC_SLOTS) {
      const change = kyc[slot.type]
      const existing = documents.data?.find((d) => d.documentType === slot.type)
      try {
        if (change.file) await upload.mutateAsync({ employeeId, documentType: slot.type, file: change.file })
        else if (change.remove && existing) await remove.mutateAsync({ employeeId, documentId: existing.id })
      } catch (err) {
        failed.push(`${slot.title} (${err instanceof Error ? err.message : 'failed'})`)
      }
    }
    const notice = failed.length
      ? `The employee was saved, but these images could not be saved: ${failed.join('; ')}. Edit the employee to try again.`
      : undefined
    navigate(`/employees/${employeeId}`, { state: notice ? { notice } : undefined })
  }

  function onSubmit(e: FormEvent) {
    e.preventDefault()
    if (EMPLOYEE_KYC_SLOTS.some((s) => kyc[s.type].problem)) return
    save.mutate(toInput(form, address), { onSuccess: (saved) => saveImagesAndOpen(saved.id) })
  }

  return (
    <form onSubmit={onSubmit} className="mx-auto max-w-3xl space-y-5" noValidate>
      <div>
        <Link to={backTo} className="text-sm text-slate-500 hover:text-slate-700">
          ← Back
        </Link>
        <h1 className="mt-1 text-xl font-semibold">{employee ? `Edit ${employee.fullName}` : 'New employee'}</h1>
      </div>

      <ErrorBanner error={save.error} />

      <Card title="Personal details">
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Full name" required error={errors.fullName} className="sm:col-span-2">
            <Input value={form.fullName} onChange={set('fullName')} autoFocus aria-invalid={!!errors.fullName} />
          </Field>
          <Field label="Relation" error={errors.relationType} hint={RELATION_LABELS[form.relationType].short}>
            <Select value={form.relationType} onChange={set('relationType')}>
              {Object.entries(RELATION_LABELS).map(([value, label]) => (
                <option key={value} value={value}>
                  {label.option}
                </option>
              ))}
            </Select>
          </Field>
          <Field label={RELATION_LABELS[form.relationType].name} error={errors.relativeName} hint="Printed on the letters">
            <Input value={form.relativeName} onChange={set('relativeName')} aria-invalid={!!errors.relativeName} />
          </Field>
          <Field label="Gender" error={errors.gender}>
            <Select value={form.gender} onChange={set('gender')}>
              <option value="">—</option>
              <option value="MALE">Male</option>
              <option value="FEMALE">Female</option>
              <option value="OTHER">Other</option>
            </Select>
          </Field>
          <Field label="Date of birth" error={errors.dateOfBirth}>
            <Input type="date" value={form.dateOfBirth} onChange={set('dateOfBirth')} max={today()} aria-invalid={!!errors.dateOfBirth} />
          </Field>
          <Field label="Mobile" required error={errors.primaryMobile} hint="10 digits, starting with 6–9">
            <Input value={form.primaryMobile} onChange={set('primaryMobile')} inputMode="tel" maxLength={10} aria-invalid={!!errors.primaryMobile} />
          </Field>
          <Field label="Alternate mobile" error={errors.alternateMobile}>
            <Input value={form.alternateMobile} onChange={set('alternateMobile')} inputMode="tel" maxLength={10} aria-invalid={!!errors.alternateMobile} />
          </Field>
          <Field label="Email" error={errors.email} className="sm:col-span-2">
            <Input type="email" value={form.email} onChange={set('email')} aria-invalid={!!errors.email} />
          </Field>
        </div>
      </Card>

      <Card title="Job">
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Designation" required error={errors.designation}>
            <Select value={form.designation} onChange={set('designation')}>
              {DESIGNATIONS.map((d) => (
                <option key={d.value} value={d.value}>
                  {d.label}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Joining date" required error={errors.joiningDate}>
            <Input type="date" value={form.joiningDate} onChange={set('joiningDate')} aria-invalid={!!errors.joiningDate} />
          </Field>
          <Field label="Monthly salary (₹)" error={errors.monthlySalary} hint="Optional; printed on the joining letter">
            <Input type="number" min={0} step="1" value={form.monthlySalary} onChange={set('monthlySalary')} aria-invalid={!!errors.monthlySalary} />
          </Field>
          <Field label="Remarks" error={errors.remarks} className="sm:col-span-2">
            <Textarea rows={2} value={form.remarks} onChange={set('remarks')} maxLength={500} />
          </Field>
        </div>
      </Card>

      <Card title="Address (optional)">
        <AddressFields value={address} onChange={setAddress} errors={addressErrors} simple />
      </Card>

      <Card title="Emergency contact (optional)">
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Name" error={errors.emergencyContactName}>
            <Input value={form.emergencyContactName} onChange={set('emergencyContactName')} />
          </Field>
          <Field label="Mobile" error={errors.emergencyContactMobile}>
            <Input value={form.emergencyContactMobile} onChange={set('emergencyContactMobile')} inputMode="tel" maxLength={10} aria-invalid={!!errors.emergencyContactMobile} />
          </Field>
        </div>
      </Card>

      <Card title="Photo and KYC (optional)">
        <p className="mb-3 text-sm text-slate-500">JPEG, JPG or PNG, up to 5 MB each.</p>
        <div className="grid gap-4 sm:grid-cols-2">
          {EMPLOYEE_KYC_SLOTS.map((slot) => (
            <KycPhotoField
              key={slot.type}
              slot={slot}
              existing={documents.data?.find((d) => d.documentType === slot.type)}
              change={kyc[slot.type]}
              onChange={(change) => setKyc({ ...kyc, [slot.type]: change })}
            />
          ))}
        </div>
      </Card>

      <div className="flex justify-end gap-2">
        <Button variant="secondary" onClick={() => navigate(backTo)}>
          Cancel
        </Button>
        <Button type="submit" disabled={saving}>
          {saving ? 'Saving…' : employee ? 'Save changes' : 'Add employee'}
        </Button>
      </div>
    </form>
  )
}
