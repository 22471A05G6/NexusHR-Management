import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  ArrowDownToLine,
  ArrowRight,
  ArrowUpRight,
  CalendarDays,
  ChartNoAxesCombined,
  Check,
  CircleDollarSign,
  Clock3,
  Download,
  Pencil,
  Plus,
  Search,
  Trash2,
  UsersRound,
  X,
} from 'lucide-react'
import { useMemo, useState, type FormEvent, type ReactNode } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import { Empty, ErrorText, Field, Form, Loading, Modal, PageTitle, Panel, QueryError, Status, SubmitButton } from '../components/Ui'
import { api, apiResponse, jsonBody } from '../lib/api'
import { formatCurrency, formatDate } from '../lib/format'

interface PageResult<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

interface Employee {
  id: number
  firstName: string
  lastName: string
  email: string
  phone?: string
  designation?: string
  salary?: number
  joiningDate?: string
  status?: string
  departmentId?: number
  departmentName?: string
  role?: string
}

interface EmployeeDirectoryItem {
  id: number
  firstName: string
  lastName: string
  designation?: string
  departmentName: string
  status: string
}

interface Department {
  id: number
  name: string
  description?: string
}

interface Attendance {
  id: number
  employeeId: number
  employeeName: string
  date: string
  checkIn?: string
  checkOut?: string
  workedMinutes?: number
  status: string
}

interface AttendanceSummary {
  date?: string
  totalActiveEmployees: number
  checkedIn: number
  present: number
  late: number
  halfDay: number
  notCheckedIn: number
  holidayName?: string | null
  records: Attendance[]
}

interface WorkforceInsights {
  activeEmployees: number
  checkedInToday: number
  attendanceRatePercent: number
  pendingLeaveRequests: number
  completedReviewCycles: number
  averageFinalScore: number | null
  feedbackEngagementIndex: number | null
}

interface LeaveRecord {
  id: number
  employeeName: string
  type: string
  startDate: string
  endDate: string
  days: number
  reason: string
  status: string
  reviewedBy?: string
  reviewComment?: string
}

interface LeaveBalance {
  year: number
  balances: { type: string; entitled: number; approved: number; pending: number; remaining: number }[]
}

interface Payslip {
  id: number
  employeeName: string
  department?: string
  designation?: string
  year: number
  month: number
  netSalary: number
  grossSalary?: number
  generatedAt?: string
}

interface Review {
  id: number
  employeeId: number
  employeeName: string
  period: string
  status: string
  finalScore?: number
  summary?: string
  completionNotes?: string
  submittedAt?: string
  completedAt?: string
  goals?: { id: number; title: string; weight: number; rating?: number }[]
}

interface FeedbackSummary {
  period: string
  averageRating: number
  responses: number
  comments: string[]
}

interface Holiday {
  id: number
  date: string
  name: string
}

function getError(error: unknown) {
  return error instanceof Error ? error.message : 'Something went wrong. Please try again.'
}

function businessToday() {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Kolkata',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).formatToParts(new Date())
  const part = (type: string) => parts.find((value) => value.type === type)?.value || ''
  return `${part('year')}-${part('month')}-${part('day')}`
}

function StatCard({
  label,
  value,
  detail,
  icon,
  tint = 'blue',
}: {
  label: string
  value: string | number
  detail: string
  icon: ReactNode
  tint?: string
}) {
  return (
    <div className="stat-card">
      <div className={`stat-icon tint-${tint}`}>{icon}</div>
      <p className="stat-label">{label}</p>
      <p className="stat-value">{value}</p>
      <p className="stat-detail">{detail}</p>
    </div>
  )
}

function Table({
  headers,
  children,
}: {
  headers: string[]
  children: ReactNode
}) {
  return (
    <div className="overflow-x-auto">
      <table className="data-table">
        <thead><tr>{headers.map((header) => <th key={header}>{header}</th>)}</tr></thead>
        <tbody>{children}</tbody>
      </table>
    </div>
  )
}

function ErrorBlock({ error }: { error: unknown }) {
  return <QueryError message={getError(error)} />
}

function ModalField({ label, children }: { label: string; children: ReactNode }) {
  return <Field label={label}>{children}</Field>
}

export function DashboardPage() {
  const { permissions, session } = useAuth()
  const canViewEmployees = permissions.includes('VIEW_EMPLOYEE')
  const canViewAllAttendance = permissions.includes('VIEW_ALL_ATTENDANCE')
  const canViewHolidays = permissions.includes('VIEW_HOLIDAY')
  const employees = useQuery({
    queryKey: ['employees', 'dashboard'],
    queryFn: () => api<PageResult<Employee>>('/api/employees?page=0&size=100'),
    enabled: canViewEmployees,
  })
  const attendance = useQuery({
    queryKey: ['attendance', 'today'],
    queryFn: () => api<AttendanceSummary>('/api/attendance/today'),
    enabled: canViewAllAttendance,
  })
  const holidays = useQuery({
    queryKey: ['holidays', new Date().getFullYear()],
    queryFn: () => api<Holiday[]>(`/api/holidays?year=${new Date().getFullYear()}`),
    enabled: canViewHolidays,
  })
  const insights = useQuery({
    queryKey: ['analytics', 'summary'],
    queryFn: () => api<WorkforceInsights>('/api/analytics/summary'),
    enabled: permissions.includes('VIEW_ANALYTICS'),
  })
  const today = businessToday()
  const nextHoliday = holidays.data?.find((holiday) => holiday.date >= today)
  const recentEmployees = employees.data?.content.slice(0, 5) || []

  return (
    <>
      <PageTitle title="Good to see you" description="A clear view of what's happening across your people operations." />
      <div className="welcome-banner">
        <div>
          <span className="welcome-tag">YOUR WORKSPACE</span>
          <h2>Make room for great work.</h2>
          <p>Manage your people, stay on top of the details, and keep moving forward.</p>
        </div>
        <div className="welcome-art" aria-hidden="true"><div className="art-ring art-ring-one" /><div className="art-ring art-ring-two" /><div className="art-spark">✦</div></div>
      </div>

      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {canViewEmployees && (
          <StatCard label="Team members" value={employees.data?.totalElements ?? (employees.isLoading ? '—' : '—')} detail="Across your organization" icon={<UsersRound size={20} />} tint="violet" />
        )}
        {canViewAllAttendance && (
          <StatCard label="Checked in today" value={attendance.data?.checkedIn ?? '—'} detail={`${attendance.data?.notCheckedIn ?? '—'} team members not checked in`} icon={<Clock3 size={20} />} tint="green" />
        )}
        {permissions.includes('APPROVE_LEAVE') && (
          <PendingLeaveStat />
        )}
        {canViewHolidays && (
            <StatCard label={nextHoliday?.date === today ? "Today's holiday" : 'Next holiday'} value={nextHoliday?.name || 'No upcoming holidays'} detail={nextHoliday ? formatDate(nextHoliday.date) : 'Add holidays to your calendar'} icon={<CalendarDays size={20} />} tint="amber" />
        )}
        {!canViewEmployees && !canViewAllAttendance && !canViewHolidays && (
          <StatCard label="Your access" value={session?.role || 'Employee'} detail="Your workspace is ready" icon={<UsersRound size={20} />} tint="blue" />
        )}
      </div>

      <div className="mt-5 grid gap-5 xl:grid-cols-[1.4fr_1fr]">
        <Panel>
          <div className="panel-heading">
            <div><h2 className="panel-title">Your team</h2><p className="panel-subtitle">A snapshot of the people in your organization</p></div>
            {canViewEmployees && <Link to="/employees" className="text-link">View directory <ArrowRight size={14} /></Link>}
          </div>
          {employees.isLoading && <Loading label="Loading your team" />}
          {employees.isError && <div className="p-5"><ErrorBlock error={employees.error} /></div>}
          {employees.data && recentEmployees.length === 0 && <Empty>No employee records found.</Empty>}
          {recentEmployees.length > 0 && (
            <Table headers={['EMPLOYEE', 'DEPARTMENT', 'STATUS']}>
              {recentEmployees.map((employee) => (
                <tr key={employee.id}>
                  <td><div className="flex items-center gap-3"><span className="person-avatar">{employee.firstName?.slice(0, 1)}{employee.lastName?.slice(0, 1)}</span><div><p className="font-medium text-slate-800">{employee.firstName} {employee.lastName}</p><p className="text-xs text-slate-400">{employee.designation || employee.email}</p></div></div></td>
                  <td>{employee.departmentName || '—'}</td>
                  <td><Status value={employee.status} /></td>
                </tr>
              ))}
            </Table>
          )}
        </Panel>
        <Panel>
          <div className="panel-heading">
            <div><h2 className="panel-title">Today at a glance</h2><p className="panel-subtitle">Daily attendance overview</p></div>
            <span className="date-chip">{new Intl.DateTimeFormat(undefined, { month: 'short', day: 'numeric' }).format(new Date())}</span>
          </div>
          {!canViewAllAttendance && <div className="px-5 py-12 text-center text-sm text-slate-400">Your attendance details are available on the Attendance page.</div>}
          {canViewAllAttendance && attendance.isLoading && <Loading />}
          {canViewAllAttendance && attendance.isError && <div className="p-5"><ErrorBlock error={attendance.error} /></div>}
          {attendance.data && (
            <div className="p-5">
              <div className="attendance-total"><span>{attendance.data.checkedIn}</span><small>of {attendance.data.totalActiveEmployees} team members checked in</small></div>
              <div className="progress-track"><div style={{ width: `${attendance.data.totalActiveEmployees ? Math.min(100, attendance.data.checkedIn / attendance.data.totalActiveEmployees * 100) : 0}%` }} /></div>
              <div className="mt-5 grid grid-cols-2 gap-3">
                <div className="mini-stat"><span>Present</span><strong>{attendance.data.present}</strong></div>
                <div className="mini-stat"><span>Late</span><strong>{attendance.data.late}</strong></div>
                <div className="mini-stat"><span>Half day</span><strong>{attendance.data.halfDay}</strong></div>
                <div className="mini-stat"><span>Not checked in</span><strong>{attendance.data.notCheckedIn}</strong></div>
              </div>
            </div>
          )}
        </Panel>
      </div>
      {permissions.includes('VIEW_ANALYTICS') && (
        <Panel className="mt-5">
          <div className="panel-heading">
            <div>
              <h2 className="panel-title">Workforce indicators</h2>
              <p className="panel-subtitle">Explainable operational metrics based on current HR records</p>
            </div>
          </div>
          {insights.isLoading && <Loading label="Loading workforce indicators" />}
          {insights.isError && <div className="p-5"><ErrorBlock error={insights.error} /></div>}
          {insights.data && (
            <div className="grid gap-3 p-5 sm:grid-cols-2 xl:grid-cols-3">
              <StatCard label="Active employees" value={insights.data.activeEmployees} detail="Employees whose start date has arrived" icon={<UsersRound size={20} />} tint="violet" />
              <StatCard label="Attendance today" value={`${insights.data.attendanceRatePercent.toFixed(1)}%`} detail={`${insights.data.checkedInToday} checked in` } icon={<Clock3 size={20} />} tint="green" />
              <StatCard label="Pending leave" value={insights.data.pendingLeaveRequests} detail="Requests awaiting a decision" icon={<CalendarDays size={20} />} tint="amber" />
              <StatCard label="Completed reviews" value={insights.data.completedReviewCycles} detail="Completed performance review cycles" icon={<ChartNoAxesCombined size={20} />} tint="blue" />
              <StatCard label="Average final score" value={insights.data.averageFinalScore?.toFixed(2) ?? '—'} detail="Weighted completed-review score out of 5" icon={<ArrowUpRight size={20} />} tint="green" />
              <StatCard label="Feedback index" value={insights.data.feedbackEngagementIndex == null ? '—' : `${insights.data.feedbackEngagementIndex.toFixed(1)} / 100`} detail="Average submitted feedback rating, scaled to 100" icon={<Check size={20} />} tint="violet" />
              <p className="text-xs leading-5 text-slate-400 sm:col-span-2 xl:col-span-3">
                These are descriptive indicators, not validated attrition predictions or a skills-gap assessment. No individual employment decisions should be based on this feedback index.
              </p>
            </div>
          )}
        </Panel>
      )}
    </>
  )
}

