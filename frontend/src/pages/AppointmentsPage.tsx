import { useState, type FormEvent } from 'react'
import { CalendarDays, Check, Plus, X } from 'lucide-react'
import { apiSend } from '../api/client'
import type { Appointment, AppointmentStatus, Customer, PageResponse, Vehicle } from '../api/types'
import { EmptyState, ErrorState, LoadingState } from '../components/PageStates'
import { useApi } from '../hooks/useApi'
import { formatDate } from '../utils/formatDate'

function localDateTimeValue(daysFromNow: number) {
  const value = new Date()
  value.setDate(value.getDate() + daysFromNow)
  value.setHours(10, 0, 0, 0)
  const offset = value.getTimezoneOffset() * 60_000
  return new Date(value.getTime() - offset).toISOString().slice(0, 16)
}

function localDateValue(value: Date) {
  const year = value.getFullYear()
  const month = String(value.getMonth() + 1).padStart(2, '0')
  const day = String(value.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

function formatAppointmentTime(value: string) {
  return new Intl.DateTimeFormat('en-US', {
    weekday: 'short',
    month: 'short',
    day: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
  }).format(new Date(value))
}

const STATUS_LABELS: Record<AppointmentStatus, string> = {
  BOOKED: 'Booked',
  CHECKED_IN: 'Checked in',
  CANCELLED: 'Cancelled',
  NO_SHOW: 'No show',
}

export function AppointmentsPage({
  canManage,
  onOpenJob,
  refreshToken,
}: {
  canManage: boolean
  onOpenJob: (id: number) => void
  refreshToken: number
}) {
  const [customerId, setCustomerId] = useState('')
  const [vehicleId, setVehicleId] = useState('')
  const [scheduledAt, setScheduledAt] = useState(() => localDateTimeValue(1))
  const [concern, setConcern] = useState('')
  const [retryToken, setRetryToken] = useState(0)
  const [actionError, setActionError] = useState<string>()
  const [busyId, setBusyId] = useState<number>()
  const [submitting, setSubmitting] = useState(false)

  const customers = useApi<PageResponse<Customer>>(
    '/api/customers?page=0&size=100',
    refreshToken + retryToken,
  )
  const vehiclePath = customerId
    ? `/api/vehicles?customerId=${customerId}&page=0&size=100`
    : null
  const vehicles = useApi<PageResponse<Vehicle>>(vehiclePath, refreshToken + retryToken)
  const [from, setFrom] = useState(() => localDateValue(new Date()))
  const [to, setTo] = useState(() => {
    const end = new Date()
    end.setDate(end.getDate() + 7)
    return localDateValue(end)
  })
  const fromInstant = new Date(`${from}T00:00:00`).toISOString()
  const toInstant = new Date(`${to}T23:59:59.999`).toISOString()
  const appointments = useApi<PageResponse<Appointment>>(
    `/api/appointments?from=${encodeURIComponent(fromInstant)}&to=${encodeURIComponent(toInstant)}&page=0&size=100`,
    refreshToken + retryToken,
  )

  const createAppointment = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setSubmitting(true)
    setActionError(undefined)
    try {
      await apiSend('/api/appointments', 'POST', {
        customerId: Number(customerId),
        vehicleId: Number(vehicleId),
        scheduledAt: new Date(scheduledAt).toISOString(),
        concern,
      })
      setConcern('')
      setVehicleId('')
      setFrom(localDateValue(new Date()))
      const nextWeek = new Date()
      nextWeek.setDate(nextWeek.getDate() + 7)
      setTo(localDateValue(nextWeek))
      setRetryToken((value) => value + 1)
    } catch (error) {
      setActionError(error instanceof Error ? error.message : 'The appointment could not be saved.')
    } finally {
      setSubmitting(false)
    }
  }

  const changeStatus = async (appointment: Appointment, status: AppointmentStatus) => {
    setBusyId(appointment.id)
    setActionError(undefined)
    try {
      const updated = await apiSend<Appointment>(
        `/api/appointments/${appointment.id}/status`,
        'PATCH',
        { status },
      )
      setRetryToken((value) => value + 1)
      if (updated.repairJobId) onOpenJob(updated.repairJobId)
    } catch (error) {
      setActionError(error instanceof Error ? error.message : 'The appointment could not be updated.')
    } finally {
      setBusyId(undefined)
    }
  }

  return (
    <div className="page-stack">
      <div className="page-heading">
        <div>
          <span className="eyebrow">WORKSHOP</span>
          <h1>Appointments</h1>
          <p>Plan vehicle drop-offs and turn check-ins into repair jobs.</p>
        </div>
        <div className="appointments-range">
          <label>
            From
            <input
              aria-label="Appointment range start"
              onChange={(event) => {
                if (event.target.value) setFrom(event.target.value)
              }}
              required
              type="date"
              value={from}
            />
          </label>
          <label>
            To
            <input
              aria-label="Appointment range end"
              onChange={(event) => {
                if (event.target.value) setTo(event.target.value)
              }}
              required
              type="date"
              value={to}
            />
          </label>
        </div>
      </div>

      {actionError && <div className="inline-error" role="alert">{actionError}</div>}

      {canManage && (
        <section className="content-card appointment-form-card">
          <div className="card-heading">
            <span className="card-icon"><CalendarDays size={17} /></span>
            <div><h2>Schedule a drop-off</h2><p>Choose a customer, vehicle, time, and reported concern.</p></div>
          </div>
          <form className="appointment-form" onSubmit={(event) => void createAppointment(event)}>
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
                <option value="">Select customer</option>
                {customers.data?.content.map((customer) => (
                  <option key={customer.id} value={customer.id}>{customer.fullName}</option>
                ))}
              </select>
            </label>
            <label>
              Vehicle
              <select
                disabled={!customerId || vehicles.loading}
                onChange={(event) => setVehicleId(event.target.value)}
                required
                value={vehicleId}
              >
                <option value="">Select vehicle</option>
                {vehicles.data?.content.map((vehicle) => (
                  <option key={vehicle.id} value={vehicle.id}>
                    {vehicle.modelYear} {vehicle.make} {vehicle.model} · {vehicle.licensePlate}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Drop-off time
              <input
                min={localDateTimeValue(0)}
                onChange={(event) => setScheduledAt(event.target.value)}
                required
                type="datetime-local"
                value={scheduledAt}
              />
            </label>
            <label className="appointment-concern">
              Reported concern
              <input
                maxLength={2000}
                onChange={(event) => setConcern(event.target.value)}
                placeholder="Describe the reason for the visit"
                required
                value={concern}
              />
            </label>
            <button className="button button-primary" disabled={submitting} type="submit">
              <Plus size={16} /> Schedule appointment
            </button>
          </form>
          {(customers.error || vehicles.error) && (
            <ErrorState
              message={customers.error ?? vehicles.error ?? 'Could not load customer records.'}
              onRetry={() => setRetryToken((value) => value + 1)}
            />
          )}
        </section>
      )}

      <section className="content-card">
        <div className="card-heading">
          <span className="card-icon"><CalendarDays size={17} /></span>
          <div><h2>Upcoming visits</h2><p>{appointments.data?.totalElements ?? 0} appointments in this date range</p></div>
        </div>
        {appointments.loading && <LoadingState label="Loading appointments" />}
        {!appointments.loading && appointments.error && (
          <ErrorState
            message={appointments.error}
            onRetry={() => setRetryToken((value) => value + 1)}
          />
        )}
        {!appointments.loading && !appointments.error && appointments.data?.content.length === 0 && (
          <EmptyState title="No appointments scheduled" detail="Choose a future drop-off time to add the first visit." />
        )}
        {!appointments.loading && !appointments.error && appointments.data?.content.length ? (
          <div className="appointment-list">
            {appointments.data.content.map((appointment) => (
              <article className="appointment-row" key={appointment.id}>
                <div className="appointment-time">
                  <strong>{formatDate(appointment.scheduledAt)}</strong>
                  <span>{formatAppointmentTime(appointment.scheduledAt)}</span>
                </div>
                <div className="appointment-description">
                  <strong>{appointment.customerName}</strong>
                  <span>{appointment.modelYear} {appointment.vehicleMake} {appointment.vehicleModel} · {appointment.licensePlate}</span>
                  <small>{appointment.concern}</small>
                </div>
                <span className={`appointment-status appointment-${appointment.status.toLowerCase()}`}>
                  {STATUS_LABELS[appointment.status]}
                </span>
                {appointment.repairJobId && (
                  <button
                    className="button button-secondary appointment-action"
                    onClick={() => {
                      if (appointment.repairJobId !== null) onOpenJob(appointment.repairJobId)
                    }}
                    type="button"
                  >
                    Job #{String(appointment.repairJobId).padStart(4, '0')}
                  </button>
                )}
                {canManage && appointment.status === 'BOOKED' && (
                  <div className="appointment-actions">
                    <button
                      className="button button-primary"
                      disabled={busyId === appointment.id}
                      onClick={() => void changeStatus(appointment, 'CHECKED_IN')}
                      type="button"
                    >
                      <Check size={14} /> Check in
                    </button>
                    <button
                      aria-label={`Cancel appointment ${appointment.id}`}
                      className="icon-button"
                      disabled={busyId === appointment.id}
                      onClick={() => void changeStatus(appointment, 'CANCELLED')}
                      type="button"
                    >
                      <X size={16} />
                    </button>
                    <button
                      className="button button-secondary"
                      disabled={busyId === appointment.id}
                      onClick={() => void changeStatus(appointment, 'NO_SHOW')}
                      type="button"
                    >
                      No-show
                    </button>
                  </div>
                )}
              </article>
            ))}
          </div>
        ) : null}
      </section>
    </div>
  )
}
