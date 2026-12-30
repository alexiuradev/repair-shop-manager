import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import App from './App'

function page<T>(content: T[], totalElements = content.length) {
  return { content, page: 0, size: 20, totalElements, totalPages: totalElements ? 1 : 0 }
}

const sampleJob = {
  id: 42,
  customerId: 12,
  customerName: 'Jamie Lee',
  vehicleId: 8,
  vehicleMake: 'Toyota',
  vehicleModel: 'Corolla',
  modelYear: 2020,
  licensePlate: 'ABC123',
  plateRegion: 'CALIFORNIA',
  status: 'IN_PROGRESS',
  reportedSymptoms: 'Brake noise',
  diagnostics: 'Front pads are worn',
  createdAt: '2026-12-30T10:00:00Z',
  updatedAt: '2026-12-30T12:00:00Z',
}

let mockAuthenticated = true
let mockRole: 'OWNER' | 'SERVICE_ADVISOR' | 'TECHNICIAN' = 'OWNER'

function mockApi() {
  vi.stubGlobal('fetch', vi.fn(async (input: RequestInfo | URL) => {
    const url = new URL(String(input), 'http://localhost')
    const { pathname, searchParams } = url

    if (pathname === '/api/auth/csrf') {
      return jsonResponse({ token: 'test-csrf-token' })
    }
    if (pathname === '/api/auth/me') {
      return mockAuthenticated
        ? jsonResponse({ username: 'shop-owner', role: mockRole })
        : jsonResponse({ detail: 'Authentication is required.' }, 401)
    }
    if (pathname === '/api/auth/login') {
      mockAuthenticated = true
      return jsonResponse({ username: 'shop-owner', role: mockRole })
    }
    if (pathname === '/api/auth/logout') {
      mockAuthenticated = false
      return jsonResponse(undefined, 204)
    }
    if (pathname === '/api/health') {
      return jsonResponse({ status: 'UP' })
    }
    if (pathname === '/api/repair-jobs' && searchParams.has('status')) {
      const status = searchParams.get('status')
      const count = status === 'IN_PROGRESS' ? 1 : 0
      return jsonResponse(page(status === 'IN_PROGRESS' ? [sampleJob] : [], count))
    }
    if (pathname === '/api/repair-jobs' && searchParams.get('search') === 'brake') {
      return jsonResponse(page([sampleJob]))
    }
    if (pathname === '/api/repair-jobs' && searchParams.has('vehicleId')) {
      return jsonResponse(page([sampleJob]))
    }
    if (pathname === '/api/repair-jobs/42') {
      return jsonResponse(sampleJob)
    }
    if (pathname === '/api/repair-jobs/42/estimates') {
      return jsonResponse(mockRole === 'TECHNICIAN'
        ? [{
          id: 9,
          repairJobId: 42,
          version: 1,
          status: 'DRAFT',
          items: [],
          total: 0,
          createdAt: '2026-12-30T10:00:00Z',
          sentAt: null,
          decidedAt: null,
        }]
        : [])
    }
    if (pathname === '/api/customers') {
      return jsonResponse(page([]))
    }
    if (pathname === '/api/vehicles') {
      return jsonResponse(page([]))
    }
    if (pathname === '/api/appointments') {
      return jsonResponse(page([]))
    }
    if (
      pathname === '/api/customer-portal/demo-token'
      || pathname === '/api/customer-portal/demo-token/decision'
    ) {
      return jsonResponse({
        jobId: 42,
        status: 'AWAITING_APPROVAL',
        reportedSymptoms: 'Brake noise',
        vehicleMake: 'Toyota',
        vehicleModel: 'Corolla',
        modelYear: 2020,
        licensePlate: 'ABC123',
        updatedAt: '2026-12-30T12:00:00Z',
        latestEstimate: {
          id: 9,
          repairJobId: 42,
          version: 1,
          status: pathname.endsWith('/decision') ? 'APPROVED' : 'SENT',
          items: [{
            type: 'LABOR',
            description: 'Brake inspection',
            quantity: 1,
            unitPrice: 120,
            lineTotal: 120,
          }],
          total: 120,
          createdAt: '2026-12-30T10:00:00Z',
          sentAt: '2026-12-30T12:00:00Z',
          decidedAt: pathname.endsWith('/decision') ? '2026-12-30T13:00:00Z' : null,
        },
      })
    }
    return jsonResponse({ detail: `No mock response for ${pathname}` }, 404)
  }))
}

function jsonResponse(body: unknown, status = 200) {
  return {
    ok: status >= 200 && status < 300,
    status,
    statusText: status === 200 ? 'OK' : 'Not Found',
    json: async () => body,
  } as Response
}

