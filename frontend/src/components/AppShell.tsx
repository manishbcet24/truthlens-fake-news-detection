import { useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { Icon } from './Icon'
import { Brand } from './Brand'

const userLinks = [
  { to: '/dashboard', label: 'Dashboard', icon: 'home' as const },
  { to: '/detect', label: 'Detect News', icon: 'search' as const },
  { to: '/history', label: 'History', icon: 'history' as const },
  { to: '/profile', label: 'Profile', icon: 'user' as const },
]

const adminLinks = [
  { to: '/admin', label: 'Dashboard', icon: 'home' as const, end: true },
  { to: '/admin/users', label: 'Users', icon: 'users' as const },
  { to: '/admin/analyses', label: 'Analyses', icon: 'history' as const },
  { to: '/admin/model-metrics', label: 'Model Metrics', icon: 'chart' as const },
]

export function AppShell({ admin = false }: { admin?: boolean }) {
  const [open, setOpen] = useState(false)
  const { user, signOut } = useAuth()
  const navigate = useNavigate()
  const links = admin ? adminLinks : userLinks

  async function logout() {
    await signOut()
    navigate('/', { replace: true })
  }

  return <div className="app-shell">
    {open && <button className="sidebar-scrim" aria-label="Close navigation" onClick={() => setOpen(false)}/>}
    <aside className={`sidebar ${open ? 'sidebar-open' : ''}`}>
      <div className="sidebar-brand"><Brand inverse/></div>
      <div className="sidebar-section-label">WORKSPACE</div>
      <nav className="sidebar-nav" aria-label="Workspace navigation">
        {links.map((link) => <NavLink key={link.to} to={link.to} end={'end' in link ? link.end : false} onClick={() => setOpen(false)} className={({ isActive }) => `sidebar-link ${isActive ? 'sidebar-link-active' : ''}`}>
          <Icon name={link.icon}/><span>{link.label}</span>
        </NavLink>)}
      </nav>
      <div className="sidebar-bottom">
        <div className="sidebar-trust"><span className="trust-icon"><Icon name="shield" size={16}/></span><span><b>TruthLens AI</b><small>Model assisted review</small></span></div>
        <button className="sidebar-link logout-link" onClick={() => void logout()}><Icon name="logout"/><span>Logout</span></button>
      </div>
    </aside>
    <div className="app-main">
      <header className="app-topbar">
        <button className="mobile-menu-button" aria-label="Open navigation" onClick={() => setOpen(true)}><Icon name="menu" size={21}/></button>
        <div className="topbar-breadcrumb">{admin ? 'Administration' : 'My workspace'} <span>/</span> TruthLens</div>
        <div className="topbar-user"><span className="avatar">{user?.fullName?.[0]?.toUpperCase() ?? 'T'}</span><span className="topbar-user-name">{user?.fullName ?? 'User'}</span></div>
      </header>
      <main className="app-content"><Outlet/></main>
    </div>
  </div>
}
