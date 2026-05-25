# OCR — Item Scanner

Use the device camera to scan the in-game flea market screen, OCR item names, and show the user current flea prices for each item — a quick "is this profitable?" workflow.

## Status

Marked "Alpha" in drawer badge and README. Accuracy is hit-or-miss; lives in the Tools section.

## Entry point

Drawer (Tools): "Item Scanner" (id 407, sentinel `item_scanner`) → `ItemScannerActivity`.

## Screen — `ItemScannerActivity`

- CameraX preview (PreviewView in Compose via `AndroidView`)
- Capture button → grabs frame, runs ML Kit Text Recognition
- OCR result: extracted strings
- Match each string against `tarkovRepo.getAllItems()` (fuzzy match on `Name` / `ShortName`)
- Display matched items as a list with their current prices
- Tap → flea item detail

Permission: Camera (`Manifest.permission.CAMERA`) requested at activity start using `kpermissions`.

## Data sources

- `tarkovRepo.getAllItems()` for fuzzy matching
- ML Kit Text Recognition v1 (`com.google.android.gms:play-services-mlkit-text-recognition`)
- CameraX (`androidx.camera`)

## ViewModel — `ItemScannerViewModel`

- `scanResults: LiveData<List<MatchedItem>>` — pairs of OCR text → resolved item
- `isScanning: LiveData<Boolean>`

## Edge cases

- OCR confidence low → show "?" placeholder, manual search.
- Multiple items match → list all sorted by confidence.
- Words like "PCS" or numerical prices in OCR text → filtered out before matching.
- ML Kit model not downloaded yet (first run) → download progress shown.
- Camera permission denied → settings prompt.

## Premium gating

Possibly premium-only (verify; the "Alpha" badge suggests it ships free for testing).

## Acceptance criteria

- [ ] Camera preview with capture button.
- [ ] Text recognition via ML Kit.
- [ ] Fuzzy match against items.
- [ ] Show resolved items with current prices.
- [ ] Tap → flea detail.
- [ ] Handle camera permission gracefully.

## Rewrite notes

- Live continuous OCR (per-frame analysis) instead of single-shot capture for better UX.
- The fuzzy match should use a proper algorithm (Levenshtein with caps + a trie of all item names) for speed.
- Move ML Kit text recognition to v2 (bundled, not Play Services).
