import { useEffect, useState } from 'react'
import { CheckCircle2, CircleAlert, Wrench } from 'lucide-react'
import { apiGet, apiSend, ApiError, setCsrfToken } from '../api/client'
import type { CsrfTokenResponse, CustomerRepairStatus } from '../api/types'
import { STATUS_LABELS } from '../api/types'

interface CustomerPortalPageProps {
  token: string
}

export function CustomerPortalPage({ token }: CustomerPortalPageProps) {
  const [repair, setRepair] = useState<CustomerRepairStatus>()
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string>()
  const [decisionBusy, setDecisionBusy] = useState(false)

  useEffect(() => {
    const controller = new AbortController()
    const loadRepair = async () => {
      try {
        const csrf = await apiGet<CsrfTokenResponse>('/api/auth/csrf', controller.signal)
        setCsrfToken(csrf.token)
        const status = await apiGet<CustomerRepairStatus>(
          `/api/customer-portal/${encodeURIComponent(token)}`,
          controller.signal,
        )
        setRepair(status)
        setError(undefined)
      } catch (loadError) {
        if (controller.signal.aborted) return
        setError(loadError instanceof ApiError && loadError.status === 404
          ? 'This tracking link is invalid or has expired.'
          : loadError instanceof Error ? loadError.message : 'Could not load repair status.')
      } finally {
        if (!controller.signal.aborted) setLoading(false)
      }
    }
    void loadRepair()
    return () => controller.abort()
  }, [token])

  const decide = async (decision: 'APPROVE' | 'DECLINE') => {
    setDecisionBusy(true)
    setError(undefined)
    try {
      const updated = await apiSend<CustomerRepairStatus>(
        `/api/customer-portal/${encodeURIComponent(token)}/decision`,
        'POST',
        { decision },
      )
      setRepair(updated)
    } catch (decisionError) {
      setError(decisionError instanceof Error ? decisionError.message : 'Could not record your response.')
    } finally {
      setDecisionBusy(false)
    }
  }

  const estimate = repair?.latestEstimate
  const canRespond = estimate?.status === 'SENT'

  return (
    <main className="customer-portal">
      <header className="portal-header">
        <a className="brand" href="/" aria-label="Pitlane repair shop">
          <span className="brand-mark"><Wrench size={20} strokeWidth={2.4} /></span>
          <span className="brand-copy"><strong>pitlane</strong><small>REPAIR UPDATES</small></span>
        </a>
        <span className="portal-secure-label">Secure customer link</span>
      </header>

      <section aria-live="polite" className="portal-content">
        {loading ? (
          <p className="portal-message">Loading your repair update…</p>
        ) : error && !repair ? (
          <div className="portal-message portal-error">
            <CircleAlert size={22} />
            <div><h1>We couldn’t open this link</h1><p>{error}</p></div>
          </div>
        ) : repair ? (
          <>
            <div className="portal-eyebrow">REPAIR UPDATE · JOB #{repair.jobId}</div>
            <h1>Your vehicle’s repair status</h1>
            <p className="portal-vehicle">
              {[repair.modelYear, repair.vehicleMake, repair.vehicleModel].filter(Boolean).join(' ')}
              {' · '}{repair.licensePlate}
            </p>
            <div className="portal-status-card">
              <span className="portal-status-check"><CheckCircle2 size={21} /></span>
              <div><span>Current status</span><strong>{STATUS_LABELS[repair.status]}</strong></div>
              <time dateTime={repair.updatedAt}>
                Updated {new Date(repair.updatedAt).toLocaleString()}
              </time>
            </div>
            <section className="portal-panel">
              <h2>Reported concern</h2>
              <p>{repair.reportedSymptoms}</p>
            </section>
            {estimate && (
              <section className="portal-panel">
                <div className="portal-estimate-heading">
                  <div><span className="portal-eyebrow">ESTIMATE · VERSION {estimate.version}</span><h2>Repair estimate</h2></div>
                  <strong>{new Intl.NumberFormat(undefined, { style: 'currency', currency: 'USD' }).format(estimate.total)}</strong>
                </div>
                <div className="portal-estimate-items">
                  {estimate.items.map((item, index) => (
                    <div className="portal-estimate-item" key={`${item.type}-${index}`}>
                      <span>{item.description}<small>{item.type === 'LABOR' ? 'Labor' : 'Part'} · {item.quantity} × {new Intl.NumberFormat(undefined, { style: 'currency', currency: 'USD' }).format(item.unitPrice)}</small></span>
                      <strong>{new Intl.NumberFormat(undefined, { style: 'currency', currency: 'USD' }).format(item.lineTotal)}</strong>
                    </div>
                  ))}
                </div>
                {canRespond ? (
                  <div className="portal-decision">
                    <p>Please review the estimate and choose how you’d like to proceed.</p>
                    <div>
                      <button className="portal-button portal-button-secondary" disabled={decisionBusy} onClick={() => void decide('DECLINE')} type="button">
                        Decline estimate
                      </button>
                      <button className="portal-button portal-button-primary" disabled={decisionBusy} onClick={() => void decide('APPROVE')} type="button">
                        {decisionBusy ? 'Submitting…' : 'Approve estimate'}
                      </button>
                    </div>
                  </div>
                ) : (
                  <p className="portal-estimate-state">
                    {estimate.status === 'APPROVED' && 'You approved this estimate.'}
                    {estimate.status === 'DECLINED' && 'You declined this estimate. The shop can prepare a revised estimate.'}
                    {estimate.status === 'DRAFT' && 'The shop is preparing this estimate.'}
                    {estimate.status === 'SUPERSEDED' && 'A newer estimate is being prepared.'}
                  </p>
                )}
              </section>
            )}
            {error && <p className="portal-inline-error" role="alert">{error}</p>}
            <p className="portal-footnote">Need help? Contact the repair shop directly.</p>
          </>
        ) : null}
      </section>
    </main>
  )
}
