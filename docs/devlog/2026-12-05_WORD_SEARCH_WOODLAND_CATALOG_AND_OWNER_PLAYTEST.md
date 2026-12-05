# December 5, 2026 — Woodland catalog review and soundtrack playtest

The owner asked to continue toward an illustrated itch.io Beta 1 with the six Cozy Puzzle tracks. Work resumes on [draft #200](https://github.com/EdenP-Development/GridMates-Word-Search/pull/200) from commit `b44fad4347c131086ea566f0079ee4e0c53068c4`. The [opening chapter receipt](2026-12-05_WORD_SEARCH_WOODLAND_OPENING_AND_MUSIC.md) records Android restore and audio packaging evidence for the preceding source. [Signed 126](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/45577040557/artifacts/15004778367) is the last verified owner-playtest APK.

## Woodland volume

The [21-page editorial review](../../design/woodland/beta1-woodland-review.tsv) records ordered answers and exact board hashes for the eight chapters in build 126's original Woodland volume. Kotlin 2.1.20 reproduced all 21 boards from the original recipes and the frozen Woodland word pack. The two introductory hashes match the preceding pass. The grid scan found one placement for each of the 364 listed targets, representing 144 distinct words. POND appears on eight pages. The 20×20 A Bigger Challenge page has 24 targets and follows the 12×12 and 15×15 opening boards.

Birdsong's three boards mix woodland words with bird names. The smallest has only RAVEN. Two of three By the Stream boards likewise have a broad woodland mix. The review proposes Woodland Neighbors and Woods and Water as labels for those exact boards. That preserves board identities for a future migration and gives the dedicated topic material space in later editions. The original 21 pages are the proposed first edition. Garden, Space and alternate Woodland editions stay in this owner playtest while the release shelf and art are reviewed. Public album goals should use the final edition's actual page count.

The full-volume [core test](../../core/src/test/kotlin/com/playereden/gridmates/wordsearch/core/WoodlandBetaCatalogReviewTest.kt) checked every exact page as both a completed and unfinished page. Each scenario kept the matching bookmark, found word, hint, time and single award. The two source journal bytes remained usable as-is. All 34 targeted JUnit tests passed using Kotlin 2.1.20, including catalog, journal and mapping behavior. This is an in-memory review of the proposed first volume. Build 127 keeps the legacy page IDs.

The [itch draft](../BETA1_ITCH_LISTING_DRAFT.md) has the listing, devlog, creator credit, audio attribution, disclosure choices and handset checklist. It assumes the proposed solo-first launch scope and lists the acceptance gates for the exact public APK.

## Build 127 owner playtest

Build 127 uses the beta package and pinned build 126 signing certificate. It retains the illustrated QA-derived catalog and existing book IDs for a full install-over. It stages the six exact tracks only for the opt-in build, with Warm Puzzle Time first. The signing workflow compares the preview assets against 126, checks each packaged track and runs the 126 → 127 install-over and backup comparison before archiving the signed output. The archive is encrypted for owner delivery because Word Search's GitHub repository is public. The signing branch is separate from the base of draft #200.

Build and emulator results are pending. A physical listening pass still covers volume, Home/resume, audio interruption and backup restore. The public catalog wiring and verified remapping, public launch scope for Together, exact credits and distribution receipt, final listing and handset acceptance remain open.
