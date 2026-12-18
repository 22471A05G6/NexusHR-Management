import {
  Banknote,
  Bell,
  CalendarDays,
  CalendarCheck,
  ChartNoAxesCombined,
  ChevronDown,
  LayoutDashboard,
  LogOut,
  Menu,
  Network,
  Palmtree,
  UsersRound,
  X,
} from 'lucide-react'
import { useEffect, useRef, useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import { api, jsonBody } from '../lib/api'

interface PortalNotification {
  id: number
  title: string
  message: string
  category: string
  link: string | null
  createdAt: string
  readAt: string | null
}

const navigation = [
  { to: '/', label: 'Overview', icon: LayoutDashboard, permission: [] },
  { to: '/employees', label: 'Employees', icon: UsersRound, permission: ['VIEW_EMPLOYEE'] },
  { to: '/departments', label: 'Departments', icon: Network, permission: ['VIEW_EMPLOYEE'] },
  { to: '/attendance', label: 'Attendance', icon: CalendarCheck, permission: ['VIEW_ATTENDANCE', 'VIEW_ALL_ATTENDANCE'] },
  { to: '/leaves', label: 'Leave management', icon: Palmtree, permission: ['APPLY_LEAVE', 'APPROVE_LEAVE'] },
  { to: '/payroll', label: 'Payroll', icon: Banknote, permission: ['VIEW_PAYROLL', 'RUN_PAYROLL'] },
  { to: '/performance', label: 'Performance', icon: ChartNoAxesCombined, permission: ['VIEW_PERFORMANCE', 'MANAGE_PERFORMANCE'] },
  { to: '/holidays', label: 'Holidays', icon: CalendarDays, permission: ['VIEW_HOLIDAY'] },
]

const pageNames: Record<string, string> = {
  '/': 'Overview',
  '/employees': 'Employees',
  '/departments': 'Departments',
  '/attendance': 'Attendance',
  '/leaves': 'Leave management',
  '/payroll': 'Payroll',
  '/performance': 'Performance',
  '/holidays': 'Holidays',
}

export function AppShell() {
  const { session, permissions, logout } = useAuth()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [menuOpen, setMenuOpen] = useState(false)
  const [accountOpen, setAccountOpen] = useState(false)
  const [notificationsOpen, setNotificationsOpen] = useState(false)
  const [announcementTitle, setAnnouncementTitle] = useState('')
  const [announcementMessage, setAnnouncementMessage] = useState('')
  const [announcementError, setAnnouncementError] = useState('')
  const accountMenuRef = useRef<HTMLDivElement>(null)
  const location = useLocation()
  const [logoutError, setLogoutError] = useState('')
  const notifications = useQuery({
    queryKey: ['notifications'],
    queryFn: () => api<PortalNotification[]>('/api/notifications'),
    enabled: Boolean(session),
    refetchInterval: 30000,
  })
  const markRead = useMutation({
    mutationFn: (id: number) => api<void>(`/api/notifications/${id}/read`, { method: 'PUT' }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['notifications'] }),
  })
  const publishAnnouncement = useMutation({
    mutationFn: (payload: { title: string; message: string }) =>
      api<void>('/api/notifications/announcements', { method: 'POST', body: jsonBody(payload) }),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['notifications'] })
      setAnnouncementTitle('')
      setAnnouncementMessage('')
      setAnnouncementError('')
    },
    onError: (error) => setAnnouncementError(error instanceof Error ? error.message : 'Could not publish announcement.'),
  })
  const unreadCount = notifications.data?.filter((item) => item.readAt == null).length ?? 0
  const canAnnounce = session?.role === 'ADMIN' || session?.role === 'HR'
  const visibleNavigation = navigation.filter((item) =>
    item.permission.length === 0 || item.permission.some((permission) => permissions.includes(permission)),
  )

  useEffect(() => {
    function closeAccountMenu(event: PointerEvent) {
      if (event.target instanceof Node && !accountMenuRef.current?.contains(event.target)) {
        setAccountOpen(false)
      }
    }

    function closeOnEscape(event: KeyboardEvent) {
      if (event.key === 'Escape') setAccountOpen(false)
    }

    document.addEventListener('pointerdown', closeAccountMenu)
    document.addEventListener('keydown', closeOnEscape)
    return () => {
      document.removeEventListener('pointerdown', closeAccountMenu)
      document.removeEventListener('keydown', closeOnEscape)
    }
  }, [])

  useEffect(() => {
    setAccountOpen(false)
  }, [location.pathname])

  async function handleLogout() {
    setLogoutError('')
    setAccountOpen(false)
    try {
      await logout()
    } catch {
      setLogoutError('Signed out locally, but the server could not revoke the refresh token.')
    }
  }

  function openNotification(item: PortalNotification) {
    if (item.readAt == null) markRead.mutate(item.id)
    setNotificationsOpen(false)
    if (item.link) navigate(item.link)
  }

  function submitAnnouncement(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setAnnouncementError('')
    publishAnnouncement.mutate({
      title: announcementTitle.trim(),
      message: announcementMessage.trim(),
    })
  }

  return (
    <div className="app-shell">
      {menuOpen && <button className="mobile-backdrop" aria-label="Close menu" onClick={() => setMenuOpen(false)} />}
      <aside className={`sidebar ${menuOpen ? 'sidebar-open' : ''}`}>
        <div className="brand-row">
          <div className="brand-mark">N</div>
          <div><p className="brand-name">nexushr</p><p className="brand-caption">PEOPLE PLATFORM</p></div>
          <button className="icon-button ml-auto lg:hidden" aria-label="Close navigation" onClick={() => setMenuOpen(false)}><X size={18} /></button>
        </div>
        <p className="nav-label">WORKSPACE</p>
        <nav className="space-y-1">
          {visibleNavigation.map(({ to, label, icon: Icon }) => (
            <NavLink
              key={to}
              to={to}
              end={to === '/'}
              onClick={() => setMenuOpen(false)}
              className={({ isActive }) => `nav-link ${isActive ? 'nav-link-active' : ''}`}
            >
              <Icon size={18} strokeWidth={1.8} /><span>{label}</span>
              {location.pathname === to && <span className="nav-indicator" />}
            </NavLink>
          ))}
        </nav>
        <div className="sidebar-bottom">
          <div className="sidebar-help">
            <div className="help-dot"><span /></div>
            <p className="text-xs font-semibold text-slate-700">Need a hand?</p>
            <p className="mt-1 text-xs leading-5 text-slate-500">Contact your HR administrator for access and account support.</p>
          </div>
          <div className="user-card">
            <div className="avatar">{session?.role?.slice(0, 1) || 'U'}</div>
            <div className="min-w-0 flex-1">
              <p className="truncate text-sm font-semibold text-slate-800">{session?.role?.toLowerCase() || 'User'} account</p>
              <p className="text-xs text-slate-400">Signed in</p>
            </div>
            <button title="Sign out" className="icon-button" aria-label="Sign out" onClick={handleLogout}><LogOut size={17} /></button>
          </div>
          {logoutError && <p className="px-2 pt-2 text-xs text-rose-600">{logoutError}</p>}
        </div>
      </aside>

      <div className="main-column">
        <header className="topbar">
          <button className="icon-button lg:hidden" aria-label="Open navigation" onClick={() => setMenuOpen(true)}><Menu size={20} /></button>
          <div className="topbar-title">
            <p className="text-sm font-semibold text-slate-800">{pageNames[location.pathname] || 'NexusHR'}</p>
            <p className="hidden text-xs text-slate-400 sm:block">Your people, in sync</p>
          </div>
          <div className="relative ml-auto">
            <button type="button" className="icon-button relative" aria-label={`Notifications, ${unreadCount} unread`}
              aria-expanded={notificationsOpen} onClick={() => setNotificationsOpen((open) => !open)}>
              <Bell size={18} />
              {unreadCount > 0 && <span className="absolute -right-1 -top-1 min-w-4 rounded-full bg-rose-500 px-1 text-[10px] leading-4 text-white">{unreadCount}</span>}
            </button>
            {notificationsOpen && (
              <div className="absolute right-0 top-full z-30 mt-2 w-[min(24rem,calc(100vw-2rem))] overflow-hidden rounded-xl border border-slate-200 bg-white shadow-xl">
                <div className="flex items-center justify-between border-b border-slate-100 px-4 py-3">
                  <h2 className="text-sm font-semibold text-slate-800">Notifications</h2>
                  {notifications.isError && <span className="text-xs text-rose-600">Could not load</span>}
                </div>
                <div className="max-h-72 overflow-y-auto">
                  {notifications.isLoading && <p className="p-4 text-sm text-slate-500">Loading notifications…</p>}
                  {notifications.data?.length === 0 && <p className="p-4 text-sm text-slate-500">You’re all caught up.</p>}
                  {notifications.data?.map((item) => (
                    <button key={item.id} type="button" onClick={() => openNotification(item)}
                      className={`block w-full border-b border-slate-100 px-4 py-3 text-left hover:bg-slate-50 ${item.readAt == null ? 'bg-blue-50/60' : ''}`}>
                      <span className="block text-xs font-semibold text-slate-800">{item.title}</span>
                      <span className="mt-1 block text-xs leading-5 text-slate-600">{item.message}</span>
                      <span className="mt-1 block text-[10px] text-slate-400">{new Date(item.createdAt).toLocaleString()}</span>
                    </button>
                  ))}
                </div>
                {canAnnounce && (
                  <div className="border-t border-slate-100 p-3">
                    <form className="space-y-2" onSubmit={submitAnnouncement}>
                      <input className="field-input text-xs" required maxLength={150} value={announcementTitle}
                        onChange={(event) => setAnnouncementTitle(event.target.value)} placeholder="Announcement title" />
                      <textarea className="field-input min-h-16 resize-y text-xs" required maxLength={1000} value={announcementMessage}
                        onChange={(event) => setAnnouncementMessage(event.target.value)} placeholder="Share an update with everyone" />
                      {announcementError && <p className="text-xs text-rose-600">{announcementError}</p>}
                      <button className="button-small button-small-blue w-full" disabled={publishAnnouncement.isPending}>Post announcement</button>
                    </form>
                  </div>
                )}
              </div>
            )}
          </div>
          <div ref={accountMenuRef} className="account-menu-root">
            <button
              type="button"
              className="account-trigger"
              aria-haspopup="menu"
              aria-expanded={accountOpen}
              aria-controls="account-menu"
              onClick={() => setAccountOpen((open) => !open)}
            >
              <span className="role-chip">{session?.role}</span>
              <span className="avatar avatar-small">{session?.role?.slice(0, 1) || 'U'}</span>
              <ChevronDown size={15} className={`text-slate-400 transition-transform ${accountOpen ? 'rotate-180' : ''}`} />
            </button>
            {accountOpen && (
              <div id="account-menu" className="account-menu" role="menu" aria-label="Account options">
                <div className="account-menu-heading">
                  <p className="text-xs font-semibold text-slate-800">{session?.role?.toLowerCase() || 'User'} account</p>
                  <p className="mt-1 text-[10px] text-slate-400">Signed in to NexusHR</p>
                </div>
                <button className="account-menu-item" role="menuitem" onClick={handleLogout}>
                  <LogOut size={16} />
                  <span>Sign out</span>
                </button>
              </div>
            )}
          </div>
        </header>
        <main className="page-content"><Outlet /></main>
      </div>
    </div>
  )
}
