import { useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { Button, Card, ErrorBanner, Field, Input, Select, Spinner } from '../../components/ui'
import { fieldErrorsOf } from '../../lib/errors'
import { blankToNull } from '../../lib/format'
import { AddressFields } from './AddressFields'
import { EMPTY_ADDRESS, type AddressForm } from './addressForm'
import { useCreateCustomer, useCustomer, useCustomerDocuments, useDeleteDocument, useUpdateCustomer, useUploadDocument } from './api'
import { KYC_SLOTS, NO_KYC_CHANGE, type KycChange } from './kyc'
import { KycPhotoField } from './KycPhotoField'
import { RELATION_LABELS, type Customer, type CustomerProfileInput, type CustomerType, type KycDocumentType, type RelationType } from './types'

interface ProfileForm {
  fullName: string
  primaryMobile: string
  alternateMobile: string
  relationType: RelationType
  relativeName: string
  email: string
  dateOfBirth: string
  customerType: CustomerType
  businessName: string
  gstin: string
  customerSince: string
}

const today = () => new Date().toLocaleDateString('en-CA') // yyyy-mm-dd in local time

function toForm(c?: Customer): ProfileForm {
  return {
    fullName: c?.fullName ?? '',
    primaryMobile: c?.primaryMobile ?? '',
    alternateMobile: c?.alternateMobile ?? '',
    relationType: c?.relationType ?? 'FATHER',
    relativeName: c?.relativeName ?? '',
    email: c?.email ?? '',
    dateOfBirth: c?.dateOfBirth ?? '',
    customerType: c?.customerType ?? 'INDIVIDUAL',
    businessName: c?.businessName ?? '',
    gstin: c?.gstin ?? '',
    customerSince: c?.customerSince ?? today(),
  }
}

function toInput(f: ProfileForm): CustomerProfileInput {
  const business = f.customerType === 'BUSINESS'
  return {
    fullName: f.fullName.trim(),
    primaryMobile: f.primaryMobile.trim(),
    alternateMobile: blankToNull(f.alternateMobile),
    relationType: blankToNull(f.relativeName) ? f.relationType : null,
    relativeName: blankToNull(f.relativeName),
    email: blankToNull(f.email),
    dateOfBirth: blankToNull(f.dateOfBirth),
    customerType: f.customerType,
    businessName: business ? blankToNull(f.businessName) : null,
    gstin: business ? blankToNull(f.gstin)?.toUpperCase() ?? null : null,
    customerSince: blankToNull(f.customerSince),
  }
}

/** Route wrapper: loads the customer when editing, then renders the form. */
export function CustomerFormPage() {
  const { customerId } = useParams()
  const id = customerId ? Number(customerId) : undefined
  if (id === undefined) return <CustomerForm />
  return <EditCustomer id={id} />
}

function EditCustomer({ id }: { id: number }) {
  const { data, error, isPending } = useCustomer(id)
  if (isPending) return <Spinner />
  if (error) return <ErrorBanner error={error} />
  return <CustomerForm customer={data} />
}

function CustomerForm({ customer }: { customer?: Customer }) {
  const navigate = useNavigate()
  const isEdit = !!customer
  const [form, setForm] = useState<ProfileForm>(() => toForm(customer))
  const [withAddress, setWithAddress] = useState(true)
  const [address, setAddress] = useState<AddressForm>(EMPTY_ADDRESS)

  const create = useCreateCustomer()
  const update = useUpdateCustomer(customer?.id ?? 0)
  const mutation = isEdit ? update : create
  const documents = useCustomerDocuments(customer?.id ?? 0)
  const uploadDocument = useUploadDocument()
  const deleteDocument = useDeleteDocument()
  const [kyc, setKyc] = useState<Record<KycDocumentType, KycChange>>({
    AADHAAR_FRONT: NO_KYC_CHANGE,
    AADHAAR_BACK: NO_KYC_CHANGE,
    PAN_FRONT: NO_KYC_CHANGE,
  })
  const saving = mutation.isPending || uploadDocument.isPending || deleteDocument.isPending
  const errors = fieldErrorsOf(mutation.error)
  const addressErrors = Object.fromEntries(
    Object.entries(errors)
      .filter(([k]) => k.startsWith('address.'))
      .map(([k, v]) => [k.slice('address.'.length), v]),
  )

  const set = (key: keyof ProfileForm) => (e: { target: { value: string } }) => setForm({ ...form, [key]: e.target.value })

  /** After the customer is saved: upload chosen KYC photos and remove cleared ones, then open the customer. */
  async function saveKycAndOpen(customerId: number) {
    const failed: string[] = []
    for (const slot of KYC_SLOTS) {
      const change = kyc[slot.type]
      const existing = documents.data?.find((d) => d.documentType === slot.type)
      try {
        if (change.file) await uploadDocument.mutateAsync({ customerId, documentType: slot.type, file: change.file })
        else if (change.remove && existing) await deleteDocument.mutateAsync({ customerId, documentId: existing.id })
      } catch (err) {
        failed.push(`${slot.title} (${err instanceof Error ? err.message : 'failed'})`)
      }
    }
    const notice = failed.length
      ? `The customer was saved, but these photos could not be saved: ${failed.join('; ')}. Edit the customer to try again.`
      : undefined
    navigate(`/customers/${customerId}`, { state: notice ? { notice } : undefined })
  }

  function onSubmit(e: FormEvent) {
    e.preventDefault()
    if (KYC_SLOTS.some((s) => kyc[s.type].problem)) return
    const input = toInput(form)
    if (isEdit) {
      update.mutate(input, { onSuccess: (c) => saveKycAndOpen(c.id) })
    } else {
      const addressInput = withAddress
        ? {
            ...address,
            line1: address.line1.trim(),
            line2: blankToNull(address.line2),
            landmark: blankToNull(address.landmark),
            city: address.city.trim(),
            state: address.state.trim(),
            pinCode: address.pinCode.trim(),
          }
        : null
      create.mutate({ ...input, address: addressInput }, { onSuccess: (c) => saveKycAndOpen(c.id) })
    }
  }

  const backTo = isEdit ? `/customers/${customer.id}` : '/customers'

  return (
    <form onSubmit={onSubmit} className="mx-auto max-w-3xl space-y-5" noValidate>
      <div>
        <Link to={backTo} className="text-sm text-slate-500 hover:text-slate-700">
          ← Back
        </Link>
        <h1 className="mt-1 text-xl font-semibold">{isEdit ? `Edit ${customer.fullName}` : 'New customer'}</h1>
      </div>

      <ErrorBanner error={mutation.error} />

      <Card title="Profile">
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
          <Field label={RELATION_LABELS[form.relationType].name} error={errors.relativeName}>
            <Input value={form.relativeName} onChange={set('relativeName')} aria-invalid={!!errors.relativeName} />
          </Field>
          <Field label="Primary mobile" required error={errors.primaryMobile} hint="10 digits, starting with 6–9">
            <Input value={form.primaryMobile} onChange={set('primaryMobile')} inputMode="tel" maxLength={10} aria-invalid={!!errors.primaryMobile} />
          </Field>
          <Field label="Alternate mobile" error={errors.alternateMobile}>
            <Input value={form.alternateMobile} onChange={set('alternateMobile')} inputMode="tel" maxLength={10} aria-invalid={!!errors.alternateMobile} />
          </Field>
          <Field label="Email" error={errors.email}>
            <Input type="email" value={form.email} onChange={set('email')} aria-invalid={!!errors.email} />
          </Field>
          <Field label="Date of birth" error={errors.dateOfBirth}>
            <Input type="date" value={form.dateOfBirth} onChange={set('dateOfBirth')} max={today()} aria-invalid={!!errors.dateOfBirth} />
          </Field>
          <Field label="Customer type" error={errors.customerType}>
            <Select value={form.customerType} onChange={set('customerType')}>
              <option value="INDIVIDUAL">Individual</option>
              <option value="BUSINESS">Business</option>
            </Select>
          </Field>
          <Field label="Customer since" error={errors.customerSince}>
            <Input type="date" value={form.customerSince} onChange={set('customerSince')} max={today()} aria-invalid={!!errors.customerSince} />
          </Field>
          {form.customerType === 'BUSINESS' && (
            <>
              <Field label="Business name" required error={errors.businessName}>
                <Input value={form.businessName} onChange={set('businessName')} aria-invalid={!!errors.businessName} />
              </Field>
              <Field label="GSTIN" error={errors.gstin}>
                <Input value={form.gstin} onChange={set('gstin')} maxLength={15} className="uppercase" aria-invalid={!!errors.gstin} />
              </Field>
            </>
          )}
        </div>
      </Card>

      {!isEdit && (
        <Card
          title="Address"
          actions={
            <label className="flex items-center gap-2 text-sm text-slate-600">
              <input type="checkbox" checked={withAddress} onChange={(e) => setWithAddress(e.target.checked)} />
              Add address now
            </label>
          }
        >
          {withAddress ? (
            <AddressFields value={address} onChange={setAddress} errors={addressErrors} />
          ) : (
            <p className="text-sm text-slate-500">You can add addresses later from the customer page.</p>
          )}
        </Card>
      )}

      <Card title="KYC documents (optional)">
        <p className="mb-3 text-sm text-slate-500">Photos of the customer's cards. JPEG, JPG or PNG, up to 5 MB each.</p>
        <div className="grid gap-4 md:grid-cols-3">
          {KYC_SLOTS.map((slot) => (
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
          {saving ? 'Saving…' : isEdit ? 'Save changes' : 'Create customer'}
        </Button>
      </div>
    </form>
  )
}
