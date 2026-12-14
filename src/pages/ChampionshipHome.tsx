import { useState } from 'react'
import { NewRaceForm, RaceRows } from '../components/Races'
import { Arrow, Crumbs, EmptyState, PageHead, Shell } from '../components/ui'
import { Link, navigate } from '../lib/router'
import { describeFormat } from '../lib/points'
import { deleteChampionship, useStore } from '../lib/store'
import { driverRows, kartRows, parsedRaces } from '../lib/season'
import { NotFound } from './NotFound'

export function ChampionshipHome({ id }: { id: string }) {
  const { championships, races: allRaces } = useStore()
  const [adding, setAdding] = useState(false)
  const championship = championships.find((c) => c.id === id)
  if (!championship) return <NotFound what="championship" />

  const races = allRaces.filter((r) => r.championshipId === id)
  const drivers = driverRows(races).length
  const karts = kartRows(races).length
  const parsed = parsedRaces(races, '+95').length + parsedRaces(races, '+85').length

  const remove = () => {
    if (window.confirm(`Delete "${championship.name}" and its ${races.length} races from this browser?`)) {
      deleteChampionship(id)
      navigate('/championships')
    }
  }

  return (
    <Shell active="championships">
      <Crumbs items={[{ label: 'Home', to: '/' }, { label: 'Championships', to: '/championships' }, { label: championship.name }]} />
      <PageHead
        eyebrow={`Season ${championship.season}`}
        title={championship.name}
        lede={<>Points: {describeFormat(championship.points)}</>}
        actions={
          <>
            <button type="button" className="btn btn--primary" onClick={() => setAdding(true)} disabled={adding}>
              Add race
            </button>
            <Link to={`/c/${id}/standings`} className="btn btn--ghost">
              Edit points format
            </Link>
          </>
        }
      />

      <nav className="trio" aria-label="Season">
        <Link to={`/c/${id}/standings`} className="trio__item">
          <span className="trio__label">Season standings</span>
          <span className="trio__value mono">{parsed === 0 ? '–' : `${parsed} scored`}</span>
          <Arrow />
        </Link>
        <Link to={`/c/${id}/drivers`} className="trio__item">
          <span className="trio__label">Drivers</span>
          <span className="trio__value mono">{drivers === 0 ? '–' : drivers}</span>
          <Arrow />
        </Link>
        <Link to={`/c/${id}/karts`} className="trio__item">
          <span className="trio__label">Karts</span>
          <span className="trio__value mono">{karts === 0 ? '–' : karts}</span>
          <Arrow />
        </Link>
      </nav>

      <section className="block" aria-labelledby="races-h">
        <h2 id="races-h" className="block__title">
          Races
        </h2>
        {adding ? (
          <NewRaceForm championshipId={id} nextNumber={races.length + 1} onCancel={() => setAdding(false)} />
        ) : null}
        {races.length === 0 && !adding ? (
          <EmptyState
            title="No races yet"
            body="Add the first race, choose the category, and upload its results PDF. Drivers, karts and standings fill in as results land."
            actions={
              <button type="button" className="btn btn--primary" onClick={() => setAdding(true)}>
                Add the first race
              </button>
            }
          />
        ) : (
          <RaceRows races={races} />
        )}
      </section>

      <p className="danger-zone">
        <button type="button" className="textlink textlink--danger" onClick={remove}>
          Delete this championship
        </button>
      </p>
    </Shell>
  )
}
