import { Arrow, Crumbs, EmptyState, PageHead, Shell } from '../components/ui'
import { Link, navigate } from '../lib/router'
import { describeFormat } from '../lib/points'
import { seedSample, useStore } from '../lib/store'

export function Championships() {
  const { championships, races } = useStore()

  const openSample = () => {
    const { championship } = seedSample()
    navigate(`/c/${championship.id}`)
  }

  return (
    <Shell active="championships">
      <Crumbs items={[{ label: 'Home', to: '/' }, { label: 'Championships' }]} />
      <PageHead
        eyebrow="Season shaped"
        title="Championships"
        lede="A championship holds its races, drivers, karts and standings, scored by the points format you set."
        actions={
          championships.length > 0 ? (
            <Link to="/championships/new" className="btn btn--primary">
              New championship
            </Link>
          ) : null
        }
      />

      {championships.length === 0 ? (
        <EmptyState
          title="No championships yet"
          body="Name one, pick how points are scored, then add races and drop in the first results PDF."
          actions={
            <>
              <Link to="/championships/new" className="btn btn--primary">
                Create a championship
              </Link>
              <button type="button" className="btn btn--ghost" onClick={openSample}>
                Load the Superpole sample
              </button>
            </>
          }
        />
      ) : (
        <ul className="rows">
          {championships.map((c, i) => {
            const mine = races.filter((r) => r.championshipId === c.id)
            return (
              <li key={c.id} style={{ ['--i' as string]: i }}>
                <Link to={`/c/${c.id}`} className="row">
                  <span className="row__idx">{String(i + 1).padStart(2, '0')}</span>
                  <span className="row__main">
                    <span className="row__title">{c.name}</span>
                    <span className="row__meta">
                      {c.season} · {describeFormat(c.points)}
                    </span>
                  </span>
                  <span className="row__side">
                    <span className="mono">{mine.length}</span> {mine.length === 1 ? 'race' : 'races'}
                  </span>
                  <Arrow />
                </Link>
              </li>
            )
          })}
        </ul>
      )}
    </Shell>
  )
}
