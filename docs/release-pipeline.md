# MELORA controlled release pipeline

Four gates, in order: **Prepare -> Review -> merge metadata PR -> Publish**.
Production `distribution/updates.json` is never written directly by a workflow.
Prepare opens/updates a metadata PR, Review binds to the exact candidate, a
human merges that PR, and only then may Publish create and publish the GitHub
Release. The `melora-release` GitHub Environment is an additional approval
layer, not a substitute for the Review and merged-metadata checks.

## A. Prepare - `.github/workflows/release-prepare.yml`

Manual `workflow_dispatch` from `main`, with versionName, versionCode, tag
(must be `v<versionName>`) and minimum eligible version.

- Builds Full, stages/normalizes every APK to `Melora-full-<abi>-release.apk`,
  and verifies package ID, versionName/versionCode, ABI and the Full marker for
  every APK.
- Collects the SHA-256 signer fingerprint of every APK and passes all of them
  to the validator. The validator also byte-checks size/SHA-256 against the
  candidate manifest.
- Writes a candidate manifest only if validation passes. The candidate artifact
  (`release-candidate`) contains the APKs, `SHA256SUMS.txt`, signer
  certificates, `REPORT.txt`, `updates.json` and `candidate-identity.json`
  binding the run ID, branch/SHA, tag/version and artifact digests.
- Copies the candidate manifest to `distribution/updates.json` in the runner
  and creates/updates PR branch `release/metadata-<tag>` against `main`. The PR
  body contains a machine-readable candidate block (Prepare run ID and manifest
  SHA-256). Because PRs created with `GITHUB_TOKEN` do not trigger
  `pull_request` workflows, Prepare then explicitly dispatches Review with the
  Prepare run ID and metadata PR number.
- Never creates a GitHub Release or tag.

Permissions: `contents: write`, `pull-requests: write`, `actions: write`
(the last only to dispatch the bound Review run).

## B. Review - `.github/workflows/release-review.yml`

Runs for candidate metadata branches (`release/metadata-*`) and on manual
`workflow_dispatch` with a Prepare run ID (optionally bound to a metadata PR).

Review fails closed unless all of the following hold:

- The referenced Prepare run is verified through the GitHub API: same
  repository, `.github/workflows/release-prepare.yml`, successfully completed,
  `workflow_dispatch`, from `main`.
- The downloaded `release-candidate` artifact's `candidate-identity.json`
  matches that run, the candidate manifest digest, tag/version and artifacts.
  For a PR review, the PR head manifest and PR-body candidate block must match
  the artifact exactly. For a bound manual review, the metadata PR is fetched
  via the API and its head branch/SHA are recorded.
- Badging (package/version) and signer fingerprints are recomputed for every
  APK. For PR-triggered reviews, the trust fingerprints are read from the PR
  base signing manifest, not from a PR-modified signing file.
- The validator runs without `--skip-artifacts`: schema, package, channel,
  descending/unique releases, legacy packages, all artifacts structurally, and
  the candidate release's APK bytes, sizes, checksums, signer certificates,
  notes file/URL, duplicate ABI/files and unexpected APKs.
- A successful run uploads `release-review-report/review-identity.json` binding
  the Review run ID to the Prepare run ID, candidate manifest SHA-256,
  tag/version, artifact set and, when bound, the metadata PR number/head SHA.
  Failed/skipped/cancelled/missing reviews produce no usable identity for
  Publish, and Publish independently checks the Review run conclusion.

Permissions: `contents: read`, `pull-requests: read`, `actions: read`.

## C. Merge gate

A human reviews and merges the candidate metadata PR
(`release/metadata-<tag>` -> `main`). No APK is publicly available before this
merge: Prepare has created no release, and the manifest URLs in the merged
metadata are only activated by the Publish step below.

## D. Publish - `.github/workflows/release-publish.yml`

Manual `workflow_dispatch` with `prepare_run_id`, `review_run_id`,
`metadata_pr_number` and `tag`, protected by the `melora-release` GitHub
Environment (required reviewers there are a GitHub-side setting and are not
verified by local checks).

Publish fails closed unless all of the following hold:

- The metadata PR is verified via the API as closed/merged into `main` in this
  repository, from `release/metadata-<tag>`, with a candidate body block whose
  Prepare run ID and manifest digest match the inputs and merged file.
- The Prepare run is verified via the API (same repository, Prepare workflow,
  successful, `workflow_dispatch`, from `main`).
- The Review run is verified via the API (same repository, Review workflow,
  successfully completed) and its `review-identity.json` matches the Prepare
  run, candidate/merged manifest digest, tag/version, artifact set and, when
  bound, the metadata PR number/head SHA.
- Checkout is the PR merge commit. Badging/signers are recomputed for every
  APK and the validator re-validates the merged manifest against the exact
  candidate APK bytes, including signer certificates. No `--skip-artifacts`.
- No release already exists for the tag, and any pre-existing tag must point
  to the merge commit.
- A draft release is created at the merge commit with only the merged
  manifest's APKs. Uploaded asset names, sizes, URLs and digests (when GitHub
  reports them) are verified against the merged manifest before the draft is
  published with `gh release edit --draft=false`, followed by a final asset
  verification.

Permissions: `contents: write`, `pull-requests: read`, `actions: read`.

## Validator

`scripts/release/validate_release_candidate.py`:

- `prepare` preserves older valid releases, inserts the new candidate release
  in descending versionCode order, and writes the candidate only on success.
- `validate` with an expected version/tag validates that (newest) release and
  byte-checks its APKs. Without an expected release it structurally validates
  all releases; `releases: []` is valid only as a baseline with
  `--allow-empty-releases` and no expected release. Multiple valid releases
  are supported. Every validation failure exits nonzero.
- `finalize` is an offline helper only (not used by Publish): it rewrites asset
  URLs by tag/filename and returns nonzero without writing on error.

Current production `distribution/updates.json` intentionally remains schema 2,
`org.melora.music`, `stable`, version `2.5.3` / code `65`, with
`"releases": []` until a real release is prepared, reviewed, merged and
published through the sequence above.

## Required GitHub-side setup (not locally verified)

- Repository secrets used by Prepare build/signing steps (names only):
  `MELORA_SIGNING_KEY`, `MELORA_KEYSTORE_PASSWORD`, `MELORA_KEY_ALIAS`,
  `MELORA_KEY_PASSWORD`, plus the existing Sentry/Last.fm/Discord build secrets
  consumed from `local.properties`. Do not commit values.
- `melora-release` Environment must exist with required reviewers/admins as
  desired; branch protection for `main` should require review. These settings
  cannot be inspected from this checkout and are not claimed as configured.
- The workflows are local until the release-infrastructure commit is approved
  and pushed; dispatching them against production requires them to exist on
  the dispatch branch (`main` for Prepare/Publish checkout semantics).

## Safe testing without publishing

- Run the validator against synthetic fixtures in a temporary directory (empty
  baseline, one candidate, multiple releases, and negative cases for package,
  version, tag, signer, ABI, size and checksum). This proves local validation
  logic only.
- For an end-to-end GitHub test, replicate the three workflows in a disposable
  repository/fork with test signing material, a test tag and a test metadata
  PR. Never dispatch Prepare/Publish against production for a dry run, and
  never merge a test metadata PR into production `main`.
- The real GitHub redirect test in `docs/github-redirect-test.md` remains
  unperformed.
