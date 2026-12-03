# Contributing

## Pull request titles follow Conventional Commits

This repo uses **squash merges only**: the PR title becomes the commit on `main`, and commits on `main` become the changelog. The release tooling (Release Please) parses PR titles to decide the next version and to group changelog entries — a non-conforming title silently drops out of the release notes.

Use these prefixes in PR titles:

- `feat:` — new behaviour → bumps the minor version
- `fix:` — bug fix → bumps the patch version
- `deps:` — dependency updates → bumps the patch version and shows up in the release notes under "Dependencies"
- `chore:`, `docs:`, `refactor:`, `test:`, `perf:` — no version bump on their own
- Breaking changes: add `!` after the type (e.g. `feat!:`) or a `BREAKING CHANGE:` footer in the PR body — bumps the major version and surfaces the change prominently in the changelog

Example: `fix: metadata pairing when a version exists in multiple repos`

### Dependency updates: `deps:`, not `chore:`

Title PRs that update dependencies with `deps:` (e.g. `deps: update BouncyCastle to 1.87`) — it is the conventional-commit type release-please treats as a releasable unit, so those updates open/refresh the release PR on their own and land in the notes' "Dependencies" section. `chore:` hides the entry from the notes and does not trigger a release.

The split by visibility, not by strict accuracy:

- `deps:` — updates whose effect a plugin consumer can notice (runtime dependencies like BouncyCastle, anything affecting publication-date verification).
- `chore:` — build-time-only updates that never reach consumers (junit, gradle wrapper, github-actions, tool plugin id renames). These are intentionally invisible; if one ever matters, mention it while editing the release PR.

## Release process

1. Merge conventional PRs to `main`.
2. **Release Please** maintains a single standing release PR containing the version bump (`build.gradle.kts`) and the proposed `CHANGELOG.md` entries, generated from merged PR titles.
3. **The release PR is a proposal — edit it.** Reword entries, delete entries that don't belong, restructure as needed. Nothing reaches the changelog that a human didn't merge.
4. Merging the release PR is the release: it tags `vX.Y.Z` and creates the GitHub Release with your edited notes.
5. The tag push triggers the `publish` workflow, which signs and uploads to Maven Central (Central Portal).

### Release quirks worth knowing

- **`chore:` and `docs:` PRs are hidden from the changelog sections** by release-please's default configuration (feat/fix/perf/revert, plus this repo's additions `deps` and `refactor`). Unhiding `chore` is not a good fix: making `chore` a visible type also makes it a version-triggering type upstream. Expect PRs to "disappear" from release notes silently; if an entry matters, reword it into an existing shown entry while editing the release PR — or title the PR with a visible type in the first place (`deps:` for dependency updates).
- **The GitHub Release body is regenerated from the bot's internal notes**, not from `CHANGELOG.md`. Manual changelog edits do not flow into the release page — fix the published page afterwards with `gh release edit vX.Y.Z --notes ...` if the two must agree.
- **When superseding a manual release step with automation, delete any artifacts the manual step already created.** A stale manually-created tag pointing at the wrong commit silently breaks the flow: release-please treats it as the last release (double-counting features into the next release PR), and the tag's push event never fires the publish workflow. Deleting a protected tag requires temporarily lifting the tag-protection ruleset's deletion ban — remember to re-enable it.

### One-time setup note

The `release-please` workflow needs a `RELEASE_PAT` repo secret — a fine-grained PAT with `contents: read/write` on this repo. Tags and releases created with the default `GITHUB_TOKEN` do not trigger other workflows (GitHub's loop-prevention), so the PAT is what makes the release tag fire `publish.yml`.

## Verification

- `./gradlew test` — all tests must pass
- `./gradlew :dependencies --write-locks` must be a no-op (lockfile drift fails CI); if you changed dependencies, commit the regenerated lockfiles in the same PR
