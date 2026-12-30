import { useEffect, useState, type FormEvent, type ReactNode } from 'react'
import { ArrowRight, Check, Clock3, Plus, Send, X } from 'lucide-react'
import { apiSend } from '../api/client'
import type {
  Customer,
  Estimate,
  EstimateItemType,
  PageResponse,
  RepairJob,
  RepairJobStatus,
  Vehicle,
} from '../api/types'
import { NEXT_ACTION, STAFF_TRANSITIONS, STATUS_LABELS } from '../api/types'
import { formatDate } from '../utils/formatDate'
import { ErrorState, EmptyState, LoadingState } from './PageStates'
import { StatusBadge } from './StatusBadge'
import { useApi } from '../hooks/useApi'

function DetailPanel({
  title,
  onClose,
  children,
}: {
  title: string
  onClose: () => void
  children: ReactNode
}) {
  useEffect(() => {
    const closeOnEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') onClose()
    }
    window.addEventListener('keydown', closeOnEscape)
    return () => window.removeEventListener('keydown', closeOnEscape)
  }, [onClose])

  return (
    <>
      <button
        aria-label="Close details"
        className="drawer-backdrop"
        onClick={onClose}
        type="button"
      />
      <aside aria-label={title} aria-modal="true" className="detail-panel" role="dialog">
        <header className="detail-panel-header">
          <div>
            <span className="eyebrow">RECORD DETAILS</span>
            <h2>{title}</h2>
          </div>
          <button aria-label="Close details" className="icon-button" onClick={onClose} type="button">
            <X size={20} />
          </button>
        </header>
        <div className="detail-panel-content">{children}</div>
      </aside>
    </>
  )
}

export function CustomerDetailPanel({
  id,
  refreshToken,
  onClose,
  onOpenVehicle,
}: {
  id: number
  refreshToken: number
  onClose: () => void
  onOpenVehicle: (id: number) => void
}) {
  const [retryToken, setRetryToken] = useState(0)
  const { data: customer, error, loading } = useApi<Customer>(
    `/api/customers/${id}`,
    refreshToken + retryToken,
  )
  const vehicleQuery = new URLSearchParams({ customerId: String(id), page: '0', size: '100' })
  const { data: vehicles, error: vehicleError, loading: vehiclesLoading } = useApi<PageResponse<Vehicle>>(
    `/api/vehicles?${vehicleQuery.toString()}`,
    refreshToken + retryToken,
  )

  return (
    <DetailPanel title={customer?.fullName ?? `Customer #${id}`} onClose={onClose}>
      {loading && <LoadingState label="Loading customer" />}
      {!loading && error && (
        <ErrorState message={error} onRetry={() => setRetryToken((value) => value + 1)} />
      )}
      {!loading && customer && (
        <>
          <div className="detail-summary">
            <span className="detail-label">CUSTOMER ID</span>
            <strong>#{customer.id}</strong>
            <span className="detail-label">EMAIL</span>
            <span>{customer.email ?? 'Not provided'}</span>
            <span className="detail-label">PHONE</span>
            <span>{customer.phone ?? 'Not provided'}</span>
          </div>
          <section className="detail-section">
            <div className="detail-section-heading">
              <h3>Registered vehicles</h3>
              <span className="count-chip">{vehicles?.totalElements ?? 0}</span>
            </div>
            {vehiclesLoading && <LoadingState label="Loading registered vehicles" />}
            {!vehiclesLoading && vehicleError && (
              <ErrorState message={vehicleError} onRetry={() => setRetryToken((value) => value + 1)} />
            )}
            {!vehiclesLoading && !vehicleError && vehicles?.content.length
              ? vehicles.content.map((vehicle) => (
                <button
                  className="detail-link-row"
                  key={vehicle.id}
                  onClick={() => onOpenVehicle(vehicle.id)}
                  type="button"
                >
                  <span>
                    <strong>{vehicle.modelYear} {vehicle.make} {vehicle.model}</strong>
                    <small>{vehicle.licensePlate} · {vehicle.plateRegion}</small>
                  </span>
                  <ArrowRight size={17} />
                </button>
              ))
              : !vehiclesLoading && !vehicleError && (
                <EmptyState title="No vehicles registered" detail="Vehicles linked to this customer will appear here." />
              )}
          </section>
        </>
      )}
    </DetailPanel>
  )
}

