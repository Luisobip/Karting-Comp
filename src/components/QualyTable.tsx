import { byQualyPos, qualyGapMs } from '../lib/derive'
import { formatGap, formatLap } from '../lib/format'
import { SectionHead } from './SectionHead'

export function QualyTable() {
  const slowest = Math.max(...byQualyPos.map((d) => qualyGapMs(d) ?? 0))
  return (
    <section className="section" id="qualy" aria-labelledby="qualy-h">
      <SectionHead
        index="02"
        title="Qualy"
        lede="Ranked by best lap. Nearly everyone has a single flying lap, so treat this as a snapshot rather than a pace benchmark."
      />
      <div className="table-wrap" role="region" aria-label="Qualifying results" tabIndex={0}>
        <table className="data" id="qualy-h">
          <thead>
            <tr>
              <th className="num sticky-a">Pos</th>
              <th className="num sticky-b">Kart</th>
              <th>Driver</th>
              <th className="num">Best lap</th>
              <th className="num">Gap to pole</th>
              <th className="bar-col" aria-label="Gap visual" />
              <th className="num">Laps</th>
            </tr>
          </thead>
          <tbody>
            {byQualyPos.map((d) => {
              const dns = d.qualy.status === 'dns' || d.qualy.bestMs == null
              const gap = qualyGapMs(d)
              return (
                <tr key={d.kart} className={dns ? 'row--muted' : undefined}>
                  <td className="num sticky-a pos">{d.qualy.pos}</td>
                  <td className="num sticky-b kart">{d.kart}</td>
                  <td className="driver">
                    {d.driver}
                    {dns ? <span className="tag tag--dns">DNS</span> : null}
                  </td>
                  <td className="num mono">{formatLap(d.qualy.bestMs)}</td>
                  <td className="num mono dim">{formatGap(gap)}</td>
                  <td className="bar-col">
                    {gap != null && gap > 0 ? (
                      <span className="gapbar" style={{ width: `${Math.max(2, (gap / slowest) * 100)}%` }} />
                    ) : d.qualy.pos === 1 ? (
                      <span className="tag tag--pole">Pole</span>
                    ) : null}
                  </td>
                  <td className="num mono dim">{dns ? '0' : d.qualy.laps}</td>
                </tr>
              )
            })}
          </tbody>
        </table>
      </div>
      {byQualyPos.some((d) => d.qualy.laps > 1) ? (
        <p className="footnote">
          Kart 4 shows two laps in the table, but the lap matrix only carries the first. The listed best lap comes from the table.
        </p>
      ) : null}
    </section>
  )
}
