import type { ReactNode } from 'react'

export function SectionHead({ index, title, lede }: { index: string; title: string; lede?: ReactNode }) {
  return (
    <div className="section-head">
      <span className="section-head__index">{index}</span>
      <h2 className="section-head__title">{title}</h2>
      {lede ? <p className="section-head__lede">{lede}</p> : null}
    </div>
  )
}
