import { useState } from 'react'
import { CarFront, Search } from 'lucide-react'
import type { PageResponse, Vehicle } from '../api/types'
import { EmptyState, ErrorState, LoadingState, Pagination } from '../components/PageStates'
import { useApi } from '../hooks/useApi'

const PAGE_SIZE = 20

export function VehiclesPage({
  refreshToken,
  onOpenVehicle,
}: {
  refreshToken: number
  onOpenVehicle: (id: number) => void
}) {
  const [search, setSearch] = useState('')
  const [page, setPage] = useState(0)
  const [retryToken, setRetryToken] = useState(0)
  const query = new URLSearchParams({ page: String(page), size: String(PAGE_SIZE) })
  if (search.trim()) query.set('search', search.trim())
  const { data, error, loading } = useApi<PageResponse<Vehicle>>(
    `/api/vehicles?${query.toString()}`,
    refreshToken + retryToken,
  )

  return (
    <div className="page-stack">
      <div className="page-heading">
        <div>
          <span className="eyebrow">VEHICLE REGISTER</span>
          <h1>Vehicles</h1>
          <p>Find a vehicle by registration or VIN.</p>
        </div>
      </div>

      <section className="content-card">
        <div className="filter-bar">
          <label className="search-field">
            <Search size={17} aria-hidden="true" />
            <span className="visually-hidden">Search vehicles</span>
            <input
              onChange={(event) => {
                setSearch(event.target.value)
                setPage(0)
              }}
              placeholder="Search by registration or VIN"
              value={search}
            />
          </label>
        </div>
        {loading && <LoadingState label="Loading vehicles" />}
        {!loading && error && (
          <ErrorState message={error} onRetry={() => setRetryToken((value) => value + 1)} />
        )}
        {!loading && !error && data?.content.length === 0 && (
          <EmptyState title="No vehicles found" detail="Try a different registration or VIN." />
        )}
        {!loading && !error && data && data.content.length > 0 && (
          <>
            <div className="entity-list">
              {data.content.map((vehicle) => (
                <button
                  className="entity-list-item vehicle-list-item"
                  key={vehicle.id}
                  onClick={() => onOpenVehicle(vehicle.id)}
                  type="button"
                >
                  <span className="entity-avatar vehicle-avatar"><CarFront size={19} /></span>
                  <span className="entity-primary">
                    <strong>
                      {[vehicle.modelYear, vehicle.make, vehicle.model].filter(Boolean).join(' ')}
                    </strong>
                    <small>{vehicle.customerName}</small>
                  </span>
                  <span className="license-plate">{vehicle.licensePlate}</span>
                  <span className="entity-secondary">{vehicle.plateRegion}</span>
                  <span className="entity-secondary vehicle-vin">{vehicle.vin ?? 'VIN not recorded'}</span>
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
