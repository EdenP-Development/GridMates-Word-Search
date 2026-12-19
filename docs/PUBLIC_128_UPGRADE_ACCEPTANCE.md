# Public Woodland 128 — signed upgrade acceptance

## Verified foundation
- Source 89c17ac4266893f91d1fb8daf0c73983c127c08e: Android QA 49339997657 and release isolation 49339997645 passed.
- Unsigned 128 SHA-256: 0490a8b2fe765a04ba5b85f03a42db9c154b474ce5642b5b704b063df91d3393.
- Five startup and five migration device cases passed. The exact selected 12 artwork files and six audio tracks passed package verification.
- Signed install-over rehearsal: scripts/ws_public_woodland_upgrade_emulator.py.
- Signing preflight: tools/ci/sign_public_woodland_candidate.sh.

## Evidence tiers
1. Original signed 127 to signed 128: required for final upgrade acceptance. Baseline SHA-256 fa0f7fbe71c507b3a052690e6bd041363e0d820bebe14e8a43e1338405e48266, package com.playereden.gridmates.wordsearch.beta, pinned certificate c29c0c593ac99ae81b5a5aaf5fca37bbed3bbd419e8f08287296de6681babba3.
2. Reconstructed 127 from source 19f873ddcd67e66a4c97d2185de5c8cc2dcf2c3a with same certificate: engineering rehearsal only unless exact original SHA-256 matches. Do not weaken the original baseline gate.
3. Existing debug instrumentation: verified migration logic, not a substitute for actual signed install-over.

## Secure recovery
Original owner archive: Actions run 47577101020 artifact 15957491680, expires 2026-12-19 22:39 UTC. Recover using the original owner-controlled private decryption mechanism or use the previously delivered original APK. Verify hash before use. Do not upload plaintext APK or private key into the public repository, public artifacts or logs. Do not create new signing identities or expose repository secrets. The connector does not currently provide a private file transfer into the trusted runner.

## Independent progress while recovery is blocked
- Review public library rendering and developer-control visibility against selected art.
- Review the upgrade rehearsal against actual portable backup serialization.
- Verify legacy journal retention separately from the exported public journal comparison.
- Keep the established signing helper fail-closed.
- Keep publication blocked pending signed upgrade acceptance, physical device review and rights authorization.

## Release status
No signed 128 has been generated. No publication authorization has been granted. This is an acceptance plan, not a completed test receipt.
