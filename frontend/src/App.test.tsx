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

function mockApi() {
  vi.stubGlobal('fetch', vi.fn(async (input: RequestInfo | URL) => {
    const url = new URL(String(input), 'http://localhost')
    const { pathname, searchParams } = url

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
      return jsonResponse([])
    }
    if (pathname === '/api/customers') {
      return jsonResponse(page([]))
    }
    if (pathname === '/api/vehicles') {
      return jsonResponse(page([]))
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
  beforeEach(() => mockApi())
  afterEach(() => vi.unstubAllGlobals())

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
    fireEvent.click(await screen.findByRole('button', { name: /JOB-0042/ }))

    await waitFor(() => {
      expect(screen.getByRole('dialog', { name: 'Job #0042' })).toBeInTheDocument()
    })
    const panel = screen.getByRole('dialog', { name: 'Job #0042' })
    expect(within(panel).getByText('Front pads are worn')).toBeInTheDocument()
    expect(within(panel).getByText('In progress')).toBeInTheDocument()
  })
})
