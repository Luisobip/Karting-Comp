import type { ReactNode } from 'react'
import { Link } from '../lib/router'

export function AppBar({ active }: { active: 'championships' | 'free' | null }) {
  return (
    <header className="appbar">
      <Link to="/" className="appbar__brand" aria-label="Karting Companion home">
        <span>Karting</span> <span className="appbar__brand-outline">Companion</span>
      </Link>
      <nav aria-label="Primary">
        <Link to="/championships" aria-current={active === 'championships' ? 'page' : undefined}>
          Championships
        </Link>
        <Link to="/free" aria-current={active === 'free' ? 'page' : undefined}>
          Free races
        </Link>
      </nav>
    </header>
  )
}

export interface Crumb {
  label: string
  to?: string
}

export function Crumbs({ items }: { items: Crumb[] }) {
  return (
    <nav className="crumbs" aria-label="Breadcrumb">
      <ol>
        {items.map((c, i) => (
          <li key={i} aria-current={i === items.length - 1 ? 'page' : undefined}>
            {c.to ? <Link to={c.to}>{c.label}</Link> : c.label}
          </li>
        ))}
      </ol>
    </nav>
  )
}

export function PageHead({
  eyebrow,
  title,
  lede,
  actions,
}: {
  eyebrow?: string
  title: string
  lede?: ReactNode
  actions?: ReactNode
}) {
  return (
    <div className="page-head">
      {eyebrow ? <p className="eyebrow">{eyebrow}</p> : null}
      <h1 className="page-head__title">{title}</h1>
      {lede ? <p className="page-head__lede">{lede}</p> : null}
      {actions ? <div className="page-head__actions">{actions}</div> : null}
    </div>
  )
}

const MINI_TRACK = 'M 8 92 C 40 92 52 60 80 52 C 108 44 118 76 148 66 C 178 56 168 20 200 14 C 226 9 240 24 252 22'

export function EmptyState({
  title,
  body,
  actions,
}: {
  title: string
  body: ReactNode
  actions?: ReactNode
}) {
  return (
    <section className="empty">
      <svg className="empty__track" viewBox="0 0 260 104" aria-hidden="true" focusable="false">
        <path className="empty__kerb" d={MINI_TRACK} />
        <path className="empty__asphalt" d={MINI_TRACK} />
        <path className="empty__line" d={MINI_TRACK} pathLength={1} />
        <circle cx="252" cy="22" r="4" className="empty__flag" />
      </svg>
      <div className="empty__copy">
        <h2 className="empty__title">{title}</h2>
        <p className="empty__body">{body}</p>
        {actions ? <div className="empty__actions">{actions}</div> : null}
      </div>
    </section>
  )
}

export function Arrow() {
  return (
    <svg className="arrow" viewBox="0 0 24 24" width="22" height="22" aria-hidden="true" focusable="false">
      <path d="M4 12h15M13 5l7 7-7 7" fill="none" stroke="currentColor" strokeWidth="2.4" strokeLinecap="square" />
    </svg>
  )
}

export function Shell({ active, children }: { active: 'championships' | 'free' | null; children: ReactNode }) {
  return (
    <>
      <AppBar active={active} />
      <main className="page" id="main">
        {children}
      </main>
      <footer className="footer">
        <span>Karting Companion</span>
        <span>Prototype, saved in this browser only</span>
      </footer>
    </>
  )
}
