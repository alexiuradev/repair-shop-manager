export type RepairJobStatus =
  | 'INTAKE'
  | 'DIAGNOSING'
  | 'AWAITING_APPROVAL'
  | 'APPROVED'
  | 'IN_PROGRESS'
  | 'READY_FOR_PICKUP'
  | 'COMPLETED'
  | 'CANCELLED'

export type EstimateStatus = 'DRAFT' | 'SENT' | 'APPROVED' | 'DECLINED' | 'SUPERSEDED'
export type EstimateItemType = 'LABOR' | 'PART'
export type StaffRole = 'OWNER' | 'SERVICE_ADVISOR' | 'TECHNICIAN'

export interface StaffSession {
  username: string
  role: StaffRole
}

export interface CsrfTokenResponse {
  token: string
}

export type AppointmentStatus = 'BOOKED' | 'CHECKED_IN' | 'CANCELLED' | 'NO_SHOW'

export interface Appointment {
  id: number
  customerId: number
  customerName: string
  vehicleId: number
  vehicleMake: string
  vehicleModel: string
  modelYear: number | null
  licensePlate: string
  scheduledAt: string
  concern: string
  status: AppointmentStatus
  repairJobId: number | null
  createdAt: string
  updatedAt: string
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface Customer {
  id: number
  fullName: string
  email: string | null
  phone: string | null
}

export interface Vehicle {
  id: number
  customerId: number
  customerName: string
  vin: string | null
  licensePlate: string
  plateRegion: string
  make: string
  model: string
  modelYear: number | null
}

export interface RepairJob {
  id: number
  customerId: number
  customerName: string
  vehicleId: number
  vehicleMake: string
  vehicleModel: string
  modelYear: number | null
  licensePlate: string
  plateRegion: string
  status: RepairJobStatus
  reportedSymptoms: string
  diagnostics: string | null
  createdAt: string
  updatedAt: string
}

export interface EstimateItem {
  type: EstimateItemType
  description: string
  quantity: number
  unitPrice: number
  lineTotal: number
}

export interface Estimate {
  id: number
  repairJobId: number
  version: number
  status: EstimateStatus
  items: EstimateItem[]
  total: number
  createdAt: string
  sentAt: string | null
  decidedAt: string | null
}

export interface CustomerRepairStatus {
  jobId: number
  status: RepairJobStatus
  reportedSymptoms: string
  vehicleMake: string
  vehicleModel: string
  modelYear: number | null
  licensePlate: string
  updatedAt: string
  latestEstimate: Estimate | null
}

export const REPAIR_JOB_STATUSES: RepairJobStatus[] = [
  'INTAKE',
  'DIAGNOSING',
  'AWAITING_APPROVAL',
  'APPROVED',
  'IN_PROGRESS',
  'READY_FOR_PICKUP',
  'COMPLETED',
  'CANCELLED',
]

export const STAFF_TRANSITIONS: Record<RepairJobStatus, RepairJobStatus[]> = {
  INTAKE: ['DIAGNOSING', 'CANCELLED'],
  DIAGNOSING: ['CANCELLED'],
  AWAITING_APPROVAL: ['CANCELLED'],
  APPROVED: ['IN_PROGRESS', 'CANCELLED'],
  IN_PROGRESS: ['READY_FOR_PICKUP'],
  READY_FOR_PICKUP: ['IN_PROGRESS', 'COMPLETED'],
  COMPLETED: [],
  CANCELLED: [],
}

export const STATUS_LABELS: Record<RepairJobStatus, string> = {
  INTAKE: 'Intake',
  DIAGNOSING: 'Diagnosing',
  AWAITING_APPROVAL: 'Awaiting approval',
  APPROVED: 'Approved',
  IN_PROGRESS: 'In progress',
  READY_FOR_PICKUP: 'Ready for pickup',
  COMPLETED: 'Completed',
  CANCELLED: 'Cancelled',
}

export const NEXT_ACTION: Record<RepairJobStatus, string> = {
  INTAKE: 'Begin diagnosis',
  DIAGNOSING: 'Prepare an estimate',
  AWAITING_APPROVAL: 'Follow up on approval',
  APPROVED: 'Start repair',
  IN_PROGRESS: 'Finish repair',
  READY_FOR_PICKUP: 'Complete pickup',
  COMPLETED: 'No action needed',
  CANCELLED: 'No action needed',
}
