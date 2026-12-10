# Issue tracker

Track issues and PRDs in GitHub Issues for `shounakmulay/dev-pulse`.

## Specs and implementation tickets

- Publish each spec as a top-level GitHub issue.
- When breaking a spec into implementation tickets, including with `to-issues`, attach every ticket to the spec using GitHub's native sub-issue relationship. A parent reference in the issue body can provide context. Creating the native relationship is required.
- Publish tickets in dependency order and record blockers in the ticket body. Verify that all implementation tickets appear in the parent issue's sub-issues list before reporting completion.

Before merge, reflect any decisions made in review in the owning ticket's scope or acceptance criteria and record the reason. Update the parent spec when the decision changes the feature contract. Flag any remaining acceptance gaps.

Use `gh` with `--repo shounakmulay/dev-pulse`:

- Start with the known issue or PR number and request only the fields needed. For a question about one file, read a path-scoped diff against the PR base.
- Read an issue and its discussion with `gh issue view <number> --comments`.
- Find issues with `gh issue list` and the relevant state and label filters.
- Publish an approved issue or PRD with `gh issue create`. Use `--body-file` for multiline bodies.
- Attach an existing ticket with `gh api --method POST repos/shounakmulay/dev-pulse/issues/<parent-number>/sub_issues -F sub_issue_id=<child-database-id>`. Get the child database ID from the `id` field of the REST issue response. Verify with `gh api repos/shounakmulay/dev-pulse/issues/<parent-number>/sub_issues`.
- Use `gh issue edit`, `gh issue comment`, and `gh issue close` for triage actions.

## Stacked pull requests

- When a feature spans multiple PRs, use GitHub native stacked PRs, with one PR per implementation ticket.
- Order PRs to respect ticket dependencies. Base the first PR on the target branch (typically `main`), and each later PR on the head of the preceding PR.
- Link the PRs and verify the stack with `gh stack` before reporting it complete.


## Review a stacked PR

Verify its current base and head in GitHub, then review its diff against that immediate base. Tie each changed file to a ticket acceptance criterion or a dependency needed for it. Call out unrelated refactors and describe the before and after for any altered interaction, including behavior the ticket asks to preserve.

For each new state owner or data wrapper, identify the acceptance criterion the existing path cannot satisfy and check the nearest comparable screen before approving it.

## Merge part of a stack

1. Verify the authorized prefix of the stack against live PR bases, reviewed head SHAs, and current check status.
2. Submit the highest PR in that prefix through [GitHub's asynchronous merge API](https://docs.github.com/en/rest/pulls/pulls#merge-a-pull-request-asynchronously), supplying its reviewed head SHA. The request includes open downstack PRs. Enable rules bypass only with explicit authorization.
3. Poll the operation to a terminal result and verify the intended PRs merged. Check that the remaining PRs are open and refresh their bases, head SHAs, check status, and local remote-tracking refs before reviewing or pushing again.
