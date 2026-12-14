import { DataFlags } from '../components/DataFlags'
import { EventHeader } from '../components/EventHeader'
import { Highlights } from '../components/Highlights'
import { KartView } from '../components/KartView'
import { QualyTable } from '../components/QualyTable'
import { RaceTable } from '../components/RaceTable'
import { Link, type Location } from '../lib/router'
import { useStore } from '../lib/store'

const NAV = [
  ['event', 'Event'],
  ['qualy', 'Qualy'],
  ['race', 'Race'],
  ['drivers', 'Drivers'],
  ['karts', 'Karts'],
  ['flags', 'Flags'],
]

function jump(id: string) {
  document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' })
}

export function ReportPage({ location }: { location: Location }) {
  const { races, championships } = useStore()
  const race = races.find((r) => r.id === location.query.get('race'))
  const championship = championships.find((c) => c.id === race?.championshipId)
  const category = location.query.get('cat')
  const backTo = race ? (race.championshipId ? `/c/${race.championshipId}/r/${race.id}` : `/f/${race.id}`) : '/'
  const backLabel = race ? race.name : 'Start'

  return (
    <div className="report" id="report">
      <nav className="report-nav" aria-label="Report sections">
        <Link to={backTo} className="report-nav__back">
          <span aria-hidden="true">←</span> {backLabel}
        </Link>
        <ul>
          {NAV.map(([id, label]) => (
            <li key={id}>
              <button type="button" onClick={() => jump(id)}>
                {label}
              </button>
            </li>
          ))}
        </ul>
      </nav>
      <main className="report__main">
        <header className="report-intro">
          <p className="eyebrow">Results review{category ? ` · ${category}` : ''}</p>
          <h1 className="report-intro__title">{race ? race.name : 'Superpole sample'}</h1>
          <p className="report-intro__ctx">
            {championship ? `${championship.name} · ` : race ? 'Free race · ' : ''}
            Parsed result view
          </p>
        </header>
        <p className="report__banner">Sample data. Hard-coded from one real heat; the PDF parser is not built yet, so every parsed result opens this report.</p>
        <EventHeader />
        <QualyTable />
        <RaceTable />
        <Highlights />
        <KartView />
        <DataFlags />
      </main>
      <footer className="footer">
        <span>Karting Companion</span>
        <span>Prototype, working name</span>
      </footer>
    </div>
  )
}