function PendingLeaveStat() {
  const pending = useQuery({
    queryKey: ['leaves', 'pending', 'dashboard'],
    queryFn: () => api<PageResult<LeaveRecord>>('/api/leaves?status=PENDING&page=0&size=100'),
  })
  return <StatCard label="Pending leave requests" value={pending.data?.totalElements ?? '—'} detail="Waiting for your review" icon={<CalendarDays size={20} />} tint="amber" />
}

export function EmployeesPage() {
  const { permissions } = useAuth()
  const [search, setSearch] = useState('')
  const [dialog, setDialog] = useState(false)
  const [editingEmployee, setEditingEmployee] = useState<Employee | null>(null)
  const [notice, setNotice] = useState('')
  const canCreate = permissions.includes('CREATE_EMPLOYEE')
  const canEdit = permissions.includes('UPDATE_EMPLOYEE')
  const canDelete = permissions.includes('DELETE_EMPLOYEE')
  const queryClient = useQueryClient()
  const employees = useQuery({
    queryKey: ['employees', search],
    queryFn: () => api<PageResult<Employee>>(`/api/employees?page=0&size=50${search ? `&search=${encodeURIComponent(search)}` : ''}`),
  })
  const departments = useQuery({ queryKey: ['departments'], queryFn: () => api<Department[]>('/api/departments') })
  const remove = useMutation({
    mutationFn: (id: number) => api<void>(`/api/employees/${id}`, { method: 'DELETE' }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['employees'] }),
  })

  return (
    <>
      <PageTitle
        title="Employees"
        description="A complete directory of your people and their roles."
        action={canCreate && <button className="button-primary" onClick={() => setDialog(true)}><Plus size={17} /> Add employee</button>}
      />
      <Panel>
        <div className="panel-heading flex-wrap">
          <div><h2 className="panel-title">People directory</h2><p className="panel-subtitle">{employees.data?.totalElements ?? '—'} team members</p></div>
          <label className="search-field"><Search size={16} /><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search employees" /></label>
        </div>
        {employees.isLoading && <Loading />}
        {employees.isError && <div className="p-5"><ErrorBlock error={employees.error} /></div>}
        {employees.data?.content.length === 0 && <Empty>No employees matched your search.</Empty>}
        {employees.data && employees.data.content.length > 0 && (
          <Table headers={['EMPLOYEE', 'DEPARTMENT', 'DESIGNATION', 'JOINED', 'STATUS', ...(canDelete || canEdit ? ['ACTIONS'] : [])]}>
            {employees.data.content.map((employee) => (
              <tr key={employee.id}>
                <td><div className="flex items-center gap-3"><span className="person-avatar">{employee.firstName?.slice(0, 1)}{employee.lastName?.slice(0, 1)}</span><div><p className="font-medium text-slate-800">{employee.firstName} {employee.lastName}</p><p className="text-xs text-slate-400">{employee.email}</p></div></div></td>
                <td>{employee.departmentName || '—'}</td>
                <td>{employee.designation || '—'}</td>
                <td>{formatDate(employee.joiningDate)}</td>
                <td><Status value={employee.status} /></td>
                {(canDelete || canEdit) && <td><div className="flex items-center gap-1">
                  {canEdit && <button className="icon-button" aria-label={`Edit ${employee.firstName} ${employee.lastName}`} onClick={() => { setNotice(''); setEditingEmployee(employee) }}><Pencil size={15} /></button>}
                  {canDelete && <button className="icon-button text-slate-400 hover:text-rose-600" aria-label={`Delete ${employee.firstName}`} disabled={remove.isPending} onClick={() => {
                    if (window.confirm(`Delete ${employee.firstName} ${employee.lastName}?`)) remove.mutate(employee.id)
                  }}><Trash2 size={16} /></button>}
                </div></td>}
              </tr>
            ))}
          </Table>
        )}
        {remove.isError && <div className="p-4"><ErrorBlock error={remove.error} /></div>}
      </Panel>
      {dialog && (
        <Modal title="Add team member" onClose={() => setDialog(false)}>
          <EmployeeForm
            departments={departments.data || []}
            pending={!departments.data && departments.isLoading}
            error={notice}
            onSubmit={async (payload) => {
              setNotice('')
              try {
                await api<Employee>('/api/employees', { method: 'POST', body: jsonBody(payload) })
                await queryClient.invalidateQueries({ queryKey: ['employees'] })
                setDialog(false)
              } catch (reason) { setNotice(getError(reason)) }
            }}
          />
        </Modal>
      )}
      {editingEmployee && <Modal title="Edit employee details" onClose={() => setEditingEmployee(null)}>
        <EmployeeEditForm
          employee={editingEmployee}
          departments={departments.data || []}
          error={notice}
          onSubmit={async (payload) => {
            setNotice('')
            try {
              await api<Employee>(`/api/employees/${editingEmployee.id}`, { method: 'PUT', body: jsonBody(payload) })
              await queryClient.invalidateQueries({ queryKey: ['employees'] })
              setEditingEmployee(null)
            } catch (reason) { setNotice(getError(reason)) }
          }}
        />
      </Modal>}
    </>
  )
}

