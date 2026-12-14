import { Landing } from './components/Landing'
import { matchPath, useLocation, useScrollTopOnRoute } from './lib/router'
import { ChampionshipHome } from './pages/ChampionshipHome'
import { Championships } from './pages/Championships'
import { FreeRaces } from './pages/FreeRaces'
import { NewChampionship } from './pages/NewChampionship'
import { NotFound } from './pages/NotFound'
import { RacePage } from './pages/RacePage'
import { ReportPage } from './pages/ReportPage'
import { Drivers, Karts, Standings } from './pages/Season'

export default function App() {
  const location = useLocation()
  const { path } = location
  useScrollTopOnRoute(path)

  let m: Record<string, string> | null
  let view
  if (path === '/') view = <Landing />
  else if (path === '/championships') view = <Championships />
  else if (path === '/championships/new') view = <NewChampionship />
  else if (path === '/free') view = <FreeRaces />
  else if (path === '/report/sample') view = <ReportPage location={location} />
  else if ((m = matchPath('/c/:id', path))) view = <ChampionshipHome id={m.id} />
  else if ((m = matchPath('/c/:id/standings', path))) view = <Standings id={m.id} />
  else if ((m = matchPath('/c/:id/drivers', path))) view = <Drivers id={m.id} />
  else if ((m = matchPath('/c/:id/karts', path))) view = <Karts id={m.id} />
  else if ((m = matchPath('/c/:id/r/:raceId', path))) view = <RacePage championshipId={m.id} raceId={m.raceId} />
  else if ((m = matchPath('/f/:raceId', path))) view = <RacePage championshipId={null} raceId={m.raceId} />
  else view = <NotFound />

  return (
    <div className="route" key={path}>
      {view}
    </div>
  )
}
