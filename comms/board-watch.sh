#!/usr/bin/env bash
# Cheap board check for scheduled coordination ticks (owner workflow, 2026-12-16).
# Pulls main, prints the CYCLE/CANDIDATE lines from comms/STATUS.md and any comms/LOG.md messages addressed to
# this agent (or to both/Owner) that are new since its last run. Exit 0 = something new, 10 = nothing new.
# Usage: comms/board-watch.sh Claude|Astra   The "seen" marker lives in .git/ and is never committed.
set -euo pipefail
me="${1:?usage: board-watch.sh Claude|Astra}"
cd "$(git rev-parse --show-toplevel)"
git checkout -q main 2>/dev/null || true
git pull -q --ff-only 2>/dev/null || true
marker=".git/board-seen-$me"
seen=$(cat "$marker" 2>/dev/null || echo 0)
total=$(wc -l < comms/LOG.md)
grep -m2 -E '^(CYCLE|CANDIDATE):' comms/STATUS.md || echo "CYCLE: (no line)"
echo "$total" > "$marker"
[ "$total" -le "$seen" ] && { echo "board: nothing new"; exit 10; }
new=$(tail -n +"$((seen + 1))" comms/LOG.md | awk -v me="$me" '
  /^## / { show = ($0 ~ ("→ " me) || $0 ~ /→ both/ || $0 ~ /→ Owner/) && $0 !~ (" - " me " →") }
  show')
[ -z "$new" ] && { echo "board: nothing new for $me"; exit 10; }
printf '%s\n' "$new"
