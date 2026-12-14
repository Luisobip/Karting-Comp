import { useState } from 'react'
import { NewRaceForm, RaceRows } from '../components/Races'
import { Crumbs, EmptyState, PageHead, Shell } from '../components/ui'
import { useStore } from '../lib/store'

export function FreeRaces() {
  const { races: all } = useStore()
  const races = all.filter((r) => r.championshipId === null)
  const [adding, setAdding] = useState(false)

  return (
    <Shell active="free">
      <Crumbs items={[{ label: 'Home', to: '/' }, { label: 'Free races' }]} />
      <PageHead
        eyebrow="No season attached"
        title="Free races"
        lede="One-off sessions and practice days that sit outside a championship. Same upload flow, no standings."
        actions={
          races.length > 0 && !adding ? (
            <button type="button" className="btn btn--primary" onClick={() => setAdding(true)}>
              New free race
            </button>
          ) : null
        }
      />
      {adding ? <NewRaceForm championshipId={null} nextNumber={races.length + 1} onCancel={() => setAdding(false)} /> : null}
      {races.length === 0 && !adding ? (
        <EmptyState
          title="No free races yet"
          body="Log a rental heat, a training day or a friendly. Upload its PDF and add notes on penalties and warnings."
          actions={
            <button type="button" className="btn btn--primary" onClick={() => setAdding(true)}>
              Log a free race
            </button>
          }
        />
      ) : (
        <RaceRows races={races} />
      )}
    </Shell>
  )
}
