# Contributing to MELORA

Thanks for wanting to help! The short version:

1. **Start from an issue for anything sizeable.** Open one first (or pick an existing one)
   so the change is agreed before the code exists.
2. **Fork and branch from `main`.** `main` is the default and integration branch.
   Core-library changes (`core/`) belong in
   [Melora-Core](https://github.com/rakeshjagganadh/Melora-Core) first — land them there,
   then bump the submodule gitlink here.
3. **Follow the code around you.** Kotlin official conventions, Compose
   single-source-of-truth, Clean Architecture layer rules — match what the neighbouring
   files already do. Keep platform code in its source set.
4. **Fill in the PR template.** All of it, including the checkboxes.
5. **Translations** are edited directly in `composeApp/src/commonMain/composeResources`
   (and release notes in `changelogs/<version>/`) in your PR — this fork does not use the
   upstream Crowdin project.

Before opening a PR, run the checks relevant to your change, for example:

```bash
./gradlew :domain:jvmTest :data:jvmTest
./gradlew :androidApp:assembleDebug
```

## AI policy

AI-assisted contributions are welcome. AI-*driven* ones are not:

- A human must have **written or personally reviewed every line** of the PR and be able to
  answer review comments about it. "The agent wrote it, I skimmed it" does not count.
- **Unattended agent submissions** — PRs fired at this repository by coding agents without
  a human shaping and checking the result — are closed automatically by the triage
  workflow, on sight, without individual discussion.
- **Commits carrying AI co-author trailers** or "Generated with …" markers are rejected
  the same way — a leftover trailer is the tell that nobody proofread the output. Squash
  them out before opening the PR.

This is not hostility toward AI tooling — plenty of this project is built with it. It is
the difference between a contribution someone stands behind and unreviewed output pointed
at maintainers. Review time is the scarcest resource this project has.

## Never commit secrets

No keystores, passwords, tokens, `local.properties` or machine-local files in commits.
Release signing and service credentials come from environment variables / CI secrets
(see the README's build section).

## Code of conduct

See [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md).
