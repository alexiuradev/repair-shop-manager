import { useEffect, useState } from 'react'
import { ArrowRight, ClipboardList, Clock3, Wrench, Zap } from 'lucide-react'
import { apiGet } from '../api/client'
import type { PageResponse, RepairJob, RepairJobStatus } from '../api/types'
import { JobListItem } from '../components/JobListItem'
import { EmptyState, ErrorState, LoadingState } from '../components/PageStates'

const ACTIVE_STATUSES: RepairJobStatus[] = [
  'INTAKE',
  'DIAGNOSING',
  'AWAITING_APPROVAL',
  'APPROVED',
  'IN_PROGRESS',
  'READY_FOR_PICKUP',
]

interface DashboardData {
  jobs: RepairJob[]
  counts: Map<RepairJobStatus, number>
}

export function DashboardPage({
  refreshToken,
  onOpenJob,
  onShowAllJobs,
}: {
  refreshToken: number
  onOpenJob: (id: number) => void
  onShowAllJobs: () => void
}) {
  const [data, setData] = useState<DashboardData>()
  const [error, setError] = useState<string>()
  const [loading, setLoading] = useState(true)
  const [localRefresh, setLocalRefresh] = useState(0)

  useEffect(() => {
    const controller = new AbortController()
    setLoading(true)
    setError(undefined)

    Promise.all(ACTIVE_STATUSES.map(async (status) => {
      const query = new URLSearchParams({ status, page: '0', size: '6' })
      const result = await apiGet<PageResponse<RepairJob>>(
        `/api/repair-jobs?${query.toString()}`,
        controller.signal,
      )
      return [status, result] as const
    }))
      .then((results) => {
        const counts = new Map<RepairJobStatus, number>()
        const jobs: RepairJob[] = []
        results.forEach(([status, result]) => {
          counts.set(status, result.totalElements)
          jobs.push(...result.content)
        })
        jobs.sort((left, right) => right.updatedAt.localeCompare(left.updatedAt))
        setData({ jobs, counts })
      })
      .catch((requestError: unknown) => {
        if (requestError instanceof DOMException && requestError.name === 'AbortError') return
        setError(requestError instanceof Error ? requestError.message : 'Could not load workshop jobs.')
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false)
      })

    return () => controller.abort()
  }, [refreshToken, localRefresh])

  if (loading) return <LoadingState label="Loading workshop overview" />
  if (error) {
    return (
      <ErrorState
        message={error}
        onRetry={() => setLocalRefresh((current) => current + 1)}
      />
    )
  }

  const dashboard = data ?? { jobs: [], counts: new Map<RepairJobStatus, number>() }
  const count = (status: RepairJobStatus) => dashboard.counts.get(status) ?? 0
  const openJobs = ACTIVE_STATUSES.reduce((total, status) => total + count(status), 0)
  const readyJobs = dashboard.jobs.filter((job) => job.status === 'READY_FOR_PICKUP')
  const attentionJobs = dashboard.jobs.filter((job) => job.status === 'AWAITING_APPROVAL')
  const priorityJobs = [...readyJobs, ...attentionJobs].slice(0, 4)

  return (
    <div className="page-stack">
      <section className="welcome-banner">
        <div>
          <span className="eyebrow">WORKSHOP OVERVIEW</span>
          <h1>Good work starts with a clear view.</h1>
          <p>Keep every repair moving, from vehicle intake to customer pickup.</p>
        </div>
        <div className="welcome-art" aria-hidden="true">
          <Wrench size={82} strokeWidth={1.1} />
          <span className="welcome-orbit orbit-one" />
          <span className="welcome-orbit orbit-two" />
        </div>
      </section>

      <section className="metric-grid" aria-label="Workshop job counts">
        <MetricCard
          icon={<ClipboardList size={19} />}
          label="Open jobs"
          value={openJobs}
          note="Currently in the workshop"
          accent="blue"
        />
        <MetricCard
          icon={<Clock3 size={19} />}
          label="Awaiting approval"
          value={count('AWAITING_APPROVAL')}
          note="Estimate sent to customer"
          accent="amber"
        />
        <MetricCard
          icon={<Wrench size={19} />}
          label="In progress"
          value={count('IN_PROGRESS')}
          note="Work underway"
          accent="green"
        />
        <MetricCard
          icon={<Zap size={19} />}
          label="Ready for pickup"
          value={count('READY_FOR_PICKUP')}
          note="Customer can collect"
          accent="purple"
        />
      </section>

      <section className="content-card">
        <div className="section-heading">
          <div>
            <span className="eyebrow">NEEDS ATTENTION</span>
            <h2>Priority queue</h2>
          </div>
          <button className="text-button" onClick={onShowAllJobs} type="button">
            All repair jobs <ArrowRight size={16} />
          </button>
        </div>
        {priorityJobs.length === 0
          ? <EmptyState title="Nothing urgent right now" detail="Jobs awaiting approval or pickup will show here." />
          : (
            <div className="job-list">
              {priorityJobs.map((job) => (
                <JobListItem key={job.id} job={job} onOpen={onOpenJob} />
              ))}
            </div>
          )}
      </section>

      <section className="content-card">
        <div className="section-heading">
          <div>
            <span className="eyebrow">ACTIVE WORK</span>
            <h2>Latest workshop jobs</h2>
          </div>
          <button className="text-button" onClick={onShowAllJobs} type="button">
            View all <ArrowRight size={16} />
          </button>
        </div>
        {dashboard.jobs.length === 0
          ? <EmptyState title="No active repair jobs" detail="New jobs will appear here after vehicle intake." />
          : (
            <div className="job-list">
              {dashboard.jobs.slice(0, 6).map((job) => (
                <JobListItem key={job.id} job={job} onOpen={onOpenJob} />
              ))}
            </div>
          )}
      </section>
    </div>
  )
}

function MetricCard({
  icon,
  label,
  value,
  note,
  accent,
}: {
  icon: React.ReactNode
  label: string
  value: number
  note: string
  accent: string
}) {
  return (
    <article className="metric-card">
      <span className={`metric-icon metric-${accent}`} aria-hidden="true">{icon}</span>
      <div className="metric-copy">
        <span>{label}</span>
        <strong>{value}</strong>
        <small>{note}</small>
      </div>
    </article>
  )
}
