---
name: mega-commits
description: Commit conventions for mega-backend and the "prepare for merge" history rewrite. Use whenever you are about to commit in this repo, after every OpenSpec phase (propose, apply, verify, archive), after any edit to OpenSpec artifacts or code, and when the user asks to prepare a branch for merge, squash per OpenSpec change, or clean up the branch history.
allowed-tools: Bash(git branch:*)
---

# mega-commits

Never push. Not after a commit, not after a rewrite. If a push would be the next step, say which command the user would run and stop.

## Commit message format

```
[Gepardec/mega#<issue>] <type>: <summary>
```

Prefix for the current branch: **[Gepardec/mega#!`git branch --show-current | grep -oE '[0-9]+' | head -1 | grep . || echo 000`]**

- **Issue number**: the first run of digits in the current branch name (`feature/817` and `feature/817-mail-kinds` give `817`), or `000` if the branch has none. The prefix above was computed when this skill loaded. If the branch has changed since, work it out again. Don't take it from earlier commits.
- **Type**: a Conventional Commits type (`feat`, `fix`, `refactor`, `test`, `docs`, `chore`, ...). Pick it from what the commit does, lowercase. No scope, except `chore(deps)` for dependency updates.
- **Summary**: imperative, lowercase, no trailing period.
- **Body**: optional for small commits. When there is one, say why and what, wrapped at 72 columns.

The `commit-msg` hook runs commitlint, which rejects a header without the prefix or longer than 120 characters. When it fails, fix the message and commit again; never bypass it with `--no-verify`.

## When to commit

Commit as you go, so that the history mirrors the work and "prepare for merge" can group it later:

1. **After each OpenSpec phase**, as a *phase commit* with the summary `<phase> change "<change-name>"`:

   | Phase   | Typical type                         | Example                                                       |
   |---------|--------------------------------------|---------------------------------------------------------------|
   | propose | `docs`                               | `[Gepardec/mega#817] docs: propose change "clarification-kinds"` |
   | apply   | `feat`, `fix` or `refactor`, by what the change does | `[Gepardec/mega#817] feat: apply change "clarification-kinds"` |
   | verify  | by what verify fixed                 | `[Gepardec/mega#817] fix: verify change "clarification-kinds"` |
   | archive | `docs`                               | `[Gepardec/mega#817] docs: archive change "clarification-kinds"` |

   If a phase left nothing to commit (verify found no issues), don't make an empty commit.

2. **After every other change** to artifacts and/or code, such as a design tweak, a review fix or a follow-up bug fix. Use a normal conventional summary that describes the change. Artifact and code edits that belong together go into **one** commit, so the spec and the code it describes never disagree within the history.

Stage only the files you changed for that step. Leave unrelated working-tree changes alone and mention them.

## Prepare for merge

When the user asks to prepare the branch for merge, they want a history that a reviewer can read change by change:

- **One commit per OpenSpec change**, on top of the current main branch. Every commit on the branch belongs to one change. That includes fixes made after an archive, which go with the change whose work they fix. When a commit fits no change, or fits more than one, ask the user.
- **The same content.** The rewritten branch ends with exactly the files it had before. Prove it, don't just assume it.
- **A way back.** The original history stays recoverable until the user drops it.
- **Messages written from scratch.** Use the subject format above with a descriptive summary, not the phase pattern. The body explains why the change was needed, what now behaves differently (including decisions that came out of review) and any database, API or other breaking impact. It ends with `Implements and archives the OpenSpec change <name>.` Base it on the change's proposal and the squashed commit messages, but describe the end state, not the order things were done in.
- **A clear report.** Say which original commits went into each new commit, what you could not verify, how to get back to the old history, and that publishing needs a force push, which the user runs themselves.
