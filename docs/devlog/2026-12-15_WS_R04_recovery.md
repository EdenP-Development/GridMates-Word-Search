# December 15, 2026 — WS-R04 recovery and three-book review

Joseph asked to recover the work after the conversation ended. ChatGPT Work verified [PR #200](https://github.com/EdenP-Development/GridMates-Word-Search/pull/200), branch feature/shared-startup-branding-2026-11-25. The [previous journal](2026-12-14_WS_R04_woodland_journal.md) recorded working Woodland resume and an incomplete emulator suite at 271accd. Signed [128](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/49405493485/artifacts/16813714331) remains the fallback.

## Recovered work

- c4cc3d9f added the sunflower and planet masters, scenery, shared cloth covers, shaped spines and themed journal rendering. See the [manifest](../../design/visual-system/ws35-library-bindings.json). The owner approved the direction and flagged flat bindings. Visual acceptance is open.
- 5a0e157c separated offline verification, edd0dfca reused cabinet decodes and balanced cases, b38adfaf reduced layout emulator pixel workload while preserving dp. The complete suite passed after these changes. Earlier adb 255 cause remains unconfirmed.
- This recovery adds documentation and resized contact sheets from all 14 Android PNGs. No app edits, new build, signing, save changes, release expansion or publication.

[Home, Library, three previews and Woodland chapter](../../design/concepts/2026-12-15/clothbound-review.jpg) · [Sparse, blank, short, large type, full, overflow and bookmark](../../design/concepts/2026-12-15/cabinet-checks.jpg)

## Evidence

[Tested source](https://github.com/EdenP-Development/GridMates-Word-Search/commit/b38adfafea00a5a745d629a8616c8e40108c7943) passed [Android](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/49640137197) and [art isolation](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/49640137183).

- [Device report](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/49640137197/artifacts/16927677686) ZIP SHA-256 c8a41089554493fbea526ad46211b895cfd9996a70c129282083d50ab57a9b20. Eight reports total 18 successful tests (5 startup, 5 restore, 7 bookcase, 1 Home). Home measured zero vertical scroll at 707.27 dp. Home groups 45 QA pages while original previews use 21 each. Review that discrepancy before shipping.
- Local check of original-books.tsv verified board dimensions, word letters and straight contiguous paths for 1,092 placements on 63 boards across three volumes. These checks do not prove durable migration.
- [QA debug APK](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/49640137197/artifacts/16925663989) SHA-256 c9d88a5d84cd90eabfad75af2e15fc89b47a8a91cadb10a415f8bb748d3e8b20. Rebuilt WS35 resources locally and verified debug packaging with tools/asset_pipeline/ws35_library_bindings.py. No owner install.

## Next pass

Keep the raised bands and distinct emblems. Quiet the gold and framing around the books with shared walnut pieces on Home and Library. Match the subdued blank covers to the cloth bindings. Compare the same native layouts and capture Garden and Space interiors. Retain the carousel, tight spines, Coming Soon, paging, accessible navigation and bookmark return. Check tablets, large journal text and handset behavior. Keep release Woodland only until durable migration qualifies.
