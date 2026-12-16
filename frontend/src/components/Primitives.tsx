import type { ButtonHTMLAttributes, ReactNode } from 'react'
import { Icon } from './Icon'

export function Button({ variant = 'primary', icon, className = '', children, ...props }: ButtonHTMLAttributes<HTMLButtonElement> & { variant?: 'primary' | 'secondary' | 'ghost' | 'danger'; icon?: 'arrow' | 'search' | 'trash' | 'check'; children: ReactNode }) {
  return <button className={`button button-${variant} ${className}`} {...props}>
    {icon && <Icon name={icon} size={17}/>}<span>{children}</span>
  </button>
}

export function PageHeading({ eyebrow, title, description, action }: { eyebrow?: string; title: string; description?: string; action?: ReactNode }) {
  return <div className="page-heading">
    <div>{eyebrow && <p className="eyebrow">{eyebrow}</p>}<h1>{title}</h1>{description && <p className="page-description">{description}</p>}</div>
    {action && <div className="page-heading-action">{action}</div>}
  </div>
}

export function Panel({ title, action, children, className = '' }: { title?: string; action?: ReactNode; children: ReactNode; className?: string }) {
  return <section className={`panel ${className}`}>
    {(title || action) && <div className="panel-header">{title && <h2>{title}</h2>}{action}</div>}
    {children}
  </section>
}

export function Alert({ children, tone = 'error' }: { children: ReactNode; tone?: 'error' | 'success' | 'info' }) {
  return <div className={`alert alert-${tone}`} role={tone === 'error' ? 'alert' : 'status'}>{children}</div>
}

export function Spinner({ label = 'Loading' }: { label?: string }) {
  return <div className="loading-state" role="status"><span className="spinner"/><span>{label}</span></div>
}

export function EmptyState({ title, description, icon = 'search' }: { title: string; description: string; icon?: 'search' | 'history' | 'chart' }) {
  return <div className="empty-state"><span className="empty-icon"><Icon name={icon} size={23}/></span><h3>{title}</h3><p>{description}</p></div>
}

export function ResultBadge({ label }: { label: 'REAL' | 'FAKE' }) {
  return <span className={`result-badge result-${label.toLowerCase()}`}><span className="badge-dot"/>{label === 'REAL' ? 'Real' : 'Fake'}</span>
}
