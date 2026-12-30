import { useState } from 'react'
import {
  Activity,
  CarFront,
  ClipboardList,
  LayoutDashboard,
  RefreshCw,
  UsersRound,
  Wrench,
} from 'lucide-react'
import { useApi } from './hooks/useApi'
import { CreateRepairJobPanel } from './components/CreateRepairJobPanel'
import {
  CustomerDetailPanel,
  RepairJobDetailPanel,
  VehicleDetailPanel,
} from './components/DetailPanels'
import { CustomersPage } from './pages/CustomersPage'
import { DashboardPage } from './pages/DashboardPage'
import { RepairJobsPage } from './pages/RepairJobsPage'
import { VehiclesPage } from './pages/VehiclesPage'
import './App.css'

type Section = 'overview' | 'jobs' | 'customers' | 'vehicles'

const NAV_ITEMS: {
  id: Section
  label: string
  icon: typeof LayoutDashboard
}[] = [
  { id: 'overview', label: 'Overview', icon: LayoutDashboard },
  { id: 'jobs', label: 'Repair jobs', icon: ClipboardList },
  { id: 'customers', label: 'Customers', icon: UsersRound },
  { id: 'vehicles', label: 'Vehicles', icon: CarFront },
]

const SECTION_TITLES: Record<Section, string> = {
  overview: 'Overview',
  jobs: 'Repair jobs',
  customers: 'Customers',
  vehicles: 'Vehicles',
}

function App() {
  const [section, setSection] = useState<Section>('overview')
  const [refreshToken, setRefreshToken] = useState(0)
  const [selectedJobId, setSelectedJobId] = useState<number>()
  const [selectedCustomerId, setSelectedCustomerId] = useState<number>()
  const [selectedVehicleId, setSelectedVehicleId] = useState<number>()
  const [isCreatingJob, setIsCreatingJob] = useState(false)
  const { data: health, error: healthError } = useApi<{ status: string }>('/api/health')

  const showJob = (id: number) => {
    setSelectedCustomerId(undefined)
    setSelectedVehicleId(undefined)
    setSelectedJobId(id)
  }

  const showCustomer = (id: number) => {
    setSelectedJobId(undefined)
    setSelectedVehicleId(undefined)
    setSelectedCustomerId(id)
  }

  const showVehicle = (id: number) => {
    setSelectedJobId(undefined)
    setSelectedCustomerId(undefined)
    setSelectedVehicleId(id)
  }

  const closePanel = () => {
    setIsCreatingJob(false)
    setSelectedJobId(undefined)
    setSelectedCustomerId(undefined)
    setSelectedVehicleId(undefined)
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <a className="brand" href="/" onClick={(event) => {
          event.preventDefault()
          setSection('overview')
          closePanel()
        }}>
          <span className="brand-mark"><Wrench size={20} strokeWidth={2.4} /></span>
          <span className="brand-copy"><strong>pitlane</strong><small>SHOP MANAGER</small></span>
        </a>

        <div className="nav-caption">WORKSPACE</div>
        <nav aria-label="Main navigation" className="main-nav">
          {NAV_ITEMS.map(({ id, label, icon: Icon }) => (
            <button
              aria-current={section === id ? 'page' : undefined}
              className={`nav-item${section === id ? ' nav-item-active' : ''}`}
              key={id}
              onClick={() => {
                setSection(id)
                closePanel()
              }}
              type="button"
            >
              <Icon size={19} strokeWidth={1.9} />
              <span>{label}</span>
              {id === 'jobs' && <span className="nav-item-dot" aria-hidden="true" />}
            </button>
          ))}
        </nav>

        <div className="sidebar-spacer" />
        <div className="sidebar-bottom">
          <div className="sidebar-help-icon"><Activity size={17} /></div>
          <div><strong>Workshop preview</strong><span>Local development</span></div>
        </div>
        <div className="sidebar-footer">REPAIR SHOP MANAGER · 0.1</div>
      </aside>

      <div className="main-area">
        <header className="topbar">
          <div className="topbar-crumb">
            <span>Workshop</span><span className="crumb-separator">/</span><strong>{SECTION_TITLES[section]}</strong>
          </div>
          <div className="topbar-actions">
            <span className={`connection-pill${health ? ' connection-online' : ' connection-offline'}`}>
              <span className="connection-dot" />
              {health ? 'API connected' : healthError ? 'API unavailable' : 'Connecting'}
            </span>
            <span className="preview-pill">PREVIEW</span>
            <button
              aria-label="Refresh current view"
              className="icon-button refresh-button"
              onClick={() => setRefreshToken((value) => value + 1)}
              type="button"
            >
              <RefreshCw size={17} />
            </button>
          </div>
        </header>

        <main className="main-content">
          <div className="dev-notice">
            <span className="dev-notice-dot" />
            Staff sign-in is not enabled yet. Use this dashboard only with a local development API.
          </div>
          {section === 'overview' && (
            <DashboardPage
              onOpenJob={showJob}
              onShowAllJobs={() => setSection('jobs')}
              refreshToken={refreshToken}
            />
          )}
          {section === 'jobs' && (
            <RepairJobsPage
              onCreateJob={() => setIsCreatingJob(true)}
              onOpenJob={showJob}
              refreshToken={refreshToken}
            />
          )}
          {section === 'customers' && (
            <CustomersPage onOpenCustomer={showCustomer} refreshToken={refreshToken} />
          )}
          {section === 'vehicles' && (
            <VehiclesPage onOpenVehicle={showVehicle} refreshToken={refreshToken} />
          )}
        </main>
      </div>

      {selectedJobId !== undefined && (
        <RepairJobDetailPanel
          id={selectedJobId}
          onChanged={() => setRefreshToken((value) => value + 1)}
          onClose={closePanel}
          refreshToken={refreshToken}
        />
      )}
      {selectedCustomerId !== undefined && (
        <CustomerDetailPanel
          id={selectedCustomerId}
          onClose={closePanel}
          onOpenVehicle={showVehicle}
          refreshToken={refreshToken}
        />
      )}
      {selectedVehicleId !== undefined && (
        <VehicleDetailPanel
          id={selectedVehicleId}
          onClose={closePanel}
          onOpenJob={showJob}
          refreshToken={refreshToken}
        />
      )}
      {isCreatingJob && (
        <CreateRepairJobPanel
          onClose={closePanel}
          onCreated={(jobId) => {
            setRefreshToken((value) => value + 1)
            setIsCreatingJob(false)
            showJob(jobId)
          }}
        />
      )}
    </div>
  )
}

export default App
