import { useEffect, useState, type FormEvent } from 'react'
import { X } from 'lucide-react'
import { apiSend } from '../api/client'
import type { Customer, PageResponse, RepairJob, Vehicle } from '../api/types'
import { ErrorState, LoadingState } from './PageStates'
import { useApi } from '../hooks/useApi'

export function CreateRepairJobPanel({
  onClose,
  onCreated,
}: {
  onClose: () => void
  onCreated: (jobId: number) => void
}) {
  const [customerId, setCustomerId] = useState('')
  const [vehicleId, setVehicleId] = useState('')
  const [reportedSymptoms, setReportedSymptoms] = useState('')
  const [error, setError] = useState<string>()
  const [busy, setBusy] = useState(false)
  const [retryToken, setRetryToken] = useState(0)
  const customerQuery = new URLSearchParams({ page: '0', size: '100', sort: 'fullName,asc' })
  const { data: customers, error: customersError, loading: customersLoading } =
    useApi<PageResponse<Customer>>(`/api/customers?${customerQuery.toString()}`, retryToken)
  const vehicleQuery = new URLSearchParams({ customerId, page: '0', size: '100' })
  const { data: vehicles, error: vehiclesError, loading: vehiclesLoading } =
    useApi<PageResponse<Vehicle>>(
      customerId ? `/api/vehicles?${vehicleQuery.toString()}` : null,
      retryToken,
    )

  useEffect(() => {
    const closeOnEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') onClose()
    }
    window.addEventListener('keydown', closeOnEscape)
    return () => window.removeEventListener('keydown', closeOnEscape)
  }, [onClose])

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setBusy(true)
    setError(undefined)
    try {
      const job = await apiSend<RepairJob>('/api/repair-jobs', 'POST', {
        customerId: Number(customerId),
        vehicleId: Number(vehicleId),
        reportedSymptoms,
      })
      onCreated(job.id)
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Could not open repair job.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="drawer-layer">
      <button aria-label="Close new repair job form" className="drawer-backdrop" onClick={onClose} type="button" />
      <aside aria-label="New repair job" aria-modal="true" className="detail-panel" role="dialog">
        <header className="detail-panel-header">
          <div>
            <span className="eyebrow">VEHICLE INTAKE</span>
            <h2>Open a repair job</h2>
          </div>
          <button aria-label="Close new repair job form" className="icon-button" onClick={onClose} type="button">
            <X size={19} />
          </button>
        </header>
        <div className="detail-panel-content">
          <p className="form-intro">Select the vehicle owner, then record what brought the vehicle into the shop.</p>
          {customersLoading && <LoadingState label="Loading customers" />}
          {customersError && (
            <ErrorState message={customersError} onRetry={() => setRetryToken((value) => value + 1)} />
          )}
          {!customersLoading && customers?.content.length === 0 && (
            <div className="inline-error" role="alert">Create a customer and vehicle before opening a repair job.</div>
          )}
          {customers && customers.totalElements > customers.size && (
            <div className="helper-note">Showing the first 100 customers. Search the directory to locate existing records.</div>
          )}
          {error && <div className="inline-error" role="alert">{error}</div>}

          {customers?.content.length ? (
            <form className="stacked-form new-job-form" onSubmit={submit}>
              <label>
                Customer
                <select
                  onChange={(event) => {
                    setCustomerId(event.target.value)
                    setVehicleId('')
                  }}
                  required
                  value={customerId}
                >
                  <option value="">Select a customer</option>
                  {customers.content.map((customer) => (
                    <option key={customer.id} value={customer.id}>{customer.fullName}</option>
                  ))}
                </select>
              </label>
              {customerId && vehiclesLoading && <LoadingState label="Loading customer vehicles" />}
              {customerId && vehiclesError && (
                <ErrorState message={vehiclesError} onRetry={() => setRetryToken((value) => value + 1)} />
              )}
              {customerId && !vehiclesLoading && !vehiclesError && vehicles?.content.length === 0 && (
                <div className="helper-note">This customer has no registered vehicles yet.</div>
              )}
              {customerId && !vehiclesLoading && !vehiclesError && vehicles?.content.length ? (
                <label>
                  Vehicle
                  <select
                    onChange={(event) => setVehicleId(event.target.value)}
                    required
                    value={vehicleId}
                  >
                    <option value="">Select a vehicle</option>
                    {vehicles.content.map((vehicle) => (
                      <option key={vehicle.id} value={vehicle.id}>
                        {vehicle.modelYear} {vehicle.make} {vehicle.model} · {vehicle.licensePlate}
                      </option>
                    ))}
                  </select>
                </label>
              ) : null}
              <label>
                Reported symptoms
                <textarea
                  maxLength={2000}
                  onChange={(event) => setReportedSymptoms(event.target.value)}
                  placeholder="Describe the issue reported by the customer"
                  required
                  rows={5}
                  value={reportedSymptoms}
                />
              </label>
              <button
                className="button button-primary"
                disabled={busy || !vehicleId || vehiclesLoading || Boolean(vehiclesError)}
                type="submit"
              >
                {busy ? 'Opening job…' : 'Open repair job'}
              </button>
            </form>
          ) : null}
        </div>
      </aside>
    </div>
  )
}
