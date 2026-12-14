# Karting Companion

Working name. A post-upload report review UI for karting timing sheets. This MVP shows one real heat (Superpole, +95, GO-KART PORRIÑO, 13 Dec 2026) from hard-coded sample data. There is no auth and no PDF upload yet.

## What it is

A season-shaped app shell (hash-routed, state saved in `localStorage`):

- Home: brand landing with two entries, Championships and Free races
- Championships: create with name, season and an editable points format (presets or custom per-place points plus pole and fastest-lap bonus)
- Championship home: races, add race, links to season standings, drivers and karts
- Race: category select (+85 / +95), PDF upload UI, penalty / warning / note comments
- Results review: the Superpole +95 sample report, reached from any result with sample data attached
- Free races: same race flow without a championship

PDF parsing is stubbed. Uploads store file name, size and session type only (the PDF is not kept). "Use the Superpole sample" or an upload named like the sample files attaches the hard-coded parsed data, which drives the report, standings, drivers and karts pages.

## Develop

```bash
npm install
npm run dev      # local dev server
npm run build    # type-check and production build into dist/
npm run preview  # serve the production build
```

## Data

`src/data/sample.json` is trimmed from the parsed output of two RaceFacer PDFs (Qualy 1 and Race 1, Heat D). All derived values (gaps, grid movement, consistency, kart ranks) are computed in `src/lib/derive.ts`.
