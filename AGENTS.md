# # InnoMarket / Market Briefings — Development Rules

## Local-only project

This is a local-only development workspace.

Do NOT use Git unless I explicitly request it.

Never:

- run git init

- create .git directories

- create commits

- create branches

- create worktrees

- push to GitHub

- connect this project to GitHub

Modify the existing local files directly.

## Project structure

This workspace contains multiple related projects.

The product may contain:

- frontend

- backend

- daily-analytics

`daily-analytics` is COMPLETE.

Treat `daily-analytics` as READ-ONLY unless I explicitly ask you to modify it.

Do not refactor, rewrite, or change daily-analytics as part of unrelated work.

## Before making changes

Inspect the existing implementation first.

For changes involving multiple systems, trace:

Frontend

→ API

→ Backend

→ Database / Storage

→ External services

Do not assume how the systems communicate.

## Change policy

Make the smallest correct change that solves the requested problem.

Do NOT:

- refactor unrelated code

- rewrite working code

- rename unrelated files

- change APIs unnecessarily

- change dependencies unnecessarily

- change architecture without discussing it first

- create unnecessary new files

## Large changes

For changes involving:

- multiple files

- frontend + backend

- authentication

- authorization

- payments

- subscriptions

- database schema

- infrastructure

- APIs

- architecture

use Plan Mode first.

Do not implement until I approve the plan.

## Small changes

For a small, well-defined change:

1. Inspect the relevant code.

2. Identify the root cause.

3. Make the smallest fix.

4. Run the most relevant test or build.

5. Report the result.

## Testing

After making changes, run the most relevant existing tests.

Use the project's existing build and test commands.

Do not install new dependencies unless explicitly required.

## Before significant changes

Report:

1. Files that will be modified.

2. Why each file needs modification.

3. Expected behavior change.

4. Tests/checks that will be run.

Then implement only after approval.

## After changes

Always report:

1. Files changed.

2. What changed.

3. Tests/builds executed.

4. Test/build results.

5. Remaining issues.

## Safety

Never delete files unless explicitly requested.

Never modify files outside the workspace unless explicitly requested.

Never expose secrets, API keys, credentials, or environment variable values.

Never commit or publish secrets.

## Communication

If requirements are ambiguous and the ambiguity could change the implementation, ask before making the change.

Prefer existing project patterns over introducing new patterns.