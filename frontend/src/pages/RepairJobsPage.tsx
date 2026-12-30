import { useState } from 'react'
import { Plus, Search } from 'lucide-react'
import { REPAIR_JOB_STATUSES, STATUS_LABELS } from '../api/types'
import type { PageResponse, RepairJob, RepairJobStatus } from '../api/types'
import { JobListItem } from '../components/JobListItem'
import { EmptyState, ErrorState, LoadingState, Pagination } from '../components/PageStates'
import { useApi } from '../hooks/useApi'

const PAGE_SIZE = 20

export function RepairJobsPage({
  canCreateJob,
  refreshToken,
  onOpenJob,
  onCreateJob,
}: {
  canCreateJob: boolean
  refreshToken: number
  onOpenJob: (id: number) => void
  onCreateJob: () => void
}) {
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState<RepairJobStatus | ''>('')
  const [page, setPage] = useState(0)
  const [retryToken, setRetryToken] = useState(0)
  const query = new URLSearchParams({ page: String(page), size: String(PAGE_SIZE) })
  if (search.trim()) query.set('search', search.trim())
  if (status) query.set('status', status)
  const { data, error, loading } = useApi<PageResponse<RepairJob>>(
    `/api/repair-jobs?${query.toString()}`,
    refreshToken + retryToken,
  )

  return (
    <div className="page-stack">
      <div className="page-heading">
        <div>
          <span className="eyebrow">WORKSHOP</span>
          <h1>Repair jobs</h1>
          <p>Search and follow every vehicle through the repair process.</p>
        </div>
        {canCreateJob && (
          <button className="button button-primary" onClick={onCreateJob} type="button">
            <Plus size={16} /> New repair job
          </button>
        )}
      </div>

      <section className="content-card">
        <div className="filter-bar">
          <label className="search-field">
            <Search size={17} aria-hidden="true" />
            <span className="visually-hidden">Search repair jobs</span>
            <input
              onChange={(event) => {
                setSearch(event.target.value)
                setPage(0)
              }}
              placeholder="Search customer, vehicle, plate, or symptom"
              value={search}
            />
          </label>
          <label className="select-field">
            <span className="visually-hidden">Filter by job status</span>
            <select
              onChange={(event) => {
                setStatus(event.target.value as RepairJobStatus | '')
                setPage(0)
              }}
              value={status}
            >
              <option value="">All statuses</option>
              {REPAIR_JOB_STATUSES.map((jobStatus) => (
                <option key={jobStatus} value={jobStatus}>{STATUS_LABELS[jobStatus]}</option>
              ))}
            </select>
          </label>
        </div>

        {loading && <LoadingState label="Loading repair jobs" />}
        {!loading && error && (
          <ErrorState message={error} onRetry={() => setRetryToken((value) => value + 1)} />
        )}
        {!loading && !error && data?.content.length === 0 && (
          <EmptyState title="No repair jobs found" detail="Try changing the search or status filter." />
        )}
        {!loading && !error && data && data.content.length > 0 && (
          <>
            <div className="list-label-row" aria-hidden="true">
              <span>JOB / VEHICLE</span>
              <span>REGISTRATION</span>
              <span>STATUS / NEXT ACTION</span>
              <span>UPDATED</span>
            </div>
            <div className="job-list">
              {data.content.map((job) => (
                <JobListItem key={job.id} job={job} onOpen={onOpenJob} />
              ))}
            </div>
            <Pagination
              page={page}
              totalElements={data.totalElements}
              totalPages={data.totalPages}
              onChange={setPage}
            />
          </>
        )}
      </section>
    </div>
  )
}