function EmployeeEditForm({
  employee,
  departments,
  error,
  onSubmit,
}: {
  employee: Employee
  departments: Department[]
  error: string
  onSubmit: (payload: Record<string, unknown>) => Promise<void>
}) {
  const [form, setForm] = useState({
    firstName: employee.firstName,
    lastName: employee.lastName,
    phone: employee.phone || '',
    designation: employee.designation || '',
    salary: String(employee.salary || ''),
    joiningDate: employee.joiningDate || '',
    departmentId: String(employee.departmentId || ''),
    status: employee.status === 'ONBOARDING_PENDING' ? 'ACTIVE' : employee.status || 'ACTIVE',
  })

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    await onSubmit({ ...form, salary: Number(form.salary), departmentId: Number(form.departmentId) })
  }

  return (
    <Form onSubmit={submit}>
      <div className="grid gap-4 sm:grid-cols-2">
        <ModalField label="First name"><input className="field-input" required value={form.firstName} onChange={(event) => setForm({ ...form, firstName: event.target.value })} /></ModalField>
        <ModalField label="Last name"><input className="field-input" required value={form.lastName} onChange={(event) => setForm({ ...form, lastName: event.target.value })} /></ModalField>
        <ModalField label="Work email"><input className="field-input bg-slate-50" value={employee.email} readOnly /></ModalField>
        <ModalField label="Designation"><input className="field-input" value={form.designation} onChange={(event) => setForm({ ...form, designation: event.target.value })} placeholder="Add a designation" /></ModalField>
        <ModalField label="Phone"><input className="field-input" value={form.phone} onChange={(event) => setForm({ ...form, phone: event.target.value })} /></ModalField>
        <ModalField label="Salary"><input className="field-input" type="number" min="1" required value={form.salary} onChange={(event) => setForm({ ...form, salary: event.target.value })} /></ModalField>
        <ModalField label="Joining date"><input className="field-input" type="date" required value={form.joiningDate} onChange={(event) => setForm({ ...form, joiningDate: event.target.value })} /></ModalField>
        <ModalField label="Department">
          <select className="field-input" required value={form.departmentId} onChange={(event) => setForm({ ...form, departmentId: event.target.value })}>
            <option value="">Select department</option>{departments.map((department) => <option key={department.id} value={department.id}>{department.name}</option>)}
          </select>
        </ModalField>
        <ModalField label="Employment status">
          <select className="field-input" value={form.status} onChange={(event) => setForm({ ...form, status: event.target.value })}>
            <option value="ACTIVE">Active</option>
            <option value="INACTIVE">Inactive</option>
          </select>
        </ModalField>
      </div>
      <p className="text-xs leading-5 text-slate-400">Future joining dates show as onboarding pending and automatically show as active on the start date. New joiners cannot sign in before then.</p>
      {error && <ErrorText message={error} />}
      <SubmitButton>Save changes</SubmitButton>
    </Form>
  )
}

function EmployeeForm({
  departments,
  pending,
  error,
  onSubmit,
}: {
  departments: Department[]
  pending: boolean
  error: string
  onSubmit: (payload: Record<string, unknown>) => Promise<void>
}) {
  const [form, setForm] = useState({ firstName: '', lastName: '', email: '', password: '', phone: '', designation: '', salary: '', joiningDate: '', departmentId: '', role: 'EMPLOYEE' })
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    await onSubmit({ ...form, salary: Number(form.salary), departmentId: Number(form.departmentId) })
  }
  return (
    <Form onSubmit={submit}>
      <div className="grid gap-4 sm:grid-cols-2">
        <ModalField label="First name"><input className="field-input" required value={form.firstName} onChange={(event) => setForm({ ...form, firstName: event.target.value })} /></ModalField>
        <ModalField label="Last name"><input className="field-input" required value={form.lastName} onChange={(event) => setForm({ ...form, lastName: event.target.value })} /></ModalField>
        <ModalField label="Work email"><input className="field-input" required type="email" value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} /></ModalField>
        <ModalField label="Temporary password"><input className="field-input" required type="password" minLength={8} value={form.password} onChange={(event) => setForm({ ...form, password: event.target.value })} /></ModalField>
        <ModalField label="Designation"><input className="field-input" value={form.designation} onChange={(event) => setForm({ ...form, designation: event.target.value })} /></ModalField>
        <ModalField label="Phone"><input className="field-input" value={form.phone} onChange={(event) => setForm({ ...form, phone: event.target.value })} /></ModalField>
        <ModalField label="Salary"><input className="field-input" type="number" min="1" required value={form.salary} onChange={(event) => setForm({ ...form, salary: event.target.value })} /></ModalField>
        <ModalField label="Joining date"><input className="field-input" type="date" required value={form.joiningDate} onChange={(event) => setForm({ ...form, joiningDate: event.target.value })} /></ModalField>
        <ModalField label="Department">
          <select className="field-input" required value={form.departmentId} onChange={(event) => setForm({ ...form, departmentId: event.target.value })}>
            <option value="">Select department</option>{departments.map((department) => <option key={department.id} value={department.id}>{department.name}</option>)}
          </select>
        </ModalField>
        <ModalField label="Role">
          <select className="field-input" value={form.role} onChange={(event) => setForm({ ...form, role: event.target.value })}>
            {['EMPLOYEE', 'HR', 'ADMIN'].map((role) => <option key={role} value={role}>{role}</option>)}
          </select>
        </ModalField>
      </div>
      {pending && <p className="text-xs text-slate-400">Loading departments…</p>}
      {error && <ErrorText message={error} />}
      <SubmitButton>Save employee</SubmitButton>
    </Form>
  )
}

export function DepartmentsPage() {
  const { permissions } = useAuth()
  const canManage = permissions.includes('CREATE_EMPLOYEE')
  const canDelete = permissions.includes('DELETE_EMPLOYEE')
  const [dialog, setDialog] = useState(false)
  const [selectedDepartment, setSelectedDepartment] = useState<Department | null>(null)
  const [error, setError] = useState('')
  const queryClient = useQueryClient()
  const departments = useQuery({ queryKey: ['departments'], queryFn: () => api<Department[]>('/api/departments') })
  const remove = useMutation({
    mutationFn: (id: number) => api<void>(`/api/departments/${id}`, { method: 'DELETE' }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['departments'] }),
  })
  return (
    <>
      <PageTitle title="Departments" description="Organize teams and keep ownership clear." action={canManage && <button className="button-primary" onClick={() => setDialog(true)}><Plus size={17} /> Add department</button>} />
      {departments.isLoading && <Panel><Loading /></Panel>}
      {departments.isError && <ErrorBlock error={departments.error} />}
      {departments.data && departments.data.length === 0 && <Panel><Empty>No departments yet. Create one to organize your directory.</Empty></Panel>}
      {departments.data && departments.data.length > 0 && (
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          {departments.data.map((department, index) => (
            <Panel key={department.id} className="department-card">
              <div className="flex items-start justify-between">
                <div className={`department-icon department-icon-${index % 4}`}><UsersRound size={20} /></div>
                {canDelete && <button className="icon-button text-slate-400 hover:text-rose-600" aria-label={`Delete ${department.name}`} onClick={() => {
                  if (window.confirm(`Delete ${department.name}?`)) remove.mutate(department.id)
                }}><Trash2 size={16} /></button>}
              </div>
              <h2 className="mt-5 text-lg font-semibold text-slate-900">{department.name}</h2>
              <p className="mt-1 min-h-10 text-sm leading-5 text-slate-500">{department.description || 'No description provided.'}</p>
              <div className="mt-4 flex items-center justify-between border-t border-slate-100 pt-4 text-xs text-slate-400">
                <span>Department</span>
                <button className="flex items-center gap-1 font-medium text-slate-600 hover:text-violet-700" onClick={() => setSelectedDepartment(department)}>
                  View team <ArrowUpRight size={13} />
                </button>
              </div>
            </Panel>
          ))}
        </div>
      )}
      {remove.isError && <div className="mt-4"><ErrorBlock error={remove.error} /></div>}
      {dialog && <Modal title="Create department" onClose={() => setDialog(false)}>
        <DepartmentForm error={error} onSubmit={async (payload) => {
          setError('')
          try {
            await api<Department>('/api/departments', { method: 'POST', body: jsonBody(payload) })
            await queryClient.invalidateQueries({ queryKey: ['departments'] })
            setDialog(false)
          } catch (reason) { setError(getError(reason)) }
        }} />
      </Modal>}
      {selectedDepartment && <DepartmentDetailsModal department={selectedDepartment} onClose={() => setSelectedDepartment(null)} />}
    </>
  )
}

