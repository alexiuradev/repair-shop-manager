import { ArrowUpRight } from 'lucide-react'
import type { RepairJob } from '../api/types'
import { NEXT_ACTION } from '../api/types'
import { formatDate } from '../utils/formatDate'
import { StatusBadge } from './StatusBadge'

export function JobListItem({
  job,
  onOpen,
}: {
  job: RepairJob
  onOpen: (id: number) => void
}) {
  const vehicle = [job.modelYear, job.vehicleMake, job.vehicleModel].filter(Boolean).join(' ')
  return (
    <button className="job-list-item" onClick={() => onOpen(job.id)} type="button">
      <div className="job-list-main">
        <span className="job-number">JOB-{String(job.id).padStart(4, '0')}</span>
        <strong>{vehicle}</strong>
        <span className="job-list-customer">{job.customerName}</span>
      </div>
      <div className="job-list-vehicle">
        <span className="license-plate">{job.licensePlate}</span>
        <span>{job.plateRegion}</span>
      </div>
      <div className="job-list-status">
        <StatusBadge status={job.status} />
        <span className="job-next-action">{NEXT_ACTION[job.status]}</span>
      </div>
      <span className="job-list-date">{formatDate(job.updatedAt)}</span>
      <span className="row-open" aria-hidden="true"><ArrowUpRight size={17} /></span>
    </button>
  )
}
