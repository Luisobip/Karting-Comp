import { useState } from 'react'
import { PointsEditor } from '../components/PointsEditor'
import { Crumbs, EmptyState, PageHead, Shell } from '../components/ui'
import { formatLap } from '../lib/format'
import { describeFormat } from '../lib/points'
import { Link } from '../lib/router'
import { driverRows, kartRows, parsedRaces, pendingRaces, standings } from '../lib/season'
import { CATEGORIES, updateChampionshipPoints, useStore, type Category } from '../lib/store'
import { NotFound } from './NotFound'

function useSeason(id: string) {
  const { championships, races } = useStore()
  const championship = championships.find((c) => c.id === id)
  return { championship, races: races.filter((r) => r.championshipId === id) }
}

function SeasonFrame({ id, section, title, lede, children }: { id: string; section: string; title: string; lede: string; children: React.ReactNode }) {
  const { championship } = useSeason(id)
  if (!championship) return <NotFound what="championship" />
  return (
    <Shell active="championships">
      <Crumbs
        items={[
          { label: 'Home', to: '/' },
          { label: 'Championships', to: '/championships' },
          { label: championship.name, to: `/c/${id}` },
          { label: section },
        ]}
      />
      <PageHead eyebrow={championship.name} title={title} lede={lede} />
      {children}
    </Shell>
  )
}

function NoParsed({ id, pending }: { id: string; pending: number }) {
  return (
    <EmptyState
      title="Nothing to count yet"
      body={
        pending > 0
          ? `${pending} race${pending === 1 ? ' has' : 's have'} uploaded PDFs that are stored but not parsed. Attach the sample data to a +95 upload to see this page fill in.`
          : 'Add a race and upload its results PDF. Rows appear here as soon as a result is parsed.'
      }
      actions={
        <Link to={`/c/${id}`} className="btn btn--primary">
          Go to races
        </Link>
      }
    />
  )
}

export function Standings({ id }: { id: string }) {
  const { championship, races } = useSeason(id)
  const [category, setCategory] = useState<Category>('+95')
  if (!championship) return <NotFound what="championship" />
  const rows = standings(races, category, championship.points)
  const scored = parsedRaces(races, category).length
  const pending = pendingRaces(races).length

  return (
    <SeasonFrame id={id} section="Standings" title="Season standings" lede="Points per finishing position, plus any pole and fastest lap bonus, as set for this championship.">
      <div className="seg seg--tight" role="tablist" aria-label="Category">
        {CATEGORIES.map((cat) => (
          <button key={cat} type="button" role="tab" aria-selected={category === cat} className="seg__item" onClick={() => setCategory(cat)}>
            <span className="seg__label">{cat}</span>
          </button>
        ))}
      </div>

      {rows.length === 0 ? (
        <NoParsed id={id} pending={pending} />
      ) : (
        <>
          <div className="table-wrap" role="region" aria-label={`${category} standings`} tabIndex={0}>
            <table className="data data--compact">
              <thead>
                <tr>
                  <th className="num sticky-a">Pos</th>
                  <th>Driver</th>
                  <th className="num">Pts</th>
                  <th className="num">Races</th>
                  <th className="num">Wins</th>
                  <th className="num">Podiums</th>
                  <th className="num">Poles</th>
                  <th className="num">FL</th>
                </tr>
              </thead>
              <tbody>
                {rows.map((r, i) => (
                  <tr key={r.driver} className={r.races === 0 ? 'row--muted' : undefined}>
                    <td className="num sticky-a pos">{i + 1}</td>
                    <td className="driver">{r.driver}</td>
                    <td className="num mono fastest">{r.points}</td>
                    <td className="num mono dim">{r.races}</td>
                    <td className="num mono dim">{r.wins}</td>
                    <td className="num mono dim">{r.podiums}</td>
                    <td className="num mono dim">{r.poles}</td>
                    <td className="num mono dim">{r.fastestLaps}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <p className="footnote">
            {scored} {scored === 1 ? 'race' : 'races'} scored from parsed results. Race positions already include time penalties from the timing sheet.
          </p>
        </>
      )}

      <section className="block" aria-labelledby="pf-h">
        <h2 id="pf-h" className="block__title">
          Points format
        </h2>
        <p className="subhead-lede">{describeFormat(championship.points)}</p>
        <PointsEditor value={championship.points} onChange={(next) => updateChampionshipPoints(id, next)} />
      </section>
    </SeasonFrame>
  )
}

export function Drivers({ id }: { id: string }) {
  const { races } = useSeason(id)
  const rows = driverRows(races)
  return (
    <SeasonFrame id={id} section="Drivers" title="Drivers" lede="Everyone who has appeared in a parsed result in this championship.">
      {rows.length === 0 ? (
        <NoParsed id={id} pending={pendingRaces(races).length} />
      ) : (
        <div className="table-wrap" role="region" aria-label="Drivers" tabIndex={0}>
          <table className="data data--compact">
            <thead>
              <tr>
                <th>Driver</th>
                <th>Class</th>
                <th className="num">Races</th>
                <th className="num">Best finish</th>
                <th className="num">Best lap</th>
                <th className="num">Penalties</th>
                <th>Karts</th>
              </tr>
            </thead>
            <tbody>
              {rows.map((r) => (
                <tr key={r.driver}>
                  <td className="driver">{r.driver}</td>
                  <td>{r.categories.join(' ')}</td>
                  <td className="num mono dim">{r.races}</td>
                  <td className="num pos">{Number.isFinite(r.bestFinish) ? r.bestFinish : '–'}</td>
                  <td className="num mono">{formatLap(r.bestLapMs)}</td>
                  <td className="num mono dim">{r.penalties}</td>
                  <td className="kart">{r.karts.map((k) => `#${k}`).join(' ')}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </SeasonFrame>
  )
}

export function Karts({ id }: { id: string }) {
  const { races } = useSeason(id)
  const rows = kartRows(races)
  return (
    <SeasonFrame id={id} section="Karts" title="Karts" lede="Karts are handed out at random and swapped between blocks, so kart pace only separates from driver pace across many blocks.">
      {rows.length === 0 ? (
        <NoParsed id={id} pending={pendingRaces(races).length} />
      ) : (
        <>
          <div className="table-wrap" role="region" aria-label="Karts" tabIndex={0}>
            <table className="data data--compact">
              <thead>
                <tr>
                  <th className="num sticky-a">Kart</th>
                  <th>Driven by</th>
                  <th className="num">Races</th>
                  <th className="num">Best finish</th>
                  <th className="num">Best lap</th>
                </tr>
              </thead>
              <tbody>
                {rows.map((r) => (
                  <tr key={r.kart}>
                    <td className="num sticky-a kart">#{r.kart}</td>
                    <td>{r.drivers.join(', ')}</td>
                    <td className="num mono dim">{r.races}</td>
                    <td className="num pos">{Number.isFinite(r.bestFinish) ? r.bestFinish : '–'}</td>
                    <td className="num mono">{formatLap(r.bestLapMs)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <p className="footnote">With one block per kart so far, each kart maps to a single driver. More blocks make the comparison meaningful.</p>
        </>
      )}
    </SeasonFrame>
  )
}