function DepartmentDetailsModal({ department, onClose }: { department: Department; onClose: () => void }) {
  const [page, setPage] = useState(0)
  const members = useQuery({
    queryKey: ['departments', department.id, 'members', page],
    queryFn: () => api<PageResult<EmployeeDirectoryItem>>(`/api/employees/department/${department.id}?page=${page}&size=20`),
  })

  return (
    <Modal title={`${department.name} team`} onClose={onClose}>
      <p className="mb-4 text-sm text-slate-500">{department.description || 'Employees assigned to this department.'}</p>
      {members.isLoading && <Loading label="Loading department members" />}
      {members.isError && <ErrorBlock error={members.error} />}
      {members.data?.content.length === 0 && <Empty>No employees are assigned to this department yet.</Empty>}
      {members.data && members.data.content.length > 0 && (
        <>
          <div className="mb-3 text-xs text-slate-400">{members.data.totalElements} {members.data.totalElements === 1 ? 'team member' : 'team members'}</div>
          <div className="divide-y divide-slate-100">
            {members.data.content.map((employee) => (
              <div key={employee.id} className="flex items-center gap-3 py-3">
                <span className="person-avatar">{employee.firstName.slice(0, 1)}{employee.lastName.slice(0, 1)}</span>
                <div className="min-w-0 flex-1">
                  <p className="truncate text-sm font-medium text-slate-800">{employee.firstName} {employee.lastName}</p>
                  <p className="truncate text-xs text-slate-400">{employee.designation || 'Team member'}</p>
                </div>
                <Status value={employee.status} />
              </div>
            ))}
          </div>
          {members.data.totalPages > 1 && (
            <div className="mt-4 flex items-center justify-between border-t border-slate-100 pt-4">
              <span className="text-xs text-slate-400">Page {members.data.page + 1} of {members.data.totalPages}</span>
              <div className="flex gap-2">
                <button className="button-secondary" disabled={page === 0} onClick={() => setPage((current) => current - 1)}>Previous</button>
                <button className="button-secondary" disabled={page + 1 >= members.data.totalPages} onClick={() => setPage((current) => current + 1)}>Next</button>
              </div>
            </div>
          )}
        </>
      )}
    </Modal>
  )
}

function DepartmentForm({ error, onSubmit }: { error: string; onSubmit: (payload: object) => Promise<void> }) {
  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  return <Form onSubmit={(event) => { event.preventDefault(); void onSubmit({ name, description }) }}>
    <ModalField label="Department name"><input className="field-input" required maxLength={100} value={name} onChange={(event) => setName(event.target.value)} /></ModalField>
    <ModalField label="Description"><textarea className="field-input min-h-24 resize-y" maxLength={255} value={description} onChange={(event) => setDescription(event.target.value)} /></ModalField>
    {error && <ErrorText message={error} />}<SubmitButton>Create department</SubmitButton>
  </Form>
}

export function AttendancePage() {
  const { permissions } = useAuth()
  const queryClient = useQueryClient()
  const canViewAll = permissions.includes('VIEW_ALL_ATTENDANCE')
  const canMark = permissions.includes('MARK_ATTENDANCE')
  const [actionError, setActionError] = useState('')
  const records = useQuery({
    queryKey: ['attendance', canViewAll ? 'all' : 'mine'],
    queryFn: () => api<PageResult<Attendance>>(canViewAll ? '/api/attendance?page=0&size=50' : '/api/attendance/me?page=0&size=50'),
  })
  const holidays = useQuery({
    queryKey: ['holidays', new Date().getFullYear()],
    queryFn: () => api<Holiday[]>(`/api/holidays?year=${new Date().getFullYear()}`),
  })
  const summary = useQuery({
    queryKey: ['attendance', 'today'],
    queryFn: () => api<AttendanceSummary>('/api/attendance/today'),
    enabled: canViewAll,
  })
  const mark = useMutation({
    mutationFn: (direction: 'check-in' | 'check-out') => api<Attendance>(`/api/attendance/${direction}`, { method: 'POST' }),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['attendance'] })
      setActionError('')
    },
    onError: (error) => setActionError(getError(error)),
  })
  const today = businessToday()
  const todayHoliday = holidays.data?.find((holiday) => holiday.date === today)
  const holidayName = summary.data?.holidayName || todayHoliday?.name

  return (
    <>
      <PageTitle
        title="Attendance"
        description={canViewAll ? 'Monitor attendance and check-ins across your organization.' : 'Keep track of your workday and attendance history.'}
        action={canMark && <div className="flex gap-2">
          <button className="button-secondary" disabled={mark.isPending} onClick={() => mark.mutate('check-in')}><Check size={16} /> Check in</button>
          <button className="button-primary" disabled={mark.isPending} onClick={() => mark.mutate('check-out')}><ArrowRight size={16} /> Check out</button>
        </div>}
      />
      {holidayName && (
        <div className="holiday-banner mb-5" role="status">
          <span className="holiday-banner-icon"><CalendarDays size={18} /></span>
          <div><p className="font-semibold">{holidayName} · Today is a company holiday</p><p className="mt-1 text-xs opacity-80">Attendance is not expected today. If you are working, you can still check in; it will not be marked late.</p></div>
        </div>
      )}
      {actionError && <div className="mb-4"><QueryError message={actionError} /></div>}
      {canViewAll && summary.isError && <div className="mb-4"><ErrorBlock error={summary.error} /></div>}
      {canViewAll && summary.data && (
        <div className="mb-5 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <StatCard label="Team attendance" value={`${summary.data.checkedIn}/${summary.data.totalActiveEmployees}`} detail="Checked in today" icon={<UsersRound size={20} />} tint="violet" />
          <StatCard label="Present" value={summary.data.present} detail="On time today" icon={<Check size={20} />} tint="green" />
          <StatCard label="Late arrivals" value={summary.data.late} detail="Arrived after start time" icon={<Clock3 size={20} />} tint="amber" />
          <StatCard label="Not checked in" value={summary.data.notCheckedIn} detail="No check-in recorded" icon={<X size={20} />} tint="rose" />
        </div>
      )}
      <Panel>
        <div className="panel-heading">
          <div><h2 className="panel-title">{canViewAll ? 'Attendance records' : 'Your attendance history'}</h2><p className="panel-subtitle">Recent workday check-ins and hours</p></div>
          <span className="date-chip">{records.data?.totalElements ?? '—'} records</span>
        </div>
        {records.isLoading && <Loading />}
        {records.isError && <div className="p-5"><ErrorBlock error={records.error} /></div>}
        {records.data?.content.length === 0 && <Empty>No attendance records to show yet.</Empty>}
        {records.data && records.data.content.length > 0 && (
          <Table headers={[...(canViewAll ? ['EMPLOYEE'] : []), 'DATE', 'CHECK IN', 'CHECK OUT', 'HOURS', 'STATUS']}>
            {records.data.content.map((record) => (
              <tr key={record.id}>
                {canViewAll && <td className="font-medium text-slate-800">{record.employeeName}</td>}
                <td>{formatDate(record.date)}</td><td>{record.checkIn ? new Date(record.checkIn).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : '—'}</td>
                <td>{record.checkOut ? new Date(record.checkOut).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : '—'}</td>
                <td>{record.workedMinutes == null ? '—' : `${Math.floor(record.workedMinutes / 60)}h ${record.workedMinutes % 60}m`}</td>
                <td><Status value={record.status} /></td>
              </tr>
            ))}
          </Table>
        )}
      </Panel>
    </>
  )
}