export function VehicleDetailPanel({
  id,
  refreshToken,
  onClose,
  onOpenJob,
}: {
  id: number
  refreshToken: number
  onClose: () => void
  onOpenJob: (id: number) => void
}) {
  const [retryToken, setRetryToken] = useState(0)
  const { data: vehicle, error, loading } = useApi<Vehicle>(
    `/api/vehicles/${id}`,
    refreshToken + retryToken,
  )
  const jobQuery = new URLSearchParams({ vehicleId: String(id), page: '0', size: '20' })
  const { data: jobs, error: jobsError, loading: jobsLoading } = useApi<PageResponse<RepairJob>>(
    `/api/repair-jobs?${jobQuery.toString()}`,
    refreshToken + retryToken,
  )

  return (
    <DetailPanel title={vehicle ? `${vehicle.make} ${vehicle.model}` : `Vehicle #${id}`} onClose={onClose}>
      {loading && <LoadingState label="Loading vehicle" />}
      {!loading && error && (
        <ErrorState message={error} onRetry={() => setRetryToken((value) => value + 1)} />
      )}
      {!loading && vehicle && (
        <>
          <div className="detail-summary">
            <span className="detail-label">OWNER</span>
            <strong>{vehicle.customerName}</strong>
            <span className="detail-label">REGISTRATION</span>
            <strong>{vehicle.licensePlate} · {vehicle.plateRegion}</strong>
            <span className="detail-label">VIN</span>
            <span>{vehicle.vin ?? 'Not recorded'}</span>
            <span className="detail-label">MODEL YEAR</span>
            <span>{vehicle.modelYear ?? 'Not recorded'}</span>
          </div>
          <section className="detail-section">
            <div className="detail-section-heading">
              <h3>Repair history</h3>
              <span className="count-chip">{jobs?.totalElements ?? 0}</span>
            </div>
            {jobsLoading && <LoadingState label="Loading repair history" />}
            {!jobsLoading && jobsError && (
              <ErrorState message={jobsError} onRetry={() => setRetryToken((value) => value + 1)} />
            )}
            {!jobsLoading && !jobsError && jobs?.content.length
              ? jobs.content.map((job) => (
                <button
                  className="detail-link-row"
                  key={job.id}
                  onClick={() => onOpenJob(job.id)}
                  type="button"
                >
                  <span>
                    <strong>Job #{String(job.id).padStart(4, '0')}</strong>
                    <small>{job.reportedSymptoms}</small>
                  </span>
                  <StatusBadge status={job.status} />
                </button>
              ))
              : !jobsLoading && !jobsError && (
                <EmptyState title="No repair history" detail="Repair jobs for this vehicle will appear here." />
              )}
          </section>
        </>
      )}
    </DetailPanel>
  )
}

interface EstimateDraftLine {
  type: EstimateItemType
  description: string
  quantity: string
  unitPrice: string
}

const blankLabor: EstimateDraftLine = {
  type: 'LABOR',
  description: '',
  quantity: '1',
  unitPrice: '',
}

