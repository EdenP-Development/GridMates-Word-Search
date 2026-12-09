# December 5, 2026 — Word Search Beta 1 hub alignment

The owner asked to resume Word Search's itch Beta 1 work and apply the updated EdenP Development standards. This pass repaired the shared startup draft and reconciled the original beta evidence with the new release, preservation, and rights guidance. [Hub snapshot](https://github.com/EdenP-Development/Eden-Development-Standards/tree/6aac8260fe6eecb931b6dee1de72da78819c8cd3) · [Beta 1 readiness](../BETA1_ITCH_READINESS.md)

## Starting point

- The latest signed owner playtest was build 126 at `96d03402ee8249a9dfd62304d334ad370925caf9`. Its owl launcher uses the GridMates standard. Signed 125 → 126 and the full test save passed. The owner gave positive feedback about the launcher. The hub recorded private archival and verified retrieval for 126 and its verification ZIP on November 30. [Build 126 receipt](2026-11-25_WORD_SEARCH_GRIDMATES_LAUNCHER_STANDARD.md) · [Hub registry](https://github.com/EdenP-Development/Eden-Development-Standards/blob/6aac8260fe6eecb931b6dee1de72da78819c8cd3/APP_REGISTRY.json)
- Draft #200 started at `555273bd9eedd42a39f1a3a84817b8d7e98808a9`. Its former Android and Art Lab runs stopped compiling the Gradle script because Android's Kotlin DSL `java` accessor shadowed the package-qualified imports. The draft now incorporates the build 126 source through `1e0f804ab09a3c00022338ad3a35d43fc3715631`. [Old Android run](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/45573661331) · [Old Art Lab run](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/45573661287)

## Repair and scope

The startup task imports Java's `URI` and `MessageDigest` directly. The first repair brought both builds far enough to expose missing dependencies between logo generation and Android lint. The corrected task registers its output through Android's generated-asset API, following the existing book asset tasks. Both package checks verify the exact Spudacus and GridMates PNG hashes. [First repair Android run](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/47551232334) · [First repair Art Lab run](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/47551232339)

Word Search uses the two-stage startup trial from the hub with 300 ms in, 1500 ms hold, and 300 ms out per logo. The overlay uses the two exact hub assets and offers tap and Back skip. The native Android readiness splash and existing Word Search package and save configuration remain in use. [Startup standard](https://github.com/EdenP-Development/Eden-Development-Standards/blob/6aac8260fe6eecb931b6dee1de72da78819c8cd3/branding/game-startup/v1.0/README.md)

## Verification on `0f66be0a5e28784d5e8d92293f934252a2149201`

| Check | Result |
| --- | --- |
| Android QA | Core and app unit tests, lint, Android test compilation, and QA assembly passed. [Android run](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/47551774205) |
| Offline startup cases | Five Android 35 Compose overlay tests passed with Wi-Fi and mobile data disabled. They used the real bundled artwork to verify stage order and skip, and exercised the reduced-motion, restored entry, and stop/resume paths. [Device report](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/47551774205/artifacts/15945884430) |
| Artwork and isolation | Both logo hashes matched in the QA build and the ordinary unsigned release build. The separate release-art and preview isolation checks passed. Direct QA APK inspection matched all 239 preview files in the signed 126 APK. [Art Lab run](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/47551774159) |
| QA build | Code 120 on `com.playereden.gridmates.wordsearch.qa`. APK size 35,153,954 bytes. APK SHA-256 `fcb93d11cbbc65276ff752261e4dff563abdc115c4a88931ababe95556de05be`. [QA APK ZIP](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/47551774205/artifacts/15945922924) |

The startup cases mount the actual overlay in a Compose test activity. A new signed beta build, measured cold-launch timing on a real phone, TalkBack review, and a physical upgrade from 126 remain open. Build 126 is the signed fallback and draft #199 remains the signing baseline. [Signed APK ZIP](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/45577040557/artifacts/15004778367) · [Draft #199](https://github.com/EdenP-Development/GridMates-Word-Search/pull/199)

## Release handoff

Start the illustrated public catalog with selected and reviewed book pages, vocabulary, and artwork. Build 126's preview content and developer tools are useful QA evidence. Public editions require stable public IDs, a verified save transition, and an exact launch manifest. The readiness checklist records the build 126 data inventory, remaining rights review, two-phone Nearby scope, and the Word Search itch package. The Cozy Puzzle soundtrack and larger vocabulary expansion remain separate milestones. [Word Search itch readiness](../BETA1_ITCH_READINESS.md) · [Startup draft](https://github.com/EdenP-Development/GridMates-Word-Search/pull/200)