export function LeavesPage() {
  const { permissions } = useAuth()
  const canApply = permissions.includes('APPLY_LEAVE')
  const canApprove = permissions.includes('APPROVE_LEAVE')
  const canCancel = canApply
  const [dialog, setDialog] = useState(false)
  const [formError, setFormError] = useState('')
  const queryClient = useQueryClient()
  const balance = useQuery({
    queryKey: ['leave-balance'],
    queryFn: () => api<LeaveBalance>('/api/leaves/balance'),
    enabled: canApply,
  })
  const mine = useQuery({
    queryKey: ['leaves', 'mine'],
    queryFn: () => api<PageResult<LeaveRecord>>('/api/leaves/me?page=0&size=50'),
    enabled: canApply,
  })
  const all = useQuery({
    queryKey: ['leaves', 'all'],
    queryFn: () => api<PageResult<LeaveRecord>>('/api/leaves?status=PENDING&page=0&size=50'),
    enabled: canApprove,
  })
  const review = useMutation({
    mutationFn: ({ id, approved }: { id: number; approved: boolean }) =>
      api<LeaveRecord>(`/api/leaves/${id}/${approved ? 'approve' : 'reject'}`, { method: 'PUT', body: jsonBody({}) }),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['leaves'] })
      await queryClient.invalidateQueries({ queryKey: ['leave-balance'] })
    },
  })
  const cancel = useMutation({
    mutationFn: (id: number) => api<LeaveRecord>(`/api/leaves/${id}/cancel`, { method: 'PUT' }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['leaves'] }),
  })

  return (
    <>
      <PageTitle title="Leave management" description="Plan time away and keep leave requests moving." action={canApply && <button className="button-primary" onClick={() => setDialog(true)}><Plus size={17} /> Request leave</button>} />
      {canApply && balance.data && (
        <div className="mb-5 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          {balance.data.balances.map((item) => <StatCard key={item.type} label={`${item.type} leave`} value={item.remaining} detail={`${item.entitled} days entitled · ${item.pending} pending`} icon={<CalendarDays size={20} />} tint="blue" />)}
        </div>
      )}
      {canApply && balance.isError && <div className="mb-4"><ErrorBlock error={balance.error} /></div>}
      {canApply && balance.isLoading && <Panel><Loading label="Loading leave balance" /></Panel>}
      {canApprove && (
        <Panel className="mb-5">
          <div className="panel-heading"><div><h2 className="panel-title">Requests to review</h2><p className="panel-subtitle">Pending decisions from your team</p></div><span className="status status-amber">{all.data?.totalElements ?? '—'} pending</span></div>
          {all.isLoading && <Loading />}
          {all.isError && <div className="p-5"><ErrorBlock error={all.error} /></div>}
          {all.data?.content.length === 0 && <Empty>No leave requests are waiting for review.</Empty>}
          {all.data && all.data.content.length > 0 && (
            <Table headers={['EMPLOYEE', 'LEAVE TYPE', 'DATES', 'DAYS', 'REASON', 'ACTIONS']}>
              {all.data.content.map((leave) => <tr key={leave.id}>
                <td className="font-medium text-slate-800">{leave.employeeName}</td><td>{leave.type}</td><td>{formatDate(leave.startDate)} – {formatDate(leave.endDate)}</td><td>{leave.days}</td><td className="max-w-48 truncate">{leave.reason}</td>
                <td><div className="flex gap-2">
                  <button className="button-small button-small-green" disabled={review.isPending} onClick={() => review.mutate({ id: leave.id, approved: true })}>Approve</button>
                  <button className="button-small button-small-red" disabled={review.isPending} onClick={() => review.mutate({ id: leave.id, approved: false })}>Decline</button>
                </div></td>
              </tr>)}
            </Table>
          )}
          {review.isError && <div className="p-4"><ErrorBlock error={review.error} /></div>}
        </Panel>
      )}
      {canApply && (
        <Panel>
          <div className="panel-heading"><div><h2 className="panel-title">My requests</h2><p className="panel-subtitle">Your submitted time-off requests</p></div></div>
          {mine.isLoading && <Loading />}
          {mine.isError && <div className="p-5"><ErrorBlock error={mine.error} /></div>}
          {mine.data?.content.length === 0 && <Empty>You haven't submitted a leave request yet.</Empty>}
          {mine.data && mine.data.content.length > 0 && (
            <Table headers={['TYPE', 'DATES', 'DAYS', 'REASON', 'STATUS', '']}>
              {mine.data.content.map((leave) => <tr key={leave.id}>
                <td className="font-medium text-slate-800">{leave.type}</td><td>{formatDate(leave.startDate)} – {formatDate(leave.endDate)}</td><td>{leave.days}</td><td className="max-w-48 truncate">{leave.reason}</td><td><Status value={leave.status} /></td>
                <td>{canCancel && leave.status === 'PENDING' && <button className="button-small button-small-red" disabled={cancel.isPending} onClick={() => cancel.mutate(leave.id)}>Cancel</button>}</td>
              </tr>)}
            </Table>
          )}
          {cancel.isError && <div className="p-4"><ErrorBlock error={cancel.error} /></div>}
        </Panel>
      )}
      {dialog && <Modal title="Request time off" onClose={() => setDialog(false)}>
        <LeaveForm error={formError} onSubmit={async (payload) => {
          setFormError('')
          try {
            await api<LeaveRecord>('/api/leaves', { method: 'POST', body: jsonBody(payload) })
            await queryClient.invalidateQueries({ queryKey: ['leaves'] })
            await queryClient.invalidateQueries({ queryKey: ['leave-balance'] })
            setDialog(false)
          } catch (reason) { setFormError(getError(reason)) }
        }} />
      </Modal>}
    </>
  )
}

function LeaveForm({ error, onSubmit }: { error: string; onSubmit: (payload: object) => Promise<void> }) {
  const [type, setType] = useState('ANNUAL')
  const [startDate, setStartDate] = useState('')
  const [endDate, setEndDate] = useState('')
  const [reason, setReason] = useState('')
  return <Form onSubmit={(event) => { event.preventDefault(); void onSubmit({ type, startDate, endDate, reason }) }}>
    <ModalField label="Leave type"><select className="field-input" value={type} onChange={(event) => setType(event.target.value)}>{['ANNUAL', 'SICK', 'CASUAL', 'UNPAID'].map((value) => <option key={value}>{value}</option>)}</select></ModalField>
    <div className="grid gap-4 sm:grid-cols-2">
      <ModalField label="Start date"><input className="field-input" type="date" required value={startDate} onChange={(event) => setStartDate(event.target.value)} /></ModalField>
      <ModalField label="End date"><input className="field-input" type="date" required min={startDate || undefined} value={endDate} onChange={(event) => setEndDate(event.target.value)} /></ModalField>
    </div>
    <ModalField label="Reason"><textarea className="field-input min-h-24 resize-y" required maxLength={255} value={reason} onChange={(event) => setReason(event.target.value)} placeholder="Add a short note for your manager" /></ModalField>
    {error && <ErrorText message={error} />}<SubmitButton>Submit request</SubmitButton>
  </Form>
}

export function PayrollPage() {
  const { permissions } = useAuth()
  const canRun = permissions.includes('RUN_PAYROLL')
  const queryClient = useQueryClient()
  const [year, setYear] = useState(new Date().getFullYear())
  const [month, setMonth] = useState(new Date().getMonth() + 1)
  const [notice, setNotice] = useState('')
  const payroll = useQuery({
    queryKey: ['payroll', canRun ? 'all' : 'mine', year],
    queryFn: () => api<PageResult<Payslip>>(`${canRun ? '/api/payroll' : '/api/payroll/me'}?year=${year}&page=0&size=50`),
  })
  const run = useMutation({
    mutationFn: () => api<{ generated: number; skipped: number }>('/api/payroll/run', { method: 'POST', body: jsonBody({ year, month }) }),
    onSuccess: async (result) => {
      setNotice(`Payroll run completed · ${result.generated} payslips generated · ${result.skipped} skipped.`)
      await queryClient.invalidateQueries({ queryKey: ['payroll'] })
    },
  })

  async function download(path: string, filename: string) {
    setNotice('')
    try {
      const response = await apiResponse(path)
      const file = await response.blob()
      const url = URL.createObjectURL(file)
      const anchor = document.createElement('a')
      anchor.href = url
      anchor.download = filename
      anchor.click()
      URL.revokeObjectURL(url)
    } catch (error) {
      setNotice(getError(error))
    }
  }

  return (
    <>
      <PageTitle title="Payroll" description={canRun ? 'Run payroll and review generated payslips.' : 'Your payslip history and take-home pay.'} />
      {canRun && (
        <Panel className="mb-5">
          <div className="panel-heading flex-wrap">
            <div><h2 className="panel-title">Run payroll</h2><p className="panel-subtitle">Generate payslips for a pay period</p></div>
            <div className="flex flex-wrap items-end gap-3">
              <label className="field-compact"><span>Year</span><input type="number" min="2000" max="2100" value={year} onChange={(event) => setYear(Number(event.target.value))} /></label>
              <label className="field-compact"><span>Month</span><select value={month} onChange={(event) => setMonth(Number(event.target.value))}>{Array.from({ length: 12 }, (_, index) => <option key={index + 1} value={index + 1}>{new Date(2000, index).toLocaleString(undefined, { month: 'long' })}</option>)}</select></label>
              <button className="button-primary" disabled={run.isPending} onClick={() => { setNotice(''); run.mutate() }}><CircleDollarSign size={17} /> {run.isPending ? 'Running…' : 'Run payroll'}</button>
            </div>
          </div>
          {run.isError && <div className="px-5 pb-4"><ErrorBlock error={run.error} /></div>}
        </Panel>
      )}
      {notice && <div className={`mb-4 ${notice.startsWith('Payroll run') ? 'notice-success' : ''}`} role="status">{notice}</div>}
      <Panel>
        <div className="panel-heading">
          <div><h2 className="panel-title">{canRun ? 'Payroll register' : 'My payslips'}</h2><p className="panel-subtitle">Generated payroll records for {year}</p></div>
          {canRun && <button className="button-secondary" onClick={() => void download(`/api/payroll/export?year=${year}&month=${month}`, 'payroll-register.csv')}><Download size={16} /> Export CSV</button>}
        </div>
        {payroll.isLoading && <Loading />}
        {payroll.isError && <div className="p-5"><ErrorBlock error={payroll.error} /></div>}
        {payroll.data?.content.length === 0 && <Empty>No payslips found for {year}.</Empty>}
        {payroll.data && payroll.data.content.length > 0 && (
          <Table headers={[...(canRun ? ['EMPLOYEE'] : []), 'PAY PERIOD', 'DEPARTMENT', 'GROSS PAY', 'NET PAY', 'GENERATED', '']}>
            {payroll.data.content.map((payslip) => <tr key={payslip.id}>
              {canRun && <td><div className="flex items-center gap-3"><span className="person-avatar">{payslip.employeeName?.slice(0, 1)}</span><span className="font-medium text-slate-800">{payslip.employeeName}</span></div></td>}
              <td>{new Date(2000, payslip.month - 1).toLocaleString(undefined, { month: 'long' })} {payslip.year}</td><td>{payslip.department || '—'}</td>
              <td>{formatCurrency(payslip.grossSalary)}</td><td className="font-semibold text-slate-800">{formatCurrency(payslip.netSalary)}</td><td>{formatDate(payslip.generatedAt)}</td>
              <td><button className="button-small button-small-blue" onClick={() => void download(`/api/payroll/${payslip.id}/pdf`, `payslip-${payslip.id}.pdf`)}><ArrowDownToLine size={14} /> PDF</button></td>
            </tr>)}
          </Table>
        )}
      </Panel>
    </>
  )
}

