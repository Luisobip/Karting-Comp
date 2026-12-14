import { useState, type FormEvent } from 'react'
import { PointsEditor } from '../components/PointsEditor'
import { Crumbs, PageHead, Shell } from '../components/ui'
import { Link, navigate } from '../lib/router'
import { formatFromPreset, type PointsFormat } from '../lib/points'
import { createChampionship } from '../lib/store'

export function NewChampionship() {
  const [name, setName] = useState('')
  const [season, setSeason] = useState(() => String(new Date().getFullYear()))
  const [points, setPoints] = useState<PointsFormat>(() => formatFromPreset('f1'))

  const submit = (e: FormEvent) => {
    e.preventDefault()
    const trimmed = name.trim()
    if (!trimmed) return
    const c = createChampionship({ name: trimmed, season: season.trim() || String(new Date().getFullYear()), points })
    navigate(`/c/${c.id}`)
  }

  return (
    <Shell active="championships">
      <Crumbs items={[{ label: 'Home', to: '/' }, { label: 'Championships', to: '/championships' }, { label: 'New' }]} />
      <PageHead eyebrow="Step 1" title="New championship" lede="Points formats differ between championships, so set yours now. You can change it later and standings will recompute." />

      <form className="form" onSubmit={submit}>
        <div className="form__row">
          <label className="form__field form__field--grow">
            <span className="form__label">Name</span>
            <input
              className="field"
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="e.g. Superpole Series 2027"
              autoFocus
              required
              maxLength={80}
            />
          </label>
          <label className="form__field">
            <span className="form__label">Season</span>
            <input className="field" value={season} onChange={(e) => setSeason(e.target.value)} maxLength={20} />
          </label>
        </div>

        <fieldset className="form__set">
          <legend className="form__label">Points format</legend>
          <PointsEditor value={points} onChange={setPoints} />
        </fieldset>

        <div className="form__actions">
          <button type="submit" className="btn btn--primary" disabled={!name.trim()}>
            Create championship
          </button>
          <Link to="/championships" className="btn btn--ghost">
            Cancel
          </Link>
        </div>
      </form>
    </Shell>
  )
}
