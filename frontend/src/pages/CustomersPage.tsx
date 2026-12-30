import { useState } from 'react'
import { Mail, Phone, Search, UserRound } from 'lucide-react'
import type { Customer, PageResponse } from '../api/types'
import { EmptyState, ErrorState, LoadingState, Pagination } from '../components/PageStates'
import { useApi } from '../hooks/useApi'

const PAGE_SIZE = 20

export function CustomersPage({
  refreshToken,
  onOpenCustomer,
}: {
  refreshToken: number
  onOpenCustomer: (id: number) => void
}) {
  const [search, setSearch] = useState('')
  const [page, setPage] = useState(0)
  const [retryToken, setRetryToken] = useState(0)
  const query = new URLSearchParams({ page: String(page), size: String(PAGE_SIZE) })
  if (search.trim()) query.set('search', search.trim())
  const { data, error, loading } = useApi<PageResponse<Customer>>(
    `/api/customers?${query.toString()}`,
    refreshToken + retryToken,
  )

  return (
    <div className="page-stack">
      <div className="page-heading">
        <div>
          <span className="eyebrow">CUSTOMER DIRECTORY</span>
          <h1>Customers</h1>
          <p>Find customer contact details and their registered vehicles.</p>
        </div>
      </div>

      <section className="content-card">
        <div className="filter-bar">
          <label className="search-field">
            <Search size={17} aria-hidden="true" />
            <span className="visually-hidden">Search customers</span>
            <input
              onChange={(event) => {
                setSearch(event.target.value)
                setPage(0)
              }}
              placeholder="Search by name, email, or phone"
              value={search}
            />
          </label>
        </div>
        {loading && <LoadingState label="Loading customers" />}
        {!loading && error && (
          <ErrorState message={error} onRetry={() => setRetryToken((value) => value + 1)} />
        )}
        {!loading && !error && data?.content.length === 0 && (
          <EmptyState title="No customers found" detail="Try a different name, email, or phone number." />
        )}
        {!loading && !error && data && data.content.length > 0 && (
          <>
            <div className="entity-list">
              {data.content.map((customer) => (
                <button
                  className="entity-list-item"
                  key={customer.id}
                  onClick={() => onOpenCustomer(customer.id)}
                  type="button"
                >
                  <span className="entity-avatar"><UserRound size={18} /></span>
                  <span className="entity-primary">
                    <strong>{customer.fullName}</strong>
                    <small>Customer #{customer.id}</small>
                  </span>
                  <span className="entity-contact">
                    <Mail size={15} aria-hidden="true" />
                    {customer.email ?? 'No email on file'}
                  </span>
                  <span className="entity-contact">
                    <Phone size={15} aria-hidden="true" />
                    {customer.phone ?? 'No phone on file'}
                  </span>
                </button>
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