export function PerformancePage() {
  const { permissions, session } = useAuth()
  const canManage = permissions.includes('MANAGE_PERFORMANCE')
  const isHr = session?.role === 'HR'
  const canGiveFeedback = permissions.includes('GIVE_FEEDBACK')
  const queryClient = useQueryClient()
  const [dialog, setDialog] = useState<'review' | 'feedback' | null>(null)
  const [formError, setFormError] = useState('')
  const [notice, setNotice] = useState('')
  const [selectedReview, setSelectedReview] = useState<Review | null>(null)
  const [reviewToRate, setReviewToRate] = useState<Review | null>(null)
  const [feedbackEmployeeId, setFeedbackEmployeeId] = useState('')
  const [recipientSearch, setRecipientSearch] = useState('')
  const reviews = useQuery({
    queryKey: ['performance', canManage ? 'all' : 'mine'],
    queryFn: () => api<PageResult<Review>>(canManage ? '/api/performance/goal-sets?page=0&size=50' : '/api/performance/goal-sets/me?page=0&size=50'),
  })
  const employees = useQuery({
    queryKey: ['employees', 'performance'],
    queryFn: () => api<PageResult<Employee>>('/api/employees?page=0&size=100'),
    enabled: (canManage || canGiveFeedback) && permissions.includes('VIEW_EMPLOYEE'),
  })
  const submissions = useQuery({
    queryKey: ['performance', 'submissions'],
    queryFn: () => api<PageResult<Review>>('/api/performance/goal-sets/submissions?page=0&size=50'),
    enabled: canManage,
  })
  const myAssignedGoals = useQuery({
    queryKey: ['performance', 'my-assigned-goals'],
    queryFn: () => api<PageResult<Review>>('/api/performance/goal-sets/me?page=0&size=50'),
    enabled: canManage && isHr,
  })
  const recipients = useQuery({
    queryKey: ['feedback-recipients', recipientSearch],
    queryFn: () => api<PageResult<EmployeeDirectoryItem>>(
      `/api/performance/feedback/recipients?page=0&size=50${recipientSearch.trim() ? `&search=${encodeURIComponent(recipientSearch.trim())}` : ''}`,
    ),
    enabled: dialog === 'feedback' && canGiveFeedback,
  })
  const feedback = useQuery({
    queryKey: ['performance', 'feedback', feedbackEmployeeId],
    queryFn: () => api<FeedbackSummary[]>(`/api/performance/feedback/${feedbackEmployeeId}`),
    enabled: canManage && feedbackEmployeeId.length > 0,
  })

  return (
    <>
      <PageTitle
        title="Performance"
        description="Celebrate progress, align on goals, and share thoughtful feedback."
        action={<div className="flex gap-2">
          {canGiveFeedback && <button className="button-secondary" onClick={() => { setFormError(''); setNotice(''); setRecipientSearch(''); setDialog('feedback') }}><Plus size={16} /> Give feedback</button>}
          {canManage && <button className="button-primary" onClick={() => { setFormError(''); setNotice(''); setDialog('review') }}><Plus size={16} /> Create review</button>}
        </div>}
      />
      {notice && <div className="notice-success mb-4" role="status">{notice}</div>}
      {canManage && isHr && (
        <Panel className="mb-5">
          <div className="panel-heading">
            <div><h2 className="panel-title">My assigned goals</h2><p className="panel-subtitle">Submit your completed work for Admin review</p></div>
            <span className="date-chip">{myAssignedGoals.data?.totalElements ?? '—'} goal sets</span>
          </div>
          {myAssignedGoals.isLoading && <Loading label="Loading your assigned goals" />}
          {myAssignedGoals.isError && <div className="p-5"><ErrorBlock error={myAssignedGoals.error} /></div>}
          {myAssignedGoals.data?.content.length === 0 && <Empty>No goals have been assigned to you yet.</Empty>}
          {myAssignedGoals.data && myAssignedGoals.data.content.length > 0 && (
            <Table headers={['PERIOD', 'GOALS', 'STATUS', 'DETAILS']}>
              {myAssignedGoals.data.content.map((review) => <tr key={review.id}>
                <td className="font-medium text-slate-800">{review.period}</td>
                <td>{review.goals?.length ?? 0} goals</td>
                <td><Status value={review.status === 'COMPLETED' ? 'COMPLETED' : review.submittedAt ? 'Submitted for Admin review' : 'Goals assigned'} /></td>
                <td><button className="button-small button-small-blue" onClick={() => setSelectedReview(review)}>View goals</button></td>
              </tr>)}
            </Table>
          )}
        </Panel>
      )}
      {canManage && (
        <Panel className="mb-5">
          <div className="panel-heading">
            <div><h2 className="panel-title">Ready for your review</h2><p className="panel-subtitle">Goal sets employees have submitted as complete</p></div>
            <span className="status status-amber">{submissions.data?.totalElements ?? '—'} awaiting review</span>
          </div>
          {submissions.isLoading && <Loading label="Loading employee submissions" />}
          {submissions.isError && <div className="p-5"><ErrorBlock error={submissions.error} /></div>}
          {submissions.data?.content.length === 0 && <Empty>No employee goal submissions are waiting for review.</Empty>}
          {submissions.data && submissions.data.content.length > 0 && (
            <Table headers={['EMPLOYEE', 'PERIOD', 'GOALS', 'SUBMITTED', 'COMPLETION NOTES', '']}>
              {submissions.data.content.map((review) => <tr key={review.id}>
                <td className="font-medium text-slate-800">{review.employeeName}</td>
                <td>{review.period}</td>
                <td>{review.goals?.length ?? 0}</td>
                <td>{review.submittedAt ? formatDate(review.submittedAt) : '—'}</td>
                <td className="max-w-56 truncate" title={review.completionNotes}>{review.completionNotes}</td>
                <td><button className="button-small button-small-blue" onClick={() => setReviewToRate(review)}>Review work</button></td>
              </tr>)}
            </Table>
          )}
        </Panel>
      )}
      {canManage && (
        <Panel className="mb-5">
          <div className="panel-heading flex-wrap">
            <div><h2 className="panel-title">Employee feedback</h2><p className="panel-subtitle">Anonymous feedback grouped by review period</p></div>
            <label className="flex items-center gap-2 text-xs font-semibold text-slate-500">
              <span>Employee</span>
              <select
                className="field-input min-w-48"
                value={feedbackEmployeeId}
                onChange={(event) => setFeedbackEmployeeId(event.target.value)}
                disabled={!employees.data}
              >
                <option value="">Select an employee</option>
                {employees.data?.content.map((employee) => (
                  <option key={employee.id} value={employee.id}>{employee.firstName} {employee.lastName}</option>
                ))}
              </select>
            </label>
          </div>
          {employees.isLoading && <Loading label="Loading employees" />}
          {employees.isError && <div className="p-5"><ErrorBlock error={employees.error} /></div>}
          {!feedbackEmployeeId && !employees.isLoading && !employees.isError && <Empty>Select an employee to view their feedback.</Empty>}
          {feedback.isLoading && <Loading label="Loading feedback" />}
          {feedback.isError && <div className="p-5"><ErrorBlock error={feedback.error} /></div>}
          {feedback.data?.length === 0 && <Empty>No feedback has been submitted for this employee yet.</Empty>}
          {feedback.data && feedback.data.length > 0 && (
            <div className="grid gap-3 p-5 md:grid-cols-2">
              {feedback.data.map((item) => (
                <section key={item.period} className="rounded-xl border border-slate-100 p-4">
                  <div className="flex items-start justify-between gap-3">
                    <div><p className="font-semibold text-slate-800">{item.period}</p><p className="mt-1 text-xs text-slate-400">{item.responses} {item.responses === 1 ? 'response' : 'responses'}</p></div>
                    <span className="status status-slate">{item.averageRating.toFixed(1)} / 5</span>
                  </div>
                  {item.comments.length > 0 ? (
                    <ul className="mt-4 space-y-2">
                      {item.comments.map((comment, index) => <li key={`${item.period}-${index}`} className="rounded-lg bg-slate-50 px-3 py-2 text-xs leading-5 text-slate-600">“{comment}”</li>)}
                    </ul>
                  ) : <p className="mt-4 text-xs text-slate-400">No written comments for this period.</p>}
                </section>
              ))}
            </div>
          )}
        </Panel>
      )}
      <Panel>
        <div className="panel-heading"><div><h2 className="panel-title">{canManage ? 'Review cycles' : 'My goals'}</h2><p className="panel-subtitle">{canManage ? 'Goals and progress across each review period' : 'Your assigned goals and review progress'}</p></div><span className="date-chip">{reviews.data?.totalElements ?? '—'} reviews</span></div>
        {reviews.isLoading && <Loading />}
        {reviews.isError && <div className="p-5"><ErrorBlock error={reviews.error} /></div>}
        {reviews.data?.content.length === 0 && <Empty>No performance reviews are available yet.</Empty>}
        {reviews.data && reviews.data.content.length > 0 && (
          <Table headers={[...(canManage ? ['EMPLOYEE'] : []), 'PERIOD', 'GOALS', 'FINAL SCORE', 'STATUS', 'DETAILS']}>
            {reviews.data.content.map((review) => <tr key={review.id}>
              {canManage && <td className="font-medium text-slate-800">{review.employeeName}</td>}
              <td className="font-medium text-slate-800">{review.period}</td>
              <td>{review.goals?.length ?? 0} goals</td>
              <td>{review.finalScore == null ? '—' : `${review.finalScore}/5`}</td>
              <td><Status value={review.status === 'COMPLETED' ? 'COMPLETED' : review.submittedAt ? 'Submitted for review' : 'Goals assigned'} /></td>
              <td><button className="button-small button-small-blue" onClick={() => setSelectedReview(review)}>View goals</button></td>
            </tr>)}
          </Table>
        )}
      </Panel>
      {dialog && <Modal title={dialog === 'review' ? 'Create a goal set' : 'Share feedback'} onClose={() => setDialog(null)}>
        {dialog === 'review'
          ? <GoalSetForm employees={employees.data?.content || []} error={formError} onSubmit={async (payload) => {
              setFormError('')
              try {
                await api<Review>('/api/performance/goal-sets', { method: 'POST', body: jsonBody(payload) })
                await queryClient.invalidateQueries({ queryKey: ['performance'] })
                setDialog(null)
              } catch (error) { setFormError(getError(error)) }
            }} />
          : <FeedbackForm
              recipients={recipients.data?.content || []}
              loading={recipients.isLoading}
              loadError={recipients.isError ? getError(recipients.error) : ''}
              search={recipientSearch}
              onSearchChange={setRecipientSearch}
              error={formError}
              onSubmit={async (payload) => {
              setFormError('')
              try {
                await api<void>('/api/performance/feedback', { method: 'POST', body: jsonBody(payload) })
                setFeedbackEmployeeId(String(payload.employeeId))
                await queryClient.invalidateQueries({ queryKey: ['performance', 'feedback', String(payload.employeeId)] })
                setDialog(null)
                setNotice('Feedback submitted successfully.')
              } catch (error) { setFormError(getError(error)) }
            }} />}
      </Modal>}
      {selectedReview && <GoalDetailsModal
        review={selectedReview}
        canSubmit={(!canManage || (isHr && !!myAssignedGoals.data?.content.some((review) => review.id === selectedReview.id))) &&
          selectedReview.status === 'GOALS_SET' && !selectedReview.submittedAt}
        onClose={() => setSelectedReview(null)}
        onSubmit={async (completionNotes) => {
          await api<Review>(`/api/performance/goal-sets/${selectedReview.id}/submit`, {
            method: 'PUT',
            body: jsonBody({ completionNotes }),
          })
          await queryClient.invalidateQueries({ queryKey: ['performance'] })
          setSelectedReview(null)
          setNotice(isHr ? 'Your completed goals have been submitted for Admin review.' : 'Your completed goals have been submitted for review.')
        }}
      />}
      {reviewToRate && <ReviewRatingModal
        review={reviewToRate}
        onClose={() => setReviewToRate(null)}
        onSubmit={async (payload) => {
          await api<Review>(`/api/performance/goal-sets/${reviewToRate.id}/ratings`, {
            method: 'PUT',
            body: jsonBody(payload),
          })
          await queryClient.invalidateQueries({ queryKey: ['performance'] })
          setReviewToRate(null)
          setNotice(`Review completed for ${reviewToRate.employeeName}.`)
        }}
      />}
    </>
  )
}