describe('shop dashboard', () => {
  beforeEach(() => {
    mockAuthenticated = true
    mockRole = 'OWNER'
    mockApi()
  })
  afterEach(() => {
    vi.unstubAllGlobals()
    window.history.replaceState({}, '', '/')
  })

  it('shows workshop counts and active work', async () => {
    render(<App />)

    expect(await screen.findByRole('heading', { name: 'Good work starts with a clear view.' })).toBeInTheDocument()
    expect(screen.getByText('Jamie Lee')).toBeInTheDocument()
    expect(screen.getAllByText('In progress').length).toBeGreaterThan(0)
    expect(screen.getByText('Open jobs').closest('.metric-copy')).toHaveTextContent('1')
  })

  it('navigates to the customer directory and provides search', async () => {
    render(<App />)
    fireEvent.click(await screen.findByRole('button', { name: 'Customers' }))

    expect(await screen.findByRole('heading', { name: 'Customers' })).toBeInTheDocument()
    expect(screen.getByRole('textbox', { name: 'Search customers' })).toBeInTheDocument()
    expect(screen.getByText('No customers found')).toBeInTheDocument()
  })

  it('opens repair job details from the job list', async () => {
    render(<App />)
    fireEvent.click(await screen.findByRole('button', { name: 'Repair jobs' }))
    fireEvent.change(screen.getByRole('textbox', { name: 'Search repair jobs' }), {
      target: { value: 'brake' },
    })
    const trigger = await screen.findByRole('button', { name: /JOB-0042/ })
    trigger.focus()
    fireEvent.click(trigger)

    await waitFor(() => {
      expect(screen.getByRole('dialog', { name: 'Job #0042' })).toBeInTheDocument()
    })
    const panel = screen.getByRole('dialog', { name: 'Job #0042' })
    expect(within(panel).getByText('Front pads are worn')).toBeInTheDocument()
    expect(within(panel).getByText('In progress')).toBeInTheDocument()

    const closeButton = within(panel).getByRole('button', { name: 'Close details' })
    expect(closeButton).toHaveFocus()
    const focusable = panel.querySelectorAll<HTMLElement>(
      'a[href],button:not(:disabled),input:not(:disabled),select:not(:disabled),textarea:not(:disabled),[tabindex]:not([tabindex="-1"])',
    )
    fireEvent.keyDown(closeButton, { key: 'Tab', shiftKey: true })
    expect(focusable.item(focusable.length - 1)).toHaveFocus()
    fireEvent.keyDown(document.activeElement!, { key: 'Escape' })
    await waitFor(() => {
      expect(screen.queryByRole('dialog', { name: 'Job #0042' })).not.toBeInTheDocument()
    })
    expect(trigger).toHaveFocus()
  })

  it('requires staff sign-in before showing the dashboard', async () => {
    mockAuthenticated = false
    render(<App />)

    expect(await screen.findByRole('heading', { name: 'Welcome back.' })).toBeInTheDocument()
    fireEvent.change(screen.getByRole('textbox', { name: 'Username' }), {
      target: { value: 'shop-owner' },
    })
    fireEvent.change(screen.getByLabelText('Password'), {
      target: { value: 'safe-example-password' },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))

    expect(await screen.findByRole('heading', { name: 'Good work starts with a clear view.' }))
      .toBeInTheDocument()
  })

  it('hides intake and estimate actions from technicians', async () => {
    mockRole = 'TECHNICIAN'
    render(<App />)
    fireEvent.click(await screen.findByRole('button', { name: 'Repair jobs' }))

    expect(screen.queryByRole('button', { name: 'New repair job' })).not.toBeInTheDocument()
    fireEvent.change(screen.getByRole('textbox', { name: 'Search repair jobs' }), {
      target: { value: 'brake' },
    })
    fireEvent.click(await screen.findByRole('button', { name: /JOB-0042/ }))

    const panel = await screen.findByRole('dialog', { name: 'Job #0042' })
    expect(within(panel).queryByRole('button', { name: 'Send for approval' })).not.toBeInTheDocument()
  })

  it('ends the staff session on sign-out', async () => {
    render(<App />)
    expect(await screen.findByRole('heading', { name: 'Good work starts with a clear view.' }))
      .toBeInTheDocument()

    fireEvent.click(screen.getByRole('button', { name: 'Sign out' }))

    expect(await screen.findByRole('heading', { name: 'Welcome back.' })).toBeInTheDocument()
  })

  it('shows the appointment schedule and intake form to advisors', async () => {
    render(<App />)
    fireEvent.click(await screen.findByRole('button', { name: 'Appointments' }))

    expect(await screen.findByRole('heading', { name: 'Appointments' })).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'Schedule a drop-off' })).toBeInTheDocument()
    expect(screen.getByText('No appointments scheduled')).toBeInTheDocument()
  })

  it('shows the public repair tracking page and lets customers approve estimates', async () => {
    window.history.pushState({}, '', '/track/demo-token')
    render(<App />)

    expect(await screen.findByRole('heading', { name: 'Your vehicle’s repair status' }))
      .toBeInTheDocument()
    expect(screen.getByText('Brake inspection')).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'Approve estimate' }))

    expect(await screen.findByText('You approved this estimate.')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Approve estimate' })).not.toBeInTheDocument()
  })
})
