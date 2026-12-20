# AGENTS.md — commit and release rules

This file is mandatory for every automated agent or contributor with push
access. Read it before changing a version, committing, tagging or publishing.
The public repository is the source of truth; a stale clone is not.

## Before any work

- `git pull --ff-only origin main`; if it cannot fast-forward, stop.
- `git status` must be clean. Do not overwrite or revert someone else's work.
- Only one agent or worktree may commit or release at a time. If another writer
  is active, stop and coordinate.
- Never force-push, amend published commits or move/delete tags.

## One version bump = one release

Do not bump a version unless you will finish the release in the same flow.
Never bump two versions and publish only the later one: the Releases page will
have a hole (0.6.6 is such a hole and must not be repeated). If you are not
releasing, do not change `versionCode` or `versionName`.

A release is complete only when all of these exist:

1. a commit with code, tests, `versionCode`/`versionName` and docs;
2. a tag `vX.Y.Z-betaN` on that commit, pushed;
3. a signed APK built from that commit, with version and signature checked;
4. a GitHub prerelease with the exact APK asset and release notes;
5. the docs pointer, stats and local `PROGRESS.md` updated.

## Release checklist

1. Pull and check the current version and release.
2. Choose the next patch version and increment `versionCode` by exactly 1.
3. Run the offline tests and build; install and verify on a device when possible.
4. Commit code, version, tests and docs together; do not mix unrelated changes.
5. Tag the version commit and push `main` plus the tag (never force).
6. Build and sign the APK from the tagged tree; verify `versionCode`,
   `versionName` and the existing certificate; record SHA-256.
7. Create the GitHub prerelease with the exact APK. Use the next number in the
   published beta sequence; do not invent a count.
8. Download the asset and compare SHA-256; make sure it matches the build.
9. Update the status/field-test/APK lines in `docs/ENGINEERING.md` and the local
   `PROGRESS.md`; the stats workflow refreshes the badges.
10. Do not replace the asset or move the tag after publishing; ship a new patch
    instead.

Current published beta sequence:

- `0.6.5` = 11th public beta
- `0.6.7` = 12th (0.6.6 was bumped but never published; do not backfill it)
- `0.6.8` = 13th
- `0.6.9` = 14th
- `0.6.10` = 15th
- `0.6.11` = 16th
- `0.6.12` = 17th
- `0.6.13` = 18th
- `0.6.14` = 19th
- `0.6.15` = 20th
- `0.6.16` = 21st
- `0.6.17` = 22nd
- `0.6.18` = 23rd
- `0.6.19` = 24th
- `0.6.20` = 25th
- `0.6.21` = 26th
- `0.6.22` = 27th
- `0.6.23` = 28th
- `0.6.24` = 29th
- next `0.6.25` = 30th

The 0.6.7 and 0.6.8 release notes were corrected to "Twelfth" and
"Thirteenth" on 2026-12-01. Keep new release notes consistent with this
published sequence, and never repeat the skipped release.

### Release follow-up and the stats workflow

Publishing a release starts `.github/workflows/stats.yml`, which pushes
`docs/STATS.md`, `docs/stats.json` and the badges to `main` with `[skip ci]`.
The docs-pointer commit must not be made on a stale `main`:

1. `git fetch origin main`
2. `git merge-base --is-ancestor origin/main HEAD`; if it fails, sync first.
3. Only then commit and push the docs pointer and beta-sequence updates.

If the push is rejected because `origin/main` advanced, do not force and do
not rebase a published branch. Inspect the divergence; a merge commit keeps
both histories and pushes as a fast-forward. Rebase or force-push requires
explicit human approval.

## Commit rules

- Imperative subject, one purpose; include the version in the release commit.
- Do not amend or force-push published commits or tags.
- If a pull is not fast-forward, stop and report; do not rebase or force without
  explicit human approval.
- Do not mark a stage done without tests/CI and, where relevant, a device check.
- Do not silently change release notes, version numbers, hashes or tags.
- Do not commit generated or local files:
  `PROGRESS.md`, `CODE-REVIEW-*.local.md`, `.serena/`, keystore/passwords,
  `.env`, `BUILD-KEY.local.md`, `build/`, `classes/`, `dex/`, `gen/`,
  `tools/classes/`, APKs, CSV dumps, local screenshots (`shot-*.png`,
  `publish-*.png`) or logs. The curated `docs/images/` screenshots are
  intentional.
- Never add a secret, local path, serial number or personal data to public docs.
- Run `git diff --check` and review the diff before committing.

## Build and verification

- `bash build.sh` must succeed. The authoritative offline suite list is
  `.github/workflows/test.yml`; it currently runs 19 suites (371 checks),
  including `RunBuilderTest`, `SparkSeriesTest`, `SparkScaleTest`,
  `SparkAxisTest`, `ChartSummaryTest`, `HistoryCellsTest`,
  `HistoryLayoutTest`, `HistoryCsvTest` and `NowRowsTest`.
- Use the existing signing key; never generate a new one for a release.
- Verify the APK with `aapt2 dump badging` and `apksigner verify`, and compare
  the GitHub asset by SHA-256.
- CI must be green. It includes the unsigned Android smoke build, APK
  inspection, zipalign check and both reproducibility comparisons.

## If something goes wrong

- Stop; do not rewrite history to hide it.
- Report the exact commit, tag, `versionCode` and hash.
- Recover with a new patch release, not by moving an existing tag or replacing
  an asset.