function GoalDetailsModal({
  review,
  canSubmit,
  onClose,
  onSubmit,
}: {
  review: Review
  canSubmit: boolean
  onClose: () => void
  onSubmit: (completionNotes: string) => Promise<void>
}) {
  const [completionNotes, setCompletionNotes] = useState('')
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setPending(true)
    setError('')
    try {
      await onSubmit(completionNotes)
    } catch (reason) {
      setError(getError(reason))
    } finally {
      setPending(false)
    }
  }

  return (
    <Modal title={`${review.period} goals`} onClose={onClose}>
      <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
        <p className="text-sm font-medium text-slate-800">{review.employeeName}</p>
        <Status value={review.status === 'COMPLETED' ? 'COMPLETED' : review.submittedAt ? 'Submitted for review' : 'Goals assigned'} />
      </div>
      <div className="space-y-3">
        {review.goals?.map((goal) => (
          <div key={goal.id} className="rounded-xl border border-slate-100 p-4">
            <div className="flex items-start justify-between gap-3">
              <p className="text-sm font-semibold text-slate-800">{goal.title}</p>
              <span className="date-chip shrink-0">{goal.weight}% weight</span>
            </div>
            {goal.rating != null && <p className="mt-2 text-xs text-slate-500">HR rating: {goal.rating} / 5</p>}
          </div>
        ))}
      </div>
      {review.completionNotes && (
        <div className="mt-4 rounded-xl bg-slate-50 p-4">
          <p className="text-xs font-semibold text-slate-600">Employee completion notes</p>
          <p className="mt-2 whitespace-pre-wrap text-sm leading-6 text-slate-600">{review.completionNotes}</p>
        </div>
      )}
      {review.summary && review.status === 'COMPLETED' && (
        <div className="mt-4 rounded-xl border border-slate-100 p-4">
          <p className="text-xs font-semibold text-slate-600">HR review summary</p>
          <p className="mt-2 whitespace-pre-wrap text-sm leading-6 text-slate-600">{review.summary}</p>
          <p className="mt-3 text-xs font-semibold text-violet-700">Final score: {review.finalScore}/5</p>
        </div>
      )}
      {canSubmit && (
        <form className="mt-5 space-y-3 border-t border-slate-100 pt-5" onSubmit={submit}>
          <Field label="What did you complete? Add a short note for your reviewer.">
            <textarea className="field-input min-h-28 resize-y" required maxLength={2000} value={completionNotes} onChange={(event) => setCompletionNotes(event.target.value)} placeholder="Summarize your completed work and outcomes…" />
          </Field>
          {error && <ErrorText message={error} />}
          <SubmitButton pending={pending}>Submit goals for review</SubmitButton>
        </form>
      )}
      {!canSubmit && review.status === 'GOALS_SET' && review.submittedAt && (
        <p className="mt-4 text-xs text-slate-500">Your completed work is awaiting manager review.</p>
      )}
    </Modal>
  )
}

function ReviewRatingModal({
  review,
  onClose,
  onSubmit,
}: {
  review: Review
  onClose: () => void
  onSubmit: (payload: { ratings: { goalId: number; rating: number }[]; summary: string }) => Promise<void>
}) {
  const [ratings, setRatings] = useState<Record<number, string>>({})
  const [summary, setSummary] = useState('')
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setPending(true)
    setError('')
    try {
      await onSubmit({
        ratings: (review.goals || []).map((goal) => ({ goalId: goal.id, rating: Number(ratings[goal.id]) })),
        summary,
      })
    } catch (reason) {
      setError(getError(reason))
    } finally {
      setPending(false)
    }
  }

  return (
    <Modal title={`Review ${review.employeeName}`} onClose={onClose}>
      <p className="mb-4 text-xs text-slate-500">{review.period} · Employee completion notes: {review.completionNotes}</p>
      <form className="space-y-4" onSubmit={submit}>
        {review.goals?.map((goal) => (
          <Field key={goal.id} label={`${goal.title} (${goal.weight}% weight)`}>
            <select className="field-input" required value={ratings[goal.id] || ''} onChange={(event) => setRatings({ ...ratings, [goal.id]: event.target.value })}>
              <option value="" disabled>Select rating</option>
              {[5, 4, 3, 2, 1].map((rating) => <option key={rating} value={rating}>{rating} / 5</option>)}
            </select>
          </Field>
        ))}
        <Field label="HR review summary (optional)">
          <textarea className="field-input min-h-20 resize-y" maxLength={500} value={summary} onChange={(event) => setSummary(event.target.value)} placeholder="Add feedback for the employee" />
        </Field>
        {error && <ErrorText message={error} />}
        <p className="text-xs text-slate-400">Final score is calculated automatically using each goal’s weight.</p>
        <SubmitButton pending={pending}>Save ratings and complete review</SubmitButton>
      </form>
    </Modal>
  )
}

function EmployeeSelect({ employees }: { employees: Employee[] }) {
  return employees.length > 0
    ? <select className="field-input" name="employeeId" required defaultValue="">
        <option value="" disabled>Select employee</option>
        {employees.map((employee) => <option key={employee.id} value={employee.id}>{employee.firstName} {employee.lastName}</option>)}
      </select>
    : <input className="field-input" name="employeeId" type="number" min="1" required placeholder="Employee ID" />
}

