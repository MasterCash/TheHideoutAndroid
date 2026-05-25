# Maps

Three sub-features: static maps (image viewer), interactive maps (Google Maps with custom tiles + markers), and a maps info page (list of maps with metadata).

## Entry points

Drawer expandable "Maps" section:
- "Information" → `map_info` route → `MapsListScreen`
- "Interactive" → sentinel `map_interactive` → `MapsActivity`
- "Static" → sentinel `map_static` → `StaticMapsActivity`

Plus `MapDetailActivity` from `MapsListScreen` item tap.

## Sub-feature: Maps Info — `MapsListScreen` (route `map_info`)

`LazyColumn` of map cards. Each:
- Map name + icon
- Players (range, e.g. 10-12)
- Raid duration (escape from raid time + day/night offset)
- Enemy types (Scavs, PMCs, bosses)
- Tap → `MapDetailActivity`

Data from `apolloClient.query(MapsQuery())` cached in Realm.

## Sub-feature: Map Detail — `MapDetailActivity`

Per-map full info:
- Header: name, image
- Description (markdown rendered via `compose-markdown`)
- Players, raid duration, raid duration percent (day/night)
- Bosses on this map — each with spawn chance, spawn locations, escorts, equipment, items
- Extracts list — TODO verify
- Required keys — list of keys that appear on this map
- Wiki link

## Sub-feature: Static Maps — `StaticMapsActivity`

Simple image viewer.

- Per-map tabs (one tab per playable map).
- Body: zoomable image (using `stfalcon-imageviewer`).
- Maps source: static PNG/JPG resources in `tarkovapi/res/drawable*/map_*` directories.
- Day/Night variants for Lighthouse (`map_lighthouse_dark`).

No markers, no overlays — just static EFT community-sourced maps with all loot/extract annotations baked in.

## Sub-feature: Interactive Maps — `MapsActivity`

Google Maps SDK-based interactive map. Most complex screen in the app outside the weapon builder.

Layout:
- Google Maps view (`SupportMapFragment` in Compose via `AndroidView`)
- Custom tile provider — overlays the EFT map image as tiles (1024×1024 per zoom level, generated offline)
- FAB to switch map (opens `MapEnums` list)
- Floating filter chips along the bottom: marker categories (extracts, loot, quest items, custom)
- Long-press → add custom marker (opens `CustomMapMarkerAddActivity`)
- Tap marker → info window with quest/loot/extract metadata

Marker sources:
- Pre-defined markers per map from `res/raw/map_<name>.json` (`maps.json` lists all + each map gets a dedicated `map_<name>.json`)
- User custom markers from RTDB `users/{uid}/customMarkers/{mapId}/{markerId}` (model `CustomMarker.kt`)
- Quest items from active quests (cross-referenced with `tarkovRepo.getAllQuests()` + `mapQuestSelection` filter)

Filter state — `UserSettingsModel.mapMarkerCategories: IntSet` and `mapQuestSelection: StringSet`.

`MapViewModel` handles:
- Current map state (`MapEnums`)
- Selected filter categories
- Custom markers flow
- Quest markers derived from quest progress

## Sub-feature: Custom marker picker

### `CustomMapMarkerActivity`
List view of the user's saved custom markers for a given map. Edit / delete each. "Add" button → `CustomMapMarkerAddActivity`.

### `CustomMapMarkerAddActivity`
Form to add a custom marker:
- Title
- Description
- Category (loot / extract / note / quest)
- Color
- Lat/lng (passed from long-press location)
- Save → writes RTDB

## Data sources

- `mapsList: Maps` — bundled `maps.json` + per-map files (`map_customs.json`, etc.). Markers, extracts, spawn points.
- `apolloClient.query(MapsQuery())` — for the info screen
- `apolloClient.query(BossesQuery())` — for boss data on detail
- RTDB `users/{uid}/customMarkers/{mapId}` — custom markers
- `UserSettingsModel.mapMarkerCategories`, `mapQuestSelection`, `defaultMap`

## Premium gating

- **Custom map markers** — likely premium-only (verify in `CustomMapMarkerAddActivity`).
- Static maps + info: free.
- Interactive map: free (markers themselves are free; CUSTOM markers are gated).

## Edge cases

- Interactive map performance — many markers can lag; cluster or virtualize when zoomed out.
- Tile loading offline — show local fallback if tiles can't be fetched.
- Lighthouse day vs night — currently a separate map asset; UI may not surface the toggle.
- Boss spawn windows — only certain spawn-time windows; not yet shown in UI.

## Acceptance criteria

- [ ] Three sub-screens accessible from drawer.
- [ ] Info list of all maps with metadata.
- [ ] Detail screen with bosses, keys, description.
- [ ] Static map viewer with zoom.
- [ ] Interactive map with custom tile overlay.
- [ ] Marker filters by category.
- [ ] Quest item markers driven by quest progress.
- [ ] Custom markers (premium) — add/edit/delete via RTDB.
- [ ] Map picker FAB.

## Rewrite notes

- **Drop Google Maps** if you can — the EFT map isn't geographic; you only need pan/zoom/markers on an image. MapLibre + custom raster source works fine and saves the Google Maps SDK weight + API key cost.
- The custom tile generation pipeline (PNG → tile pyramid) lives outside this repo. Document it for the rewrite.
- Maps screen is the heaviest UI in the app; profile and optimize.
- The static maps are large images; consider lazy-loading per-tab.
