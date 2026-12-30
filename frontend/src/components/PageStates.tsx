import { AlertCircle, ChevronLeft, ChevronRight, RefreshCw } from 'lucide-react'

export function ErrorState({ message, onRetry }: { message: string; onRetry: () => void }) {
  return (
    <div className="state-card error-state" role="alert">
      <AlertCircle size={20} aria-hidden="true" />
      <div>
        <strong>Couldn’t load this data</strong>
        <p>{message}</p>
      </div>
      <button className="button button-secondary button-small" onClick={onRetry} type="button">
        <RefreshCw size={15} aria-hidden="true" />
        Retry
      </button>
    </div>
  )
}

export function LoadingState({ label = 'Loading' }: { label?: string }) {
  return (
    <div className="state-card loading-state" role="status">
      <span className="spinner" aria-hidden="true" />
      {label}
    </div>
  )
}

export function EmptyState({ title, detail }: { title: string; detail: string }) {
  return (
    <div className="empty-state">
      <span className="empty-state-icon" aria-hidden="true">—</span>
      <strong>{title}</strong>
      <p>{detail}</p>
    </div>
  )
}

export function Pagination({
  page,
  totalPages,
  totalElements,
  onChange,
}: {
  page: number
  totalPages: number
  totalElements: number
  onChange: (page: number) => void
}) {
  if (totalElements === 0) return null
  return (
    <div className="pagination">
      <span>{totalElements} results</span>
      <div className="pagination-controls">
        <button
          aria-label="Previous page"
          className="icon-button"
          disabled={page === 0}
          onClick={() => onChange(page - 1)}
          type="button"
        >
          <ChevronLeft size={18} />
        </button>
        <span>Page {page + 1} of {Math.max(totalPages, 1)}</span>
        <button
          aria-label="Next page"
          className="icon-button"
          disabled={page + 1 >= totalPages}
          onClick={() => onChange(page + 1)}
          type="button"
        >
          <ChevronRight size={18} />
        </button>
      </div>
    </div>
  )
}
