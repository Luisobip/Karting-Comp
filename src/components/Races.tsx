import { useState, type FormEvent } from 'react'
import { formatDate } from '../lib/format'
import { Link, navigate } from '../lib/router'
import { CATEGORIES, createRace, raceHasSample, type Race } from '../lib/store'
import { Arrow } from './ui'

export function raceHref(race: Race): string {
  return race.championshipId ? `/c/${race.championshipId}/r/${race.id}` : `/f/${race.id}`
}

export function NewRaceForm({
  championshipId,
  onCancel,
  nextNumber,
}: {
  championshipId: string | null
  onCancel?: () => void
  nextNumber: number
}) {
  const [name, setName] = useState(championshipId ? `Round ${nextNumber}` : '')
  const [date, setDate] = useState(() => new Date().toISOString().slice(0, 10))
  const [venue, setVenue] = useState('')

  const submit = (e: FormEvent) => {
    e.preventDefault()
    const trimmed = name.trim()
    if (!trimmed) return
    const race = createRace({ championshipId, name: trimmed, date, venue: venue.trim() })
    navigate(raceHref(race))
  }

  return (
    <form className="form form--inline" onSubmit={submit}>
      <div className="form__row">
        <label className="form__field form__field--grow">
          <span className="form__label">Race name</span>
          <input className="field" value={name} onChange={(e) => setName(e.target.value)} required maxLength={80} autoFocus />
        </label>
        <label className="form__field">
          <span className="form__label">Date</span>
          <input className="field" type="date" value={date} onChange={(e) => setDate(e.target.value)} />
        </label>
        <label className="form__field form__field--grow">
          <span className="form__label">Venue</span>
          <input className="field" value={venue} onChange={(e) => setVenue(e.target.value)} placeholder="Track name" maxLength={80} />
        </label>
      </div>
      <div className="form__actions">
        <button type="submit" className="btn btn--primary" disabled={!name.trim()}>
          Create race
        </button>
        {onCancel ? (
          <button type="button" className="btn btn--ghost" onClick={onCancel}>
            Cancel
          </button>
        ) : null}
      </div>
    </form>
  )
}

export function RaceRows({ races }: { races: Race[] }) {
  return (
    <ul className="rows">
      {races.map((r, i) => (
        <li key={r.id} style={{ ['--i' as string]: i }}>
          <Link to={raceHref(r)} className="row">
            <span className="row__idx">{String(races.length - i).padStart(2, '0')}</span>
            <span className="row__main">
              <span className="row__title">{r.name}</span>
              <span className="row__meta">
                {formatDate(r.date)}
                {r.venue ? ` · ${r.venue}` : ''}
              </span>
            </span>
            <span className="row__side">
              {CATEGORIES.map((cat) => {
                const n = r.uploads.filter((u) => u.category === cat).length
                if (n === 0) return null
                return (
                  <span key={cat} className={`tag ${raceHasSample(r, cat) ? 'tag--pole' : ''}`}>
                    {cat} · {n} PDF{n === 1 ? '' : 's'}
                  </span>
                )
              })}
              {r.uploads.length === 0 ? <span className="dim">No results yet</span> : null}
            </span>
            <Arrow />
          </Link>
        </li>
      ))}
    </ul>
  )
}
