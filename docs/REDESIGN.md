# Lumen redesign: "Keepsake in the Vesper language"

Source: the Lumen redesign canvas (14 artboards). This file is the implementation plan and the
record of what each phase delivered. Stack stays Java + XML Views + Material Components
(no rewrite), so each phase ships and builds on its own.

## Design tokens

| Token | Light | Use |
|---|---|---|
| Ground | `#EDEDEB` | screen background |
| Ink | `#163D22` | primary text, selected tab, dark pill |
| Muted | `#56604F` | secondary text |
| Hero green | `#2F9A3C` | hero card, logo, dots |
| Action green | `#23772F` | links, active tab (text on soft use `#1F7A33`) |
| Soft | `#E8F5EA` | selected nav pill, keep button |
| Alert | `#C21F26` / `#FBE6E7` | time left under 3 h only |
| Media | `#0E2415` | viewers |

Shapes: card 30, hero 36, pill 46 high (radius 23), thumb 12 to 16. Type: Plus Jakarta Sans,
weight 200 for big numbers, 500 body, 700 titles and buttons. Flat, no gradients. Targets 44 dp or more.

## Phases

| # | Phase | Delivers |
|---|---|---|
| 0 | Foundation | tokens (light + dark), fonts, theme, shapes, icon set, new logo (launcher, splash, favicon), shared styles |
| 1 | Data layer | `StatusItem` with file time and size, expiry estimate, fast SAF listing, `KeptStore` (SQLite: kept, favourites, albums, origin), `KeepManager` (dedupe, gallery or private storage), repository |
| 2 | Shell | new MainActivity: Today / Kept / Long video / You nav, edge-to-edge, Home tab retired |
| 3 | Welcome + folders | 3-step first run, Status folders screen (WhatsApp, Business, dual), picker preview, wrong-folder message, disconnect |
| 4 | Today | source tabs with counts, hero card + Keep all, Expiring first list, Later today strip, states (empty, reconnect, auto-saved, alert off) |
| 5 | Select | multi-select grid with time chips, Select all, Keep N, skips already kept, native ad slot per 12 |
| 6 | Viewers | Photo and Video viewers (no ads), clip range, Keep / Keep clip, Repost sheet |
| 7 | Kept | stats header, Free up space, chips, albums, favourites, auto-saved |
| 8 | Long video | picker, 15/30/60 s, number clips, save clips, Post to Status |
| 9 | You + background | settings, auto-save worker, expiring-soon alert, gallery toggle, theme and language |
| 10 | Polish | strings (en + ta), dark mode pass, a11y, tests, lint, store text, docs |

## Constraints taken from the "Business cases" board

- Time left is an estimate from the file's time (`~`), never exact.
- Lumen cannot know who posted a status: no contact names, no per-contact albums.
- Repost hands the file to WhatsApp, the person confirms there.
- No ads in the viewer, no watermark; one native ad slot per 12 tiles in Select and long lists.
