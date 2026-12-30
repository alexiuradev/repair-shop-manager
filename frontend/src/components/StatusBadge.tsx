import type { RepairJobStatus } from '../api/types'
import { STATUS_LABELS } from '../api/types'

export function StatusBadge({ status }: { status: RepairJobStatus }) {
  return (
    <span className={`status-badge status-${status.toLowerCase()}`}>
      <span className="status-dot" aria-hidden="true" />
      {STATUS_LABELS[status]}
    </span>
  )
}
