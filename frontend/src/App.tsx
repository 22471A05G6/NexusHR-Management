import { Navigate, Route, Routes, Outlet } from 'react-router-dom'
import { useAuth } from './auth/useAuth'
import { AppShell } from './components/AppShell'
import { LoginPage } from './pages/LoginPage'
import {
  AttendancePage,
  DashboardPage,
  DepartmentsPage,
  EmployeesPage,
  HolidaysPage,
  LeavesPage,
  PayrollPage,
  PerformancePage,
} from './pages/Pages'

function ProtectedLayout() {
  const { session } = useAuth()
  return session ? <AppShell /> : <Navigate to="/login" replace />
}

function PermissionRoute({ anyOf }: { anyOf: string[] }) {
  const { permissions } = useAuth()
  return anyOf.some((permission) => permissions.includes(permission))
    ? <Outlet />
    : <div className="mx-auto max-w-xl rounded-2xl border border-slate-200 bg-white p-8 text-center">
        <h1 className="text-lg font-semibold text-slate-900">You don’t have access to this page</h1>
        <p className="mt-2 text-sm text-slate-500">Contact your administrator if you believe you should have access.</p>
      </div>
}

export default function App() {
  const { session } = useAuth()
  return (
    <Routes>
      <Route path="/login" element={session ? <Navigate to="/" replace /> : <LoginPage />} />
      <Route element={<ProtectedLayout />}>
        <Route index element={<DashboardPage />} />
        <Route element={<PermissionRoute anyOf={['VIEW_EMPLOYEE']} />}>
          <Route path="employees" element={<EmployeesPage />} />
          <Route path="departments" element={<DepartmentsPage />} />
        </Route>
        <Route element={<PermissionRoute anyOf={['VIEW_ATTENDANCE', 'VIEW_ALL_ATTENDANCE']} />}>
          <Route path="attendance" element={<AttendancePage />} />
        </Route>
        <Route element={<PermissionRoute anyOf={['APPLY_LEAVE', 'APPROVE_LEAVE']} />}>
          <Route path="leaves" element={<LeavesPage />} />
        </Route>
        <Route element={<PermissionRoute anyOf={['VIEW_PAYROLL', 'RUN_PAYROLL']} />}>
          <Route path="payroll" element={<PayrollPage />} />
        </Route>
        <Route element={<PermissionRoute anyOf={['VIEW_PERFORMANCE', 'MANAGE_PERFORMANCE']} />}>
          <Route path="performance" element={<PerformancePage />} />
        </Route>
        <Route element={<PermissionRoute anyOf={['VIEW_HOLIDAY']} />}>
          <Route path="holidays" element={<HolidaysPage />} />
        </Route>
      </Route>
      <Route path="*" element={<Navigate to={session ? '/' : '/login'} replace />} />
    </Routes>
  )
}
