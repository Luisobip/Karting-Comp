import { SectionHead } from './SectionHead'

type Level = 'affects' | 'note'

const FLAGS: { level: Level; title: string; body: string }[] = [
  {
    level: 'affects',
    title: 'Penalties are not in the raw times',
    body: 'In the race, total time, gap and interval are raw. Only the position is penalty-adjusted. Penalty seconds come from the sidebar text and are shown in their own columns. Only kart 14 changes position (raw P8 to P12).',
  },
  {
    level: 'affects',
    title: 'One qualifying lap per driver',
    body: 'Twenty-one of 23 drivers set exactly one timed lap, so qualifying consistency cannot be measured and traffic or track position adds noise to a single lap.',
  },
  {
    level: 'affects',
    title: 'Kart 10 best lap is not a pace lap',
    body: 'The 4:57.182 race best belongs to a car that stopped after two laps. It is excluded from fastest-lap and kart rankings, which use cars with five or more laps.',
  },
  {
    level: 'affects',
    title: 'Grid is a seed, not the qualy order',
    body: 'The Grid column is a signed delta and the start position it implies is identical in both files. It is treated as an external grid seed, so grid gains describe movement from that seed.',
  },
  {
    level: 'note',
    title: 'Kart 4 qualy lap matrix is incomplete',
    body: 'The table says two laps and a 1:00.597 best, but the matrix only shows a 9:34.302 first lap. The table value is used.',
  },
  {
    level: 'note',
    title: 'Qualy total time is a session clock',
    body: 'It is not a sum of laps, so it is not shown. Qualy gaps are best-lap gaps and were checked against the best laps for every timed row.',
  },
  {
    level: 'note',
    title: 'Race header says 13 laps',
    body: 'No one has a 13th lap; the leader finished 12 in 10:25 of a 15:01 session. Treated as a label artefact, and the classification uses the laps as reported.',
  },
  {
    level: 'note',
    title: 'Gap strings can be laps, not times',
    body: 'Values like "1 laps" and "10 laps" are laps-down labels, so time gaps are not comparable for lapped cars.',
  },
  {
    level: 'note',
    title: 'Category and venue are not in the PDF text',
    body: '+95 comes from the filenames (the header category slot is empty) and GO-KART PORRIÑO from the logo image. Both were confirmed for this prototype.',
  },
  {
    level: 'note',
    title: 'Names are shown as printed',
    body: 'Accent usage differs between people in the source (Adrián against Adrian). A trailing penalty icon was stripped from names to match both sessions.',
  },
]

export function DataFlags() {
  const affects = FLAGS.filter((f) => f.level === 'affects')
  const notes = FLAGS.filter((f) => f.level === 'note')
  return (
    <section className="section" id="flags" aria-labelledby="flags-title">
      <SectionHead
        index="06"
        title="Data flags"
        lede="Things in the source sheets that change how the numbers should be read. Times were cross-checked: gaps, grid permutations and penalty-adjusted order were all re-derived."
      />
      <h3 id="flags-title" className="subhead">
        Affects the numbers
      </h3>
      <ul className="flags">
        {affects.map((f) => (
          <li key={f.title} className="flag flag--affects">
            <h4>{f.title}</h4>
            <p>{f.body}</p>
          </li>
        ))}
      </ul>
      <h3 className="subhead">Good to know</h3>
      <ul className="flags">
        {notes.map((f) => (
          <li key={f.title} className="flag">
            <h4>{f.title}</h4>
            <p>{f.body}</p>
          </li>
        ))}
      </ul>
    </section>
  )
}
