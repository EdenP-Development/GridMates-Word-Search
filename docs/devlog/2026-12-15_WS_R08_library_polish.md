# December 15, 2026 — WS-R08 Library polish

Joseph flagged a visible shadow overlap in the five-book cabinet. ChatGPT Work continued from [WS-R07](2026-12-15_WS_R07_recessed_shelves.md) at 607683e3 on [PR #200](https://github.com/EdenP-Development/GridMates-Word-Search/pull/200), branch `feature/shared-startup-branding-2026-11-25`.

[Implementation f89d2135](https://github.com/EdenP-Development/GridMates-Word-Search/commit/f89d2135210ef74f99e5004e13d75b85183f7dc9) clips the cabinet lighting around the four daisy clusters. The outline follows the existing 887 × 1774 master. Check it again if the master or opening insets change. Illustrated bindings now use a narrower, fading contact shadow and skip the legacy second shadow. The shelf front grew from 15 to 18 dp within the existing 52 dp canvas and gained subtle grain. Shelf positions, book widths, artwork, previews, paging, Home and saves are unchanged.

Local WS16AT, BJ, BN and BR checks passed 23/23. [Android QA](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/49710438034) · [Release artwork isolation](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/49710438026)

[Android comparison](../../design/concepts/2026-12-15/library-polish.jpg) shows WS-R07 left and WS-R08 right, from bookcase-three-volumes.png in each report. The vertical cutoff through the corner leaves has cleared and the dark wedges at the book feet have receded. The captures use the debug software-rendered Library fixture.

- Release artwork isolation, compilation, unit tests and lint passed. [QA APK](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/49710438034/artifacts/16959197375) SHA-256 45746529ea2b810e0f7e2c325a1d459d4ae399f86ecce4490fb142e4b23cbd55. Local WS35 validation matched six bindings and three blank covers.
- [Device report](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/49710438034/artifacts/16959642319) contains 13 captures. Five startup, five restore, two Library journeys, one original edition and four layout cases passed. original-books.tsv matches the prior baseline byte for byte, preserving 63 boards and 1,092 placements.
- Android QA failed overall. As in R07, adb exited 255 during Ws72HomeFitAndroidTest#originalBooksShareOneHomePager after recording the test start. No assertion result or fresh Home capture. Cause unresolved.

Next isolate Home on a fresh emulator with logging during instrumentation and retain all carousel, viewport and return assertions. Check the system bar clearance before continuing the Home visual pass. Keep Garden and Space in QA pending durable save migration. Signed [128](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/49405493485/artifacts/16813714331) remains the fallback. No signing, merge, publication or save reset.
