import { DataFlags } from './components/DataFlags'
import { EventHeader } from './components/EventHeader'
import { Hero } from './components/Hero'
import { Highlights } from './components/Highlights'
import { KartView } from './components/KartView'
import { QualyTable } from './components/QualyTable'
import { RaceTable } from './components/RaceTable'

const NAV = [
  ['event', 'Event'],
  ['qualy', 'Qualy'],
  ['race', 'Race'],
  ['drivers', 'Drivers'],
  ['karts', 'Karts'],
  ['flags', 'Flags'],
]

export default function App() {
  return (
    <>
      <Hero />
      <div className="report" id="report">
        <nav className="report-nav" aria-label="Report sections">
          <a className="report-nav__brand" href="#top">
            Karting Companion
          </a>
          <ul>
            {NAV.map(([id, label]) => (
              <li key={id}>
                <a href={`#${id}`}>{label}</a>
              </li>
            ))}
          </ul>
        </nav>
        <main className="report__main">
          <p className="report__banner">Sample report. Data is hard-coded from one real heat; upload is not built yet.</p>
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
    </>
  )
}
