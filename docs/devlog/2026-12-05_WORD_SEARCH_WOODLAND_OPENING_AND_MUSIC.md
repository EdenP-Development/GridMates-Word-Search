# December 5, 2026 — Word Search Woodland opening and Cozy Puzzle music

The owner asked to start the illustrated Beta 1 work and keep GitHub current. [Draft #200](https://github.com/EdenP-Development/GridMates-Word-Search/pull/200) started at `00a5fce059049d037a7ada0cb8ad4a6ea0756536` after the [soundtrack and scope audit](2026-12-05_WORD_SEARCH_BETA1_SOUNDTRACK_SCOPE_AUDIT.md). Build 126 is the signed fallback. Its archived APK SHA-256 matched `99fcbbfd9101e730251dd3c1ce443dcbef1d6e62e07e8f5ebe3401782baf2479`. The [signed 125 → 126 receipt](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/45577040557) covers the original save continuity.

## Woodland Getting Started

The proposed public IDs are `woodland-volume-one` and `woodland-getting-started`. The two boards were reproduced with the V2 source from build 126. The generator, journal codecs and original book recipe match the archived source. The board identity includes its letters and answer paths.

| Build 126 page | Proposed public page | Board | Board SHA-256 |
| --- | --- | --- | --- |
| `woodland-qa-page-one` | `woodland-getting-started-1` | 12×12 Relaxed, seed 171, 12 answers | `c69379c39ac14728774daf13d24d59448f096a86ad7a32b9d8695348bdb416e7` |
| `woodland-qa-page-two` | `woodland-getting-started-2` | 15×15 Classic, seed 172, 16 answers | `3b466946f356cd54384b1b4b61799fac2a130f6f95cb87812d14f10cb5096117` |

Page 1 has MUSHROOM, FOREST, BEAVER, BADGER, MOUSE, RIVER, ACORN, HARE, LEAF, PINE, TREE and FOX. Page 2 has THICKET, RACCOON, SAPLING, RABBIT, SPRUCE, OTTER, TRAIL, POND, NEST, FERN, HARE, LEAF, MOSS, PINE, FOX and OAK. They fit the Woodland theme and shorter boards introduce larger grids. An eight-direction scan found one placement per target. FOX, HARE, LEAF and PINE repeat across the two pages.

The matching illustrated cover and spine are in signed 126. The cover at `assets/ws36/covers/woodland.png` has SHA-256 `4c1ae817748efd56eb5bb788de93d57b53490cf862e481b945fe7cce303a58ec`. The spine at `assets/ws35/spines/woodland.png` has SHA-256 `5b0dd8a8019710ffee66d225151b87ade0dd8560ae245238c5dbd090027cb8f0`. [Cover provenance](../../design/visual-system/ws36-matched-books.json) · [Spine provenance](../../design/visual-system/ws35-library-bindings.json)

The backup restore path can accept a supplied exact page mapping. It validates both journals before committing either, preserves the source backup, and carries the mapped completion, bookmark, found words, hint steps, elapsed time and matching award. The award adopts the public ID once. Historical awards for other pages keep their existing identity. The Android rehearsal uses the cumulative QA catalog and disposable files with the actual portable backup manager. The two-page candidate catalog is confined to the rehearsal until the public edition is selected. The owner acceptance and public art and vocabulary decisions remain open.

## Cozy Puzzle

Reconstructed the 20-part Sudoku archive at [the hub's pinned recovery source](https://github.com/EdenP-Development/SudokuTogether/tree/8da457b1e6f835a33f1717db5ec03e872109f6a7) and independently matched the six AAC files with the [Cozy Puzzle manifest](https://github.com/EdenP-Development/Eden-Development-Standards/blob/8f1e4cefa73babfbefb236d976272bc46bf6b81c/audio/gridmates/library/v0.1/manifest.json). The Word Search track list pins those same exports and starts with *Warm Puzzle Time* on a fresh setup.

The opt-in Android QA build stages the six files from a verified local folder. Settings offers Music Corner with background music, previous and next, play and stop, and volume. Playback waits for the shared startup to finish and runs in the foreground with audio focus. Track, enabled state and volume are device-local preferences. Ordinary QA and release packaging keep audio assets absent. The internal build checks the APK after the ordinary artifacts are archived. The hub manifest does not authorize public distribution.

## Verification and handoff

Source `95641a566306d5bedce95f5960e8b0ed66e574db` passed [Android QA](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/47572088544) and [release packaging and art isolation](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/47572088571). The first repair run found a misplaced Settings parameter. Moving the Music Corner argument to the Settings screen corrected the compile failure. [Initial run](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/47571720775)

- The 33 local Kotlin and JUnit catalog, journal and migration checks passed. The six recovered tracks also decoded in full with FFmpeg.
- Android 35 passed the five startup tests and the Woodland restore case with Wi-Fi and mobile data disabled. The real backup manager carried the mapped completion and bookmark, found word, hint and elapsed time, and one award through restore and store reopen. The test uses a synthetic build-126-format backup. [Verified device report](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/47572088544/artifacts/15954249093)
- The independently downloaded ordinary QA ZIP was `965cb9a79ff362de5dee163730570898e7b9a5ff77ade28ebf8df4062b7c9b63`. Its 35,170,338-byte APK is `com.playereden.gridmates.wordsearch.qa`, code 120, SHA-256 `c3dd1c36066917fccb62db9d97632596135930bedd819046b40a12a7e0059e0f`. Both startup logo hashes passed and all 239 illustrated preview asset files matched signed 126. [QA ZIP](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/47572088544/artifacts/15954648557)
- The opt-in Android build reconstructed and packaged all six pinned AAC files uncompressed. Ordinary QA and release APK checks confirmed soundtrack assets were absent. The opt-in build was used for internal packaging verification. Handset listening and player controls remain open for physical testing. [Audio build log](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/47572088544/job/145837070158)

Continue from [draft #200](https://github.com/EdenP-Development/GridMates-Word-Search/pull/200). Use this first slice to select the full Woodland public edition, wire its approved assets into the release catalog, and rehearse a same-signer upgrade above 126. Listen to music and check interruptions on the owner handset before including audio in that release candidate. [Beta 1 readiness](../BETA1_ITCH_READINESS.md)
