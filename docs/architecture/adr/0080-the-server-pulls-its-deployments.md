# ADR-0080: The server pulls its deployments

**Status:** accepted · **Recorded:** 2026-12-18

Changes how the deploys of [ADR-0043](0043-every-environment-deploys-automatically.md) reach the
server. What is deployed where, and behind which gates, stays as decided there.

## Context

Every deploy job logged in to the server over SSH and ran `deploy_admin.sh`. So the server's SSH port
had to be open to the internet, because GitHub's runners have no fixed address, and this public
repository held a key that opens a shell on the machine prod runs on. Closing the port to everything
but the VPN ([wrk-infrastructure#88](https://github.com/wrk-tafel/wrk-infrastructure/issues/88)) was
postponed because of exactly these logins.

The image itself never needed that connection: it is in a public registry the server can read.

## Decision

**A pipeline publishes which version an environment has to run; the server fetches it.**

- The image tags `dev`, `test` and `prod` name the version of the environment they are called after.
  Only `subflow_deploy.yml` moves them, so a tag moves after the gates of its pipeline and not when
  the image is built.
- The server looks at the three tags every minute (`pull_admin.sh` in the infrastructure
  repository) and runs the same `deploy_admin.sh` as before when one has moved. The zero-downtime
  switch of [ADR-0069](0069-prod-is-deployed-without-downtime-and-without-a-deploy-window.md) is
  unchanged.
- The server deploys the version the image carries (`TAFELADMIN_VERSION`), not the moving tag.

## Consequences

- No workflow of this repository holds a credential for the server. The job needs `packages: write`.
- **A green deploy job means "published", not "running".** GitHub does not learn whether the new
  version became healthy. A deployment that fails on the server is retried twice and reported by the
  server's own monitoring (healthchecks, one check per environment). An entry under *Deployments*
  is a request, not a proof; the version an environment shows in its UI is.
- A deploy starts up to a minute after its job.
- Two publications within that minute are one deployment, of the later version.
- Re-running an old run's deploy job still puts that build back, as long as its image exists. Re-running
  the job of the version the tag already points at does nothing, since the tag does not move.
- Whoever can push packages here can deploy, prod included. That was true of the SSH key as well.
- `cleanup.yml` must never delete an image that carries one of the three tags.

## Alternatives considered

**Let the runners join the VPN.** Keeps the result in the job. Rejected: the credential stays in this
repository and grants more than before, and one WireGuard key cannot serve two runners at once.

**A self-hosted runner on the server.** Also connects outwards only. Rejected: this repository is
public, and a runner would execute workflow code on the machine that runs prod.

**Watchtower or a similar updater.** Rejected: it replaces a container in place, without the health
check and the nginx switch prod depends on.

**Let the server report back to GitHub.** Would keep the job's result, but puts a GitHub token on the
server and leaves a job waiting for it. Rejected while the monitoring there covers failures.

## References

- `.github/workflows/subflow_deploy.yml`, `.github/workflows/cleanup.yml`
- [wrk-infrastructure#166](https://github.com/wrk-tafel/wrk-infrastructure/issues/166) - `pull_admin.sh`