export function RepairJobDetailPanel({
  canManageEstimates,
  id,
  refreshToken,
  onClose,
  onChanged,
}: {
  canManageEstimates: boolean
  id: number
  refreshToken: number
  onClose: () => void
  onChanged: () => void
}) {
  const { data: job, error, loading } = useApi<RepairJob>(`/api/repair-jobs/${id}`, refreshToken)
  const { data: estimates, error: estimateError, loading: estimatesLoading } = useApi<Estimate[]>(
    job ? `/api/repair-jobs/${id}/estimates` : null,
    refreshToken,
  )
  const [reportedSymptoms, setReportedSymptoms] = useState('')
  const [diagnostics, setDiagnostics] = useState('')
  const [draftLines, setDraftLines] = useState<EstimateDraftLine[]>([{ ...blankLabor }])
  const [actionError, setActionError] = useState<string>()
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    if (!job) return
    setReportedSymptoms(job.reportedSymptoms)
    setDiagnostics(job.diagnostics ?? '')
  }, [job])

  const runAction = async (action: () => Promise<unknown>) => {
    setBusy(true)
    setActionError(undefined)
    try {
      await action()
      onChanged()
    } catch (requestError) {
      setActionError(requestError instanceof Error ? requestError.message : 'The update failed.')
    } finally {
      setBusy(false)
    }
  }

  const latestEstimate = estimates?.[estimates.length - 1]
  const canEditNotes = job?.status === 'INTAKE' || job?.status === 'DIAGNOSING'
  const canCreateEstimate = canManageEstimates
    && estimates !== undefined
    && (job?.status === 'DIAGNOSING' || job?.status === 'AWAITING_APPROVAL')
    && latestEstimate?.status !== 'DRAFT'
    && latestEstimate?.status !== 'APPROVED'

  const saveNotes = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    void runAction(() => apiSend(
      `/api/repair-jobs/${id}/notes`,
      'PUT',
      { reportedSymptoms, diagnostics: diagnostics || null },
    ))
  }

  const createEstimate = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    void runAction(() => apiSend(`/api/repair-jobs/${id}/estimates`, 'POST', {
      items: draftLines.map((line) => ({
        ...line,
        quantity: Number(line.quantity),
        unitPrice: Number(line.unitPrice),
      })),
    }))
  }

  const transition = (status: RepairJobStatus) => {
    void runAction(() => apiSend(`/api/repair-jobs/${id}/status`, 'PATCH', { status }))
  }

  const decideEstimate = (estimateId: number, decision: 'APPROVE' | 'DECLINE') => {
    void runAction(() => apiSend(
      `/api/repair-jobs/${id}/estimates/${estimateId}/decision`,
      'POST',
      { decision },
    ))
  }

  return (
    <DetailPanel title={`Job #${String(id).padStart(4, '0')}`} onClose={onClose}>
      {loading && <LoadingState label="Loading repair job" />}
      {!loading && error && <ErrorState message={error} onRetry={onChanged} />}
      {!loading && job && (
        <div className="job-detail-stack">
          <div className="job-detail-hero">
            <div>
              <span className="detail-label">VEHICLE</span>
              <h3>{job.modelYear} {job.vehicleMake} {job.vehicleModel}</h3>
              <span className="license-plate">{job.licensePlate}</span>
              <span className="job-owner"> · {job.customerName}</span>
            </div>
            <StatusBadge status={job.status} />
          </div>

          <div className="next-action-card">
            <Clock3 size={18} aria-hidden="true" />
            <span><small>NEXT ACTION</small><strong>{NEXT_ACTION[job.status]}</strong></span>
          </div>

          {actionError && <div className="inline-error" role="alert">{actionError}</div>}

          <section className="detail-section">
            <div className="detail-section-heading"><h3>Repair notes</h3></div>
            {canEditNotes
              ? (
                <form className="stacked-form" onSubmit={saveNotes}>
                  <label>
                    Reported symptoms
                    <textarea
                      maxLength={2000}
                      onChange={(event) => setReportedSymptoms(event.target.value)}
                      required
                      rows={3}
                      value={reportedSymptoms}
                    />
                  </label>
                  <label>
                    Diagnostics
                    <textarea
                      maxLength={5000}
                      onChange={(event) => setDiagnostics(event.target.value)}
                      placeholder="Add findings from inspection"
                      rows={3}
                      value={diagnostics}
                    />
                  </label>
                  <button className="button button-secondary" disabled={busy} type="submit">
                    Save notes
                  </button>
                </form>
              )
              : (
                <div className="note-block">
                  <span className="detail-label">REPORTED SYMPTOMS</span>
                  <p>{job.reportedSymptoms}</p>
                  <span className="detail-label">DIAGNOSTICS</span>
                  <p>{job.diagnostics || 'No diagnostic notes recorded.'}</p>
                </div>
              )}
          </section>

          {STAFF_TRANSITIONS[job.status].length > 0 && (
            <section className="detail-section">
              <div className="detail-section-heading"><h3>Job actions</h3></div>
              <div className="action-button-row">
                {STAFF_TRANSITIONS[job.status].map((status) => (
                  <button
                    className={status === 'CANCELLED' ? 'button button-danger' : 'button button-primary'}
                    disabled={busy}
                    key={status}
                    onClick={() => transition(status)}
                    type="button"
                  >
                    {status === 'CANCELLED' ? 'Cancel job' : STATUS_LABELS[status]}
                  </button>
                ))}
              </div>
            </section>
          )}

          <section className="detail-section">
            <div className="detail-section-heading">
              <h3>Estimate history</h3>
              <span className="count-chip">{estimates?.length ?? 0}</span>
            </div>
            {estimateError && (
              <ErrorState message={estimateError} onRetry={onChanged} />
            )}
            {estimatesLoading && <LoadingState label="Loading estimate history" />}
            {!estimatesLoading && !estimateError && estimates?.length
              ? estimates.map((estimate, index) => (
                <article className="estimate-card" key={estimate.id}>
                  <div className="estimate-heading">
                    <div><strong>Estimate v{estimate.version}</strong><small>{formatDate(estimate.createdAt)}</small></div>
                    <span className={`estimate-status estimate-${estimate.status.toLowerCase()}`}>
                      {estimate.status.toLowerCase()}
                    </span>
                  </div>
                  <div className="estimate-items">
                    {estimate.items.map((item, itemIndex) => (
                      <div className="estimate-line" key={`${estimate.id}-${itemIndex}`}>
                        <span>{item.description}<small>{item.type === 'LABOR' ? 'Labor' : 'Part'} · {item.quantity} × {formatMoney(item.unitPrice)}</small></span>
                        <strong>{formatMoney(item.lineTotal)}</strong>
                      </div>
                    ))}
                  </div>
                  <div className="estimate-total"><span>Estimate total</span><strong>{formatMoney(estimate.total)}</strong></div>
                  {canManageEstimates && index === estimates.length - 1 && estimate.status === 'DRAFT' && (
                    <button
                      className="button button-secondary estimate-action"
                      disabled={busy}
                      onClick={() => void runAction(() => apiSend(
                        `/api/repair-jobs/${id}/estimates/${estimate.id}/send`,
                        'POST',
                      ))}
                      type="button"
                    >
                      <Send size={15} /> Send for approval
                    </button>
                  )}
                  {canManageEstimates && index === estimates.length - 1 && estimate.status === 'SENT' && (
                    <div className="action-button-row estimate-action">
                      <button
                        className="button button-primary"
                        disabled={busy}
                        onClick={() => decideEstimate(estimate.id, 'APPROVE')}
                        type="button"
                      >
                        <Check size={15} /> Approve
                      </button>
                      <button
                        className="button button-secondary"
                        disabled={busy}
                        onClick={() => decideEstimate(estimate.id, 'DECLINE')}
                        type="button"
                      >
                        <X size={15} /> Decline
                      </button>
                    </div>
                  )}
                </article>
              ))
              : !estimatesLoading && !estimateError && (
                <EmptyState title="No estimate yet" detail="Create an estimate after diagnosis." />
              )}
          </section>

          {canCreateEstimate && (
            <section className="detail-section">
              <div className="detail-section-heading"><h3>Prepare estimate</h3></div>
              <form className="stacked-form estimate-form" onSubmit={createEstimate}>
                {draftLines.map((line, index) => (
                  <div className="estimate-draft-line" key={index}>
                    <label>
                      Type
                      <select
                        onChange={(event) => updateDraftLine(index, 'type', event.target.value as EstimateItemType, draftLines, setDraftLines)}
                        value={line.type}
                      >
                        <option value="LABOR">Labor</option>
                        <option value="PART">Part</option>
                      </select>
                    </label>
                    <label className="estimate-description">
                      Description
                      <input
                        maxLength={200}
                        onChange={(event) => updateDraftLine(index, 'description', event.target.value, draftLines, setDraftLines)}
                        required
                        value={line.description}
                      />
                    </label>
                    <label>
                      Quantity
                      <input
                        min="0.01"
                        onChange={(event) => updateDraftLine(index, 'quantity', event.target.value, draftLines, setDraftLines)}
                        required
                        step="0.01"
                        type="number"
                        value={line.quantity}
                      />
                    </label>
                    <label>
                      Unit price
                      <input
                        min="0"
                        onChange={(event) => updateDraftLine(index, 'unitPrice', event.target.value, draftLines, setDraftLines)}
                        required
                        step="0.01"
                        type="number"
                        value={line.unitPrice}
                      />
                    </label>
                  </div>
                ))}
                <button
                  className="button button-secondary add-line-button"
                  onClick={() => setDraftLines((lines) => [...lines, { ...blankLabor, type: 'PART' }])}
                  type="button"
                >
                  <Plus size={15} /> Add line item
                </button>
                <button className="button button-primary" disabled={busy} type="submit">
                  Create estimate
                </button>
              </form>
            </section>
          )}
        </div>
      )}
    </DetailPanel>
  )
}

function updateDraftLine(
  index: number,
  field: keyof EstimateDraftLine,
  value: string,
  lines: EstimateDraftLine[],
  setLines: (lines: EstimateDraftLine[]) => void,
) {
  setLines(lines.map((line, lineIndex) => lineIndex === index ? { ...line, [field]: value } : line))
}

function formatMoney(value: number): string {
  return new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' }).format(value)
}
