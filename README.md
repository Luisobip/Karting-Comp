# Karting Companion

Working name. A post-upload report review UI for karting timing sheets. This MVP shows one real heat (Superpole, +95, GO-KART PORRIÑO, 13 Dec 2026) from hard-coded sample data. There is no auth and no PDF upload yet.

## What it shows

- Hero landing with a single CTA into the report
- Event header (Superpole, +95, venue, sessions)
- Qualy and race tables, with penalties (raw vs adjusted time)
- Driver highlights, biggest movers, race consistency
- Kart view, with a clear note that each kart maps to one driver in this block
- Data flags that affect how the numbers should be read

## Develop

```bash
npm install
npm run dev      # local dev server
npm run build    # type-check and production build into dist/
npm run preview  # serve the production build
```

## Data

`src/data/sample.json` is trimmed from the parsed output of two RaceFacer PDFs (Qualy 1 and Race 1, Heat D). All derived values (gaps, grid movement, consistency, kart ranks) are computed in `src/lib/derive.ts`.
