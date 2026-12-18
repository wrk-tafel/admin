---
name: process-renovate
description: Takes the open collective Renovate pull request, builds and tests it, fixes any breakage caused by the bumps, and pushes the fixes to the same PR for manual review. Use when the user wants to process, fix, or clean up open Renovate PRs in this repo (wrk-tafel/admin).
---

Goal: get Renovate's collective PR built, tested and green, then hand it to the user for manual review. **Never merge the PR yourself** — the workflow ends at "PR ready, link reported back."

## 1. Find the PR

```bash
gh pr list --author "app/wrk-tafel-renovate" --base main --state open --json number,title,headRefName,url
```

Renovate puts all updates into one PR on `renovate/all` (`.github/renovate.json5`). A Postgres major, once approved on the dependency dashboard, and a package replacement come as PRs of their own; leave those to the user unless they ask for them. If there is no `renovate/all` PR, tell the user there's nothing to do and stop.

## 2. Check the branch out

```bash
git status                     # only the user's own uncommitted files; leave those alone
git fetch origin main renovate/all
git switch renovate/all        # exists locally from an earlier run? compare it with origin/renovate/all first
git merge origin/main --no-edit -m "chore(deps): merge main"   # only if the branch is behind
```

Conflicts in `package-lock.json`: take either side and regenerate it with `npm install` in `frontend/src/main/webapp`.

## 3. Build and test

```bash
./gradlew build
cd frontend/src/main/webapp && npm run lint && cd -
```

`./gradlew build` covers backend compile+test and frontend `npm install` + `test-ci` + `build-prod`. Lint is separate, since eslint/typescript-eslint bumps commonly surface new violations.

## 4. Fix breakage caused by the bumps

Fix the **source code**, not the dependency version and not the test assertions — the fix-e2e philosophy applies here too: fix the root cause, don't weaken checks to make failures disappear. Re-run the failing module, then the full `./gradlew build`. Commit fixes as separate, clearly-scoped commits (e.g. `fix: adjust CustomerService for Spring Data JPA 4.x API change`).

If a bump is too disruptive to fix quickly, take that one out so it doesn't hold up the rest: set its old version back on the branch (and regenerate the lockfile/checksums), and propose an `allowedVersions` rule with the reason for `.github/renovate.json5`. Without the rule, Renovate offers the same version again after the merge.

## 5. Push and report back

Push to `renovate/all` only if you committed something. Renovate stops updating a branch that somebody else has pushed to, so from then on newer versions wait until the PR is merged.

Reply with the PR URL plus a one-line note of anything fixed or taken out. The user reviews and merges manually.
