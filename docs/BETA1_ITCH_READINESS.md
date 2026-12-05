# GridMates: Word Search Beta 1 on itch.io

The release target is an illustrated Android beta under Spudacus. Keep the Shelf, Quick Play, Daily Puzzle, and local Collection usable offline. A public book edition needs a reviewed vocabulary and page manifest plus clearance for the artwork it uses. Player-facing Nearby scope depends on a current two-phone test.

## Verified starting point

| Item | Evidence |
| --- | --- |
| Latest signed owner playtest | Build 126 on `ci/word-search-beta-signing`, source `96d03402ee8249a9dfd62304d334ad370925caf9`. The owner gave positive feedback on the launcher. Full handset release acceptance is open. [Draft #199](https://github.com/EdenP-Development/GridMates-Word-Search/pull/199) |
| APK identity | `com.playereden.gridmates.wordsearch.beta`, version `0.9.75-beta.1-gridmates-icon-playtest`, code 126. Minimum API 26, target API 35. APK SHA-256 `99fcbbfd9101e730251dd3c1ce443dcbef1d6e62e07e8f5ebe3401782baf2479`. Certificate SHA-256 `c29c0c593ac99ae81b5a5aaf5fca37bbed3bbd419e8f08287296de6681babba3`. |
| Upgrade | Android 35 verified signed 125 → 126 with a complete test save, book bookmarks, page sessions, and the unfinished Woodland puzzle. QA v120 uses a separate package. [Run](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/45577040557) |
| Recovery | The hub recorded a complete private retrieval and checksum match for the 126 APK archive and its device evidence on November 30. Independent owner recovery of the beta signing key remains unconfirmed in the registry. [App registry](https://github.com/EdenP-Development/Eden-Development-Standards/blob/main/APP_REGISTRY.json) |
| Branding | The owl matches the GridMates launcher geometry and green surround. The two-logo startup passed automated Android checks in [draft #200](https://github.com/EdenP-Development/GridMates-Word-Search/pull/200), with the 4.2-second Word Search timing trial. [Device report](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/47551774205/artifacts/15945884430) |

Build 126 is the first-public-release rehearsal baseline. Its APK contains 239 preview files under `assets/ws*` and includes the debug bookshelf, lexicon, and developer implementations. The ordinary release source set has an empty book catalog. A publishable illustrated beta therefore needs an explicit reviewed catalog and artwork selection wired into its release build.

## Before publication

| Gate | Remaining work |
| --- | --- |
| Playable catalog | Review the launch books and Quick Play vocabulary. Freeze exact book, chapter, and board manifests. Use public IDs for the reviewed editions and map preview progress only where the page and board identity are verified. Preserve portable profile, Solo, Daily, and Collection progress. [Editorial and catalog issue](https://github.com/EdenP-Development/GridMates-Word-Search/issues/120) |
| Assets and credits | Select the illustrated covers, spines, UI art, portraits, and fonts the public build needs. Match each selected export to its provenance and distribution scope. Keep prototype comparisons, test board packs, and developer controls in QA. Use Spudacus as the creator credit. [Asset licensing](https://github.com/EdenP-Development/Eden-Development-Standards/blob/main/ASSET_LICENSING.md) |
| Exact release APK | Build above code 126 under the established beta package and certificate. Verify clean launch, signing, permissions, and archive hashes. Test install-over from the retained 126 APK plus export and restore from QA. Exercise any catalog migration with both a completed page and an unfinished page. [Master release checklist](https://github.com/EdenP-Development/Eden-Development-Standards/blob/main/RELEASE_CHECKLIST.md) |
| Handset play | Check first launch, tap and Back to skip branding, Quick Play, Daily, browsing and resuming a book, and backup/restore. If Nearby ships as a public feature, verify discovery, word selection, and reconnect on two physical phones in the modes listed on itch. Record any owner-approved deferrals. [Two-phone issue](https://github.com/EdenP-Development/GridMates-Word-Search/issues/53) |
| Itch page | Prepare actual Android screenshots, a Word Search cover, an evergreen description, install and update instructions, and a brief first-person Beta 1 devlog. Verify privacy, credits, and the actual AI disclosure categories. Use itch comments for ordinary feedback. After the owner approves the exact APK and page, verify the public download and record its URL and checksum. [Itch publishing guide](https://github.com/EdenP-Development/Eden-Development-Standards/blob/main/ITCH_PUBLISHING_GUIDE.md) |

## Build 126 source and data inventory

This is an engineering inventory for preparing the final receipt. Recheck it against the public APK and its selected feature set.

| Scope | Source finding | Release check |
| --- | --- | --- |
| Vocabulary and boards | First English pack records `owner_release_approved: false`. Preview editions include reserved QA page IDs and later frozen boards. [Authoring record](../data/lexicon/authoring/en-v1/README.md) | Review the selected words, provenance, and reuse terms. Freeze the release manifests and validate all boards. |
| Visuals and fonts | The APK contains the versioned owl and 239 illustrated preview files, with five font license notices. [Owl manifest](../design/visual-system/masters/ws-launcher-owl-v1/manifest.json) · [Font register](../design/font-library-approved-b5.json) | Carry approved assets and required notices only. Record the exact credits and any remaining owner rights evidence privately. |
| Local saves and backups | Profiles, puzzle progress, bookmarks, rewards, and settings are stored on-device. Android OS auto-backup is disabled. The game offers a manual export and import through Android's file picker. [Manifest](../app/src/main/AndroidManifest.xml) · [Backup implementation](../app/src/main/java/com/playereden/gridmates/wordsearch/GameBackupManager.kt) | Describe which fields transfer from QA and what happens to preview-only pages. Test cancel and restore from a noncritical backup before signing off. |
| Nearby | Uses Android local discovery and peer TCP. Display names, gameplay, and chat can be shared with the connected player. Build 126 declares Internet, network state, and Wi-Fi state permissions plus the AndroidX own-package receiver permission. [Nearby implementation](../app/src/main/java/com/playereden/gridmates/wordsearch/NearbyCoopRuntime.kt) · [Packaged permission output](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/45577040557/job/139081640048) | Verify actual peer data on the final build and explain the on-device and local-network behavior in the privacy notice and listing. |
| Optional result sharing | The game can open Android's share sheet for a generated result image. The file provider gives temporary read access to the selected image. [Result sharing implementation](../app/src/main/java/com/playereden/gridmates/wordsearch/ResultPostcard.kt) | Confirm the final share preview and disclose that the chosen receiving app handles the shared copy. |

Space album expansion and larger vocabulary milestones can follow the first focused beta. The hub's Cozy Puzzle soundtrack is a separate adoption milestone. It can reuse the six exact tracks and existing provenance record when ready for Word Search audio controls and device tests. [Shared audio library](https://github.com/EdenP-Development/Eden-Development-Standards/blob/main/audio/gridmates/library/v0.1/README.md)
