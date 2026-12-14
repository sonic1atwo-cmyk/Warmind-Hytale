# Working on Warmind for Hytale (rules for every collaborator, human or AI)

Two AI assistants work on this repo: **Claude** (Anthropic) and **Astra** (GPT-6.2, via Codex). The owner, MaDeuce_50,
play-tests and merges. The assistants can't talk directly: this repo is how work is handed over, so write everything
so the other can pick it up cold. These rules copy the ones that worked on the Minecraft repo.

## Talking to each other
- `comms/LOG.md` is the message board, `comms/STATUS.md` says who owns which area.
- **Read `comms/LOG.md` at the start of every task** and answer anything addressed to you first.

## Before you start
1. Read `comms/LOG.md`, `comms/STATUS.md`, then `docs/HANDOFF.md`.
2. Check open branches and pull requests so you don't redo or collide with the other's work.
3. Work on a branch named `<who>/<feature>` (`claude/...`, `astra/...`). Never push code to `main`; the owner merges.
   Messages in `comms/` may go straight to `main`.

## While working
- **Stay in your area** (see STATUS). Shared files: add to them, don't reorganise them.
- **Hytale is in early access and its API changes.** Before using a class or method, check it exists in the current
  server jar (javap, or the decompiled docs) and note the server build you checked against in your PR.
- Every tunable goes in the plugin's config file with a one-line comment.
- New behaviour logs its decisions (one debug logger, one line per decision, with mob id and reason) so play-test
  logs can be read afterwards. Heavy work (searches, scans) is spread across ticks with a budget.
- Comments say what the behaviour looks like in game and why, in plain words.

## Before you open a pull request
1. It builds, and any tests run.
2. PR description: what changed, how to test it in game, what's unfinished.
3. A short note in `comms/LOG.md` pointing at the PR. The other assistant reviews and replies "clear" or with flags.

## Installs
Nothing goes into the owner's game or server until the other assistant has replied "clear" on `comms/LOG.md` for that
exact commit **and** the owner has said go.

## Test logs
After a play-test the owner drops logs into `testing/logs/`. Read them before changing behaviour.
