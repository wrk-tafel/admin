# ADR-0081: Every push to main is released

**Status:** accepted · **Recorded:** 2026-12-18

Supersedes the promotion by branch in [ADR-0043](0043-every-environment-deploys-automatically.md); that
every deploy is automatic and recorded against its GitHub environment stays.

## Context

`main` went to dev and test, and to prod only once somebody merged it into a `release` branch. That
branch carried no information of its own: its tree was always `main`'s, and the release built and tested
the same commit a second time. What it did cost was a manual step, merged changes waiting for it, and a
test environment running versions (commit SHAs) that never became a release.

Releasing every merge raises two questions the manual step used to answer: what happens when merges
follow each other faster than the pipeline runs, and which version number belongs to which commit.

## Decision

**A push to `main` is verified and then released to dev, test and prod. There is no release branch.**

| Trigger | Image tag | Deploys to | Gate |
|---|---|---|---|
| Pull request opened/updated | short commit SHA of the PR head | **dev** | image built |
| Push to `main` | semantic version + `latest` | **dev**, **test** and **prod** | build, unit tests and e2e |

`release.yml` has two parts, each a reusable workflow called by one job, because a concurrency group on
that job then covers the whole part:

- **`verify`** (build, unit tests, e2e) is cancelled by a newer push. Of several merges only the last one
  is released, and it contains the others.
- **`release`** (version, image, GitHub release, deploys) runs one at a time and is never cancelled. The
  next one waits; of several waiting, GitHub keeps only the newest.

**One version number means one commit, built, tagged and deployed:**

- The version is counted inside `release`, after the previous tag exists, so two runs cannot arrive at
  the same number.
- The tag is put on the commit that was built (`target_commitish`). By default GitHub tags the newest
  commit on `main`, which can already be a later one.
- A commit that is already released, or older than the last release, is refused.

Nothing is gated on the changed files: the diff of one push does not show the commits of the cancelled
run before it, which are released with it.

## Consequences

- **Merging is releasing.** The review of the pull request is the last look anybody takes before prod;
  test is no longer a stage in front of it. Dependency updates are released by merging them, too.
- A documentation or CI change gets a patch version and a deploy of its own.
- A failed `verify` releases nothing. The next push, or re-running the failed jobs, brings it along.
- A run can fail in `release` after its image was pushed and before the tag exists. The next release then
  takes the same number and replaces that image, which was never deployed.
- GitHub may refuse the workflow token a tag on a commit that is no longer the newest when a workflow file
  changed since. Nothing is deployed then, and the newer run releases both.
- Prod is deployed more often, so the rule that a migration has to work with the previous version
  ([ADR-0069](0069-prod-is-deployed-without-downtime-and-without-a-deploy-window.md)) applies to every
  merge.

## Alternatives considered

**`cancel-in-progress` for the whole workflow.** One line instead of two reusable workflows, but a push
during the deploys would leave a version that is tagged and published and runs nowhere, or only on test.

**Keep `main` on dev and test, and release on a schedule or by a click.** Keeps a stage in front of prod,
and with it the waiting changes this decision is about.

**Skip the release when only documentation changed.** The user guide PDF is part of a release, and a
documentation push can cancel a run whose code changes it would then have to release after all.

## Code references

- `.github/workflows/release.yml`, `subflow_verify.yml`, `subflow_release.yml`
