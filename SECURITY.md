# Security and dependency updates

## Reporting a vulnerability

Please report a suspected vulnerability in Debrief privately, through
GitHub's [private vulnerability reporting](https://github.com/debrief/debrief/security/advisories/new),
rather than in a public issue.

## How dependency upgrades and CVEs are handled

The driver is good hygiene: there is no external deadline. Many Debrief users
run it on air-gapped systems, so a library CVE is rarely urgent for them, and
every upgrade costs a full test cycle.

1. **Monthly batch, whatever the severity.** Dependabot runs on the 1st of the
   month (`.github/dependabot.yml`) and opens its version-update PRs then.
   Library and GitHub Actions upgrades, CVE fixes included, are merged as one
   monthly batch, not as they arrive.
2. **Monthly triage.** On the 2nd, `.github/workflows/dependency-triage.yml`
   has Claude review that month's Dependabot PRs and the open
   `dependency-vulnerability` issues (instructions in
   `.github/dependency-triage.md`). It opens one issue labelled
   `dependency-triage` with a recommendation for each PR: merge, close, or
   needs testing (with what to test). Claude only reads; the maintainer
   decides, and nothing is merged automatically. It needs the
   `CLAUDE_CODE_OAUTH_TOKEN` repository secret (from `claude setup-token`)
   and can be run by hand from the Actions tab.
3. **Critical CVEs go to the maintainer.** The weekly dependency scan
   (`.github/workflows/dependency-scan.yml`) opens an issue for each new
   finding. A Critical one also gets the `critical` label. It is not fixed
   automatically: the maintainer decides whether it waits for the monthly
   batch or is fixed now. The monthly triage lists any open `critical` issues
   first.

GitHub's own Dependabot alerts (Security tab) still arrive as they are
published. If "Dependabot security updates" is enabled in the repository
settings, it opens fix PRs straight away; those PRs wait for the monthly
batch like any other.

Accepting a finding instead of fixing it, and the scan's details, are
described in [docs/dependencies/plan.md](docs/dependencies/plan.md).
