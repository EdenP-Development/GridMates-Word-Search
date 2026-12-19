# December 6, 2026 — Word Search regular-chat handoff

The owner asked to do routine development in regular ChatGPT with GitHub before resuming visual implementation in Work. Their latest Library feedback is that neighboring books should sit close together, like books squeezed onto a real shelf. This checkpoint records that direction and establishes the next task in each environment.

## Start here

Resume [draft #200](https://github.com/EdenP-Development/GridMates-Word-Search/pull/200) on `feature/shared-startup-branding-2026-11-25`. Starting head `4d35ec3d9462f32503fa55a111f5100597db4a01` includes the shared troubleshooting handoff. Read the [Beta 1 release plan](../BETA1_ITCH_READINESS.md), the [product audit](../audits/2026-12-06_BETA1_PRODUCT_AND_REPLAY_AUDIT.md), and the [EdenP execution standard](https://github.com/EdenP-Development/Eden-Development-Standards/blob/4562edcddb8dd68cf77ad78ecb49210b9cbe0d53/README.md#owner-directed-execution-priority-2026-12-05).

- Build 127 is the signed owner playtest. Android verified its upgrade from 126, the test save and offline Music Corner controls. Build 126 is the archived predecessor. [Signing and upgrade test](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/47577101020)
- The newer cabinet polish is verified at `dcd13b384b2854fe22ea3d57b62b438eaea49fb0` on the separate QA channel. Android verified sparse shelves, slot replacement, book selection, large text and paging. Use the one-, two- and three-book screenshots as the comparison set. [Bookcase receipt](2026-12-06_WORD_SEARCH_BOOKCASE_VISUAL_POLISH.md) · [Emulator captures](https://github.com/EdenP-Development/GridMates-Word-Search/actions/runs/47671350246/artifacts/15997765606)

## Regular ChatGPT with GitHub

Start with the 21 reviewed Woodland pages and their [pinned board and ID mappings](../../design/woodland/beta1-woodland-review.tsv). Inspect the current release catalog, artwork packaging and save path. Carry the reviewed edition into the public variant through focused GitHub changes where the regular chat can do so. Keep completed and unfinished matching pages, bookmarks and rewards, and retain legacy progress for recovery. Record what was verified and what still needs the exact signed candidate. Continue with the Garden editorial review, Quick Play pack review, versioned Daily variety and release copy as capacity permits. Keep the existing product journal and GitHub handoff current.

## Next visual pass in Work

Use the current Android cabinet captures as the reference. Pack adjacent spine silhouettes tightly, with a thin edge or contact shadow where covers meet, so a row reads as a run of books. Keep the title areas legible and the click regions independently reachable. Decorative bindings should look like part of the same row. Give them the same close contact, keep their quieter finish and shorter height, and keep them outside book selection. Replacing a placeholder should preserve catalog order and keep the existing volumes anchored. Review the vertical gaps separately from the spine spacing.

Start with one integrated shelf comparison. If art changes help the shelf feel coherent, create the actual cabinet, shelf or spine assets in Work as separate, versioned layers. Use the existing GridMates palette and book style, preserve editable masters and hashes, and keep labels and click regions in the app. Compare the resulting shelf in the running Android app alongside Home, book details and the board. Check one and two launch books, an expanded case, large text, and paging before deciding which art to keep. [Shared artwork pipeline](https://github.com/EdenP-Development/Eden-Development-Standards/blob/4562edcddb8dd68cf77ad78ecb49210b9cbe0d53/ARTWORK_PIPELINE.md) · [Word Search art integration](../ASSET_CREATION_GITHUB_INTEGRATION_PLAYBOOK.md)

Use Work for bounded asset production, integration and visual/device verification where regular chat is insufficient. Use the existing owner-guided handset or TUBER route when a local device is needed. Codex stays a last-resort exception under the hub standard.

## Receipt

This is a documentation handoff. The runtime, art assets and signed build identity are inherited from the prior checkpoints. The horizontal spacing is open for the next Work pass. The immediate development task in regular chat is the release catalog and Woodland save mapping.
