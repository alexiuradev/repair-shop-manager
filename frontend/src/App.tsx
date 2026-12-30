import { useEffect, useState } from 'react'
import {
  Activity,
  CalendarDays,
  CarFront,
  ClipboardList,
  LayoutDashboard,
  LogOut,
  RefreshCw,
  UsersRound,
  Wrench,
} from 'lucide-react'
import { apiGet, apiLogin, apiLogout, ApiError, setCsrfToken } from './api/client'
import type { CsrfTokenResponse, StaffSession } from './api/types'
import { CreateRepairJobPanel } from './components/CreateRepairJobPanel'
import {
  CustomerDetailPanel,
  RepairJobDetailPanel,
  VehicleDetailPanel,
} from './components/DetailPanels'
import { LoginPage } from './components/LoginPage'
import { AppointmentsPage } from './pages/AppointmentsPage'
import { CustomersPage } from './pages/CustomersPage'
import { CustomerPortalPage } from './pages/CustomerPortalPage'
import { DashboardPage } from './pages/DashboardPage'
import { RepairJobsPage } from './pages/RepairJobsPage'
import { VehiclesPage } from './pages/VehiclesPage'
import { useApi } from './hooks/useApi'
import './App.css'

type Section = 'overview' | 'appointments' | 'jobs' | 'customers' | 'vehicles'
type AuthStatus = 'checking' | 'signed-out' | 'signed-in' | 'unavailable'

const NAV_ITEMS: {
  id: Section
  label: string
  icon: typeof LayoutDashboard
}[] = [
  { id: 'overview', label: 'Overview', icon: LayoutDashboard },
  { id: 'appointments', label: 'Appointments', icon: CalendarDays },
  { id: 'jobs', label: 'Repair jobs', icon: ClipboardList },
  { id: 'customers', label: 'Customers', icon: UsersRound },
  { id: 'vehicles', label: 'Vehicles', icon: CarFront },
]

const SECTION_TITLES: Record<Section, string> = {
  overview: 'Overview',
  appointments: 'Appointments',
  jobs: 'Repair jobs',
  customers: 'Customers',
  vehicles: 'Vehicles',
}

function WorkshopApp() {
  const [authStatus, setAuthStatus] = useState<AuthStatus>('checking')
  const [session, setSession] = useState<StaffSession>()
  const [authError, setAuthError] = useState<string>()
  const [authBusy, setAuthBusy] = useState(false)
  const [authCheck, setAuthCheck] = useState(0)
  const [section, setSection] = useState<Section>('overview')
  const [refreshToken, setRefreshToken] = useState(0)
  const [selectedJobId, setSelectedJobId] = useState<number>()
  const [selectedCustomerId, setSelectedCustomerId] = useState<number>()
  const [selectedVehicleId, setSelectedVehicleId] = useState<number>()
  const [isCreatingJob, setIsCreatingJob] = useState(false)
  const { data: health, error: healthError } = useApi<{ status: string }>('/api/health')

  useEffect(() => {
    const controller = new AbortController()
    const checkSession = async () => {
      try {
        const csrf = await apiGet<CsrfTokenResponse>('/api/auth/csrf', controller.signal)
        setCsrfToken(csrf.token)
        const currentSession = await apiGet<StaffSession>('/api/auth/me', controller.signal)
        setSession(currentSession)
        setAuthError(undefined)
        setAuthStatus('signed-in')
      } catch (error) {
        if (controller.signal.aborted) return
        if (error instanceof ApiError && error.status === 401) {
          setSession(undefined)
          setAuthError(undefined)
          setAuthStatus('signed-out')
        } else {
          setAuthError(error instanceof Error ? error.message : 'Could not connect to the shop API.')
          setAuthStatus('unavailable')
        }
      }
    }
    void checkSession()
    return () => controller.abort()
  }, [authCheck])

  const signIn = async (username: string, password: string) => {
    setAuthBusy(true)
    setAuthError(undefined)
    try {
      const currentSession = await apiLogin(username, password)
      const csrf = await apiGet<CsrfTokenResponse>('/api/auth/csrf')
      setCsrfToken(csrf.token)
      setSession(currentSession)
      setAuthStatus('signed-in')
    } catch (error) {
      setAuthError(error instanceof Error ? error.message : 'Sign-in failed.')
    } finally {
      setAuthBusy(false)
    }
  }

  const signOut = async () => {
    setAuthBusy(true)
    setAuthError(undefined)
    try {
      await apiLogout()
      setSession(undefined)
      setCsrfToken(undefined)
      setAuthStatus('checking')
      setAuthCheck((value) => value + 1)
    } catch (error) {
      setAuthError(error instanceof Error ? error.message : 'Sign-out failed.')
    } finally {
      setAuthBusy(false)
    }
  }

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

  if (authStatus === 'checking') {
    return <main aria-live="polite" className="auth-loading">Loading your workshop…</main>
  }
  if (authStatus !== 'signed-in' || !session) {
    return (
      <LoginPage
        busy={authBusy}
        canRetry={authStatus === 'unavailable'}
        error={authError}
        onLogin={signIn}
        onRetry={() => setAuthCheck((value) => value + 1)}
      />
    )
  }

  const canManageEstimates = session.role !== 'TECHNICIAN'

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
            <span className="staff-identity">
              <strong>{session.username}</strong>
              <small>{session.role.replace('_', ' ')}</small>
            </span>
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
            <button
              aria-label="Sign out"
              className="icon-button"
              disabled={authBusy}
              onClick={() => void signOut()}
              type="button"
            >
              <LogOut size={17} />
            </button>
          </div>
        </header>

        <main className="main-content">
          <div className="dev-notice">
            <span className="dev-notice-dot" />
            Signed in to the workshop preview. Role permissions limit which actions are available.
          </div>
          {section === 'overview' && (
            <DashboardPage
              onOpenJob={showJob}
              onShowAllJobs={() => setSection('jobs')}
              refreshToken={refreshToken}
            />
          )}
          {section === 'appointments' && (
            <AppointmentsPage
              canManage={canManageEstimates}
              onOpenJob={showJob}
              refreshToken={refreshToken}
            />
          )}
          {section === 'jobs' && (
            <RepairJobsPage
              canCreateJob={canManageEstimates}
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
          canManageEstimates={canManageEstimates}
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

function App() {
  const match = window.location.pathname.match(/^\/track\/([^/]+)\/?$/)
  if (match) {
    return <CustomerPortalPage token={decodeURIComponent(match[1])} />
  }
  return <WorkshopApp />
}

export default App