function GoalSetForm({
  employees,
  error,
  onSubmit,
}: {
  employees: Employee[]
  error: string
  onSubmit: (payload: object) => Promise<void>
}) {
  const [period, setPeriod] = useState(`${new Date().getFullYear()}-H${new Date().getMonth() < 6 ? '1' : '2'}`)
  const [title, setTitle] = useState('')
  const [weight, setWeight] = useState(100)
  const [summary, setSummary] = useState('')
  return <Form onSubmit={(event) => {
    event.preventDefault()
    const form = event.currentTarget
    const employeeId = Number(new FormData(form).get('employeeId'))
    void onSubmit({ employeeId, period, goals: [{ title, weight }], summary })
  }}>
    <ModalField label="Employee"><EmployeeSelect employees={employees} /></ModalField>
    <ModalField label="Review period"><input className="field-input" required pattern="\d{4}-(H[12]|Q[1-4])" value={period} onChange={(event) => setPeriod(event.target.value)} placeholder="2026-H1 or 2026-Q2" /></ModalField>
    <ModalField label="Goal title"><input className="field-input" required maxLength={150} value={title} onChange={(event) => setTitle(event.target.value)} placeholder="e.g. Improve customer response time" /></ModalField>
    <ModalField label="Goal weight"><input className="field-input" type="number" required min={1} max={100} value={weight} onChange={(event) => setWeight(Number(event.target.value))} /></ModalField>
    <ModalField label="Review summary (optional)"><textarea className="field-input min-h-20 resize-y" maxLength={500} value={summary} onChange={(event) => setSummary(event.target.value)} /></ModalField>
    {error && <ErrorText message={error} />}{employees.length === 0 && <p className="text-xs text-slate-400">Enter the employee ID to assign this goal set.</p>}<SubmitButton>Create goal set</SubmitButton>
  </Form>
}

function FeedbackForm({
  recipients,
  loading,
  loadError,
  search,
  onSearchChange,
  error,
  onSubmit,
}: {
  recipients: EmployeeDirectoryItem[]
  loading: boolean
  loadError: string
  search: string
  onSearchChange: (value: string) => void
  error: string
  onSubmit: (payload: { employeeId: number; period: string; rating: number; comment: string }) => Promise<void>
}) {
  const [period, setPeriod] = useState(`${new Date().getFullYear()}-Q${Math.floor(new Date().getMonth() / 3) + 1}`)
  const [rating, setRating] = useState(5)
  const [comment, setComment] = useState('')
  return <Form onSubmit={(event) => {
    event.preventDefault()
    const employeeId = Number(new FormData(event.currentTarget).get('employeeId'))
    void onSubmit({ employeeId, period, rating, comment })
  }}>
    <ModalField label="Find a colleague by name or department">
      <input className="field-input mb-2" type="search" value={search} onChange={(event) => onSearchChange(event.target.value)} placeholder="Search name or department" />
      <select className="field-input" name="employeeId" required defaultValue="" disabled={loading || Boolean(loadError)}>
        <option value="" disabled>{loading ? 'Loading colleagues…' : recipients.length ? 'Select a colleague' : 'No colleagues found'}</option>
        {recipients.map((employee) => <option key={employee.id} value={employee.id}>{employee.firstName} {employee.lastName} · {employee.departmentName}</option>)}
      </select>
      {loadError && <ErrorText message={loadError} />}
      {!loading && !loadError && recipients.length === 0 && <p className="mt-1 text-xs text-slate-400">Try another name or department.</p>}
    </ModalField>
    <ModalField label="Review period"><input className="field-input" required pattern="\d{4}-(H[12]|Q[1-4])" value={period} onChange={(event) => setPeriod(event.target.value)} placeholder="2026-Q2" /></ModalField>
    <ModalField label="Rating (1–5)"><select className="field-input" value={rating} onChange={(event) => setRating(Number(event.target.value))}>{[5, 4, 3, 2, 1].map((value) => <option key={value} value={value}>{value} / 5</option>)}</select></ModalField>
    <ModalField label="Comment"><textarea className="field-input min-h-24 resize-y" maxLength={500} value={comment} onChange={(event) => setComment(event.target.value)} placeholder="Share a helpful observation" /></ModalField>
    {error && <ErrorText message={error} />}<SubmitButton>Send feedback</SubmitButton>
  </Form>
}

export function HolidaysPage() {
  const { permissions } = useAuth()
  const canManage = permissions.includes('MANAGE_HOLIDAY')
  const [dialog, setDialog] = useState(false)
  const [formError, setFormError] = useState('')
  const queryClient = useQueryClient()
  const year = new Date().getFullYear()
  const holidays = useQuery({
    queryKey: ['holidays', year],
    queryFn: () => api<Holiday[]>(`/api/holidays?year=${year}`),
  })
  const remove = useMutation({
    mutationFn: (id: number) => api<void>(`/api/holidays/${id}`, { method: 'DELETE' }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['holidays'] }),
  })
  const upcoming = useMemo(() => holidays.data?.filter((holiday) => holiday.date >= businessToday()) || [], [holidays.data])
  const past = useMemo(() => holidays.data?.filter((holiday) => holiday.date < businessToday()) || [], [holidays.data])

  return (
    <>
      <PageTitle title="Holidays" description={`Company holidays and important dates for ${year}.`} action={canManage && <button className="button-primary" onClick={() => setDialog(true)}><Plus size={17} /> Add holiday</button>} />
      {holidays.isLoading && <Panel><Loading /></Panel>}
      {holidays.isError && <ErrorBlock error={holidays.error} />}
      {holidays.data && holidays.data.length === 0 && <Panel><Empty>No holidays have been added for {year}.</Empty></Panel>}
      {upcoming.length > 0 && (
        <Panel className="mb-5">
          <div className="panel-heading"><div><h2 className="panel-title">Coming up</h2><p className="panel-subtitle">Upcoming days off and observances</p></div><span className="date-chip">{upcoming.length} dates</span></div>
          <div className="holiday-list">
            {upcoming.map((holiday) => <HolidayRow key={holiday.id} holiday={holiday} canManage={canManage} onDelete={() => {
              if (window.confirm(`Remove ${holiday.name}?`)) remove.mutate(holiday.id)
            }} />)}
          </div>
        </Panel>
      )}
      {past.length > 0 && (
        <Panel>
          <div className="panel-heading"><div><h2 className="panel-title">Earlier this year</h2><p className="panel-subtitle">Past company holidays</p></div></div>
          <div className="holiday-list">{past.map((holiday) => <HolidayRow key={holiday.id} holiday={holiday} canManage={canManage} onDelete={() => {
            if (window.confirm(`Remove ${holiday.name}?`)) remove.mutate(holiday.id)
          }} />)}</div>
        </Panel>
      )}
      {remove.isError && <div className="mt-4"><ErrorBlock error={remove.error} /></div>}
      {dialog && <Modal title="Add a holiday" onClose={() => setDialog(false)}>
        <HolidayForm error={formError} onSubmit={async (payload) => {
          setFormError('')
          try {
            await api<Holiday>('/api/holidays', { method: 'POST', body: jsonBody(payload) })
            await queryClient.invalidateQueries({ queryKey: ['holidays'] })
            setDialog(false)
          } catch (error) { setFormError(getError(error)) }
        }} />
      </Modal>}
    </>
  )
}

function HolidayRow({ holiday, canManage, onDelete }: { holiday: Holiday; canManage: boolean; onDelete: () => void }) {
  const date = new Date(`${holiday.date}T00:00:00`)
  return (
    <div className="holiday-row">
      <div className="holiday-date"><span>{date.toLocaleString(undefined, { month: 'short' }).toUpperCase()}</span><strong>{date.getDate()}</strong></div>
      <div className="min-w-0 flex-1"><p className="font-semibold text-slate-800">{holiday.name}</p><p className="mt-0.5 text-xs text-slate-400">{formatDate(holiday.date)} · {date.toLocaleString(undefined, { weekday: 'long' })}</p></div>
      <span className={holiday.date >= businessToday() ? 'status status-green' : 'status status-slate'}>{holiday.date >= businessToday() ? 'Upcoming' : 'Past'}</span>
      {canManage && <button className="icon-button text-slate-400 hover:text-rose-600" aria-label={`Remove ${holiday.name}`} onClick={onDelete}><Trash2 size={16} /></button>}
    </div>
  )
}

function HolidayForm({ error, onSubmit }: { error: string; onSubmit: (payload: object) => Promise<void> }) {
  const [name, setName] = useState('')
  const [date, setDate] = useState('')
  return <Form onSubmit={(event) => { event.preventDefault(); void onSubmit({ name, date }) }}>
    <ModalField label="Holiday name"><input className="field-input" required maxLength={100} value={name} onChange={(event) => setName(event.target.value)} placeholder="e.g. Founders' Day" /></ModalField>
    <ModalField label="Date"><input className="field-input" required type="date" value={date} onChange={(event) => setDate(event.target.value)} /></ModalField>
    {error && <ErrorText message={error} />}<SubmitButton>Add holiday</SubmitButton>
  </Form>
}
