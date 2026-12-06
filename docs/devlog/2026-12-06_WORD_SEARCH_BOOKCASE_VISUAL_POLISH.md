# December 6, 2026 — Illustrated bookcase polish

The owner asked for a more visually consistent Library that feels like real furniture and includes placeholder books as the collection expands. The [product audit](../audits/2026-12-06_BETA1_PRODUCT_AND_REPLAY_AUDIT.md) used signed build 127 captures and found that strong cover art already establishes the game's identity. The busy orange wood and tall decorative spines compete with the playable books, especially on a sparse shelf.

This pass started at [draft #200](https://github.com/EdenP-Development/GridMates-Word-Search/pull/200), `d16d00a730a178c445a8118d774d1c74cbbc6a47`. Signed 127 remains the cumulative owner playtest. Its [Android upgrade and soundtrack receipt](2026-12-05_WORD_SEARCH_WOODLAND_CATALOG_AND_OWNER_PLAYTEST.md) records a passing signed upgrade from 126, savestate continuity, and offline music controls. The 21-page Woodland catalog has exact mappings tested in source and still needs public-variant integration.

## Design and implementation

- Keep the walnut cabinet, gold and green controls, native spine labels and the cover preview. Share a calmer walnut tone across the current front, backboard and shelves.
- Make anonymous bindings lower and quieter than playable volumes. Vary their heights, keep them settled on the shelf, and retain the established slot spacing. They have no title, click action or spoken book label. Real books replace those bindings in catalog order. Only playable inventory determines the number of cabinet pages.
- Retain source artwork and existing presentation IDs. The Play Home artwork and book preview covers already share the same palette and bindings. This pass changes presentation in the existing illustrated Library and preserves its established save path.

## Verification and next

The Android tests exercise the real shelf presentation with one, two and three books, a decorative binding becoming a playable slot, cover preview navigation, 320dp/200% text, and additional cabinet paging. Three screen captures are expected from the existing Android QA workflow. Results are pending. No signed APK was requested for this visual pass. Use signed 127 as the comparison build.

Review the actual captures for hierarchy, gaps, shelf contact and consistency with Home. Keep the cabinet as a distinct design milestone and carry the accepted visual direction into the public Woodland release path.
