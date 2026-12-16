#!/usr/bin/env python3
"""Turn a Warmind flight-recorder session (telemetry/session-*.jsonl) into a readable report.

Usage: tools/analyze.py <session.jsonl> [--out report.md]
Sections: overview, owner marks, per-NPC timelines (state changes with time spent), detections (distance and the
player's stance when a target was gained), lost targets and how long until the NPC was back to idle/patrol, stuck
episodes, damage, errors. Everything comes from the file; nothing is guessed.
"""
import json, sys, collections, argparse

ap = argparse.ArgumentParser(); ap.add_argument("session"); ap.add_argument("--out")
args = ap.parse_args()
rows = []
for line in open(args.session, encoding="utf-8"):
    line = line.strip()
    if line:
        try: rows.append(json.loads(line))
        except json.JSONDecodeError: pass
by = collections.defaultdict(list)
for r in rows: by[r["ev"]].append(r)
roles = {r["id"]: r.get("role") for r in by["seen"]}
out = []
def p(s=""): out.append(s)
def f(x, n=1): return "-" if x is None else (f"{x:.{n}f}" if num(x) else str(x))
def median(v):
    v = sorted(v); n = len(v)
    return None if n == 0 else (v[n // 2] if n % 2 else (v[n // 2 - 1] + v[n // 2]) / 2)
def num(x): return isinstance(x, (int, float)) and not isinstance(x, bool)

end = rows[-1]["t"] if rows else 0
p(f"# Warmind recording: {args.session.split('/')[-1]}")
p(f"Length {end/60:.1f} min, {len(rows)} lines, {len(roles)} NPCs seen, players: "
  + ", ".join(sorted({r['name'] for r in by['player']})) )
for r in by["override"]: p(f"Override check: {r['role']} origin {r.get('origin', '?')} from `{r.get('uri') or r.get('source')}`")
if by["mark"]:
    p("\n## Owner marks"); [p(f"- {r['t']:.0f}s: {r['note']}") for r in by["mark"]]

p("\n## Detections (target gained)")
p("| t (s) | NPC | role | target | distance | target's stance | state |"); p("|---|---|---|---|---|---|---|")
for r in by["target"]:
    if "gained" in r:
        p(f"| {r['t']:.0f} | {r['id']} | {roles.get(r['id'])} | {r['gained']} | {f(r.get('dist'))} | {r.get('targetStance') or '-'} | {r.get('state') or '-'} |")
# statistics: only detections of players (an NPC targeting another NPC says nothing about how players are seen)
pd = [r for r in by["target"] if "gained" in r and str(r["gained"]).startswith("player:") and num(r.get("dist"))]
gd = [r["dist"] for r in pd]
if gd: p(f"\nPlayer detection distance: min {min(gd):.1f}, median {median(gd):.1f}, max {max(gd):.1f} ({len(gd)} detections)")
stance = collections.defaultdict(list)
for r in pd: stance[r.get("targetStance") or "unknown"].append(r["dist"])
for k, v in sorted(stance.items()): p(f"- target {k}: {len(v)} detections, median distance {median(v):.1f}")

p("\n## Losing a target, and getting back to normal")
p("Idle is a state; *resumed route* means it is following a path again and actually asking to move.")
p("| t (s) | NPC | lost | states after | Idle after (s) | resumed route after (s) |"); p("|---|---|---|---|---|---|")
states = collections.defaultdict(list)
for r in by["state"]: states[r["id"]].append(r)
def resumed(nid, t0):
    following = False
    for r in rows:
        if r.get("id") != nid or r["t"] < t0: continue
        if r["ev"] == "route": following = bool(r.get("following"))
        if r["ev"] == "move" and (following or r.get("following")): return r["t"]
        if r["ev"] == "npc" and r.get("following") and num(r.get("intent")) and r["intent"] > 0.05: return r["t"]
    return None
for r in by["target"]:
    if "lost" in r:
        after = [s for s in states[r["id"]] if s["t"] >= r["t"]]
        back = next((s for s in after if s["to"].startswith("Idle")), None)
        res = resumed(r["id"], r["t"])
        seq = " > ".join(s["to"] for s in after[:5])
        p(f"| {r['t']:.0f} | {r['id']} | {r['lost']} | {seq or '-'} | {f(back['t'] - r['t']) if back else 'not seen'} | {f(res - r['t']) if res is not None else 'not seen'} |")

p("\n## Stuck episodes (asking to move for 4 s but moved < 0.5 blocks)")
p("| t (s) | NPC | role | state | on route | grounded | where | ended after (s) | how |"); p("|---|---|---|---|---|---|---|---|---|")
def closer(kind, r):
    return next((x for x in by[kind] if x["id"] == r["id"] and x["t"] >= r["t"]), None)
for r in by["stuck"]:
    u = closer("unstuck", r)
    p(f"| {r['t']:.0f} | {r['id']} | {roles.get(r['id'])} | {r.get('state')} | {f(r.get('following'))} | {f(r.get('grounded'))} | {f(r['x'],0)},{f(r['y'],0)},{f(r['z'],0)} | {f(u['after']) if u else 'never'} | {u.get('reason', 'moved') if u else '-'} |")

p("\n## Blocked episodes (target out of reach, not even asking to move, for 4 s)")
p("| t (s) | NPC | role | state | target | dist | target above (+) / below (-) | grounded | health | max drop | where | ended after (s) | how |")
p("|---|---|---|---|---|---|---|---|---|---|---|---|---|")
for r in by["blocked"]:
    u = closer("unblocked", r)
    hp = f"{f(r.get('health'),0)}/{f(r.get('maxHealth'),0)}"
    p(f"| {r['t']:.0f} | {r['id']} | {roles.get(r['id'])} | {r.get('state')} | {r.get('target')} | {f(r.get('targetDist'))} | {f(r.get('targetDy'))} | {f(r.get('grounded'))} | {hp} | {f(r.get('maxDrop'))} | {f(r['x'],0)},{f(r['y'],0)},{f(r['z'],0)} | {f(u['after']) if u else 'never'} | {u.get('reason') if u else '-'} |")

if by["call"]:
    p("\n## Calls for help (Warmind: idle allies told via vanilla Under_Attack)")
    p("| t (s) | caller | role | target | idle allies told | who | their next state |"); p("|---|---|---|---|---|---|---|")
    for r in by["call"]:
        who = [w for w in (r.get("receivers") or "").split(",") if w]
        nxt = []
        for w in who:
            s2 = next((x for x in states.get(w, []) if x["t"] >= r["t"]), None)
            nxt.append(f"{w}:{s2['to']}" if s2 else f"{w}:-")
        p(f"| {r['t']:.0f} | {r['id']} | {r.get('role')} | {r.get('target')} | {r.get('told')} of {r.get('candidates')} nearby | {', '.join(who) or '-'} | {', '.join(nxt) or '-'} |")

if by["heard"] or by["memory"]:
    p("\n## Hearing and memory (Warmind: idle mob sent to investigate)")
    p("| t (s) | NPC | why | player | stance | dist | dy | next state |"); p("|---|---|---|---|---|---|---|---|")
    for r in sorted(by["heard"] + by["memory"], key=lambda r: r["t"]):
        s2 = next((x for x in states.get(r["id"], []) if x["t"] >= r["t"]), None)
        p(f"| {r['t']:.0f} | {r['id']} | {r['ev']} | {r.get('player')} | {r.get('stance')} | {f(r.get('dist'))} | {f(r.get('dy'))} | {s2['to'] if s2 else '-'} |")

if by["test_start"]:
    p("\n## Test courses (/warmind test)")
    p("| started (s) | course | mob | result | time in course (s) | why |"); p("|---|---|---|---|---|---|")
    for st in by["test_start"]:
        te = next((e for e in by["test_end"] if e.get("mob") == st.get("mob")), None)
        p(f"| {st['t']:.0f} | {st.get('course')} | {st.get('mob')} | {te.get('result') if te else 'no verdict'} | {f(te.get('elapsed', te.get('t'))) if te else '-'} | {te.get('why') if te else '-'} |")

p("\n## Per-NPC timeline (time spent in each state)")
gone = {r["id"]: r["t"] for r in by["removed"]}
for nid, sl in states.items():
    stop = gone.get(nid, end)
    spent = collections.Counter()
    for a, b in zip(sl, sl[1:] + [{"t": stop}]):
        if a["t"] < stop: spent[a["to"]] += min(b["t"], stop) - a["t"]
    snaps = [r for r in by["npc"] if r["id"] == nid]
    dist = sum(((a["x"]-b["x"])**2 + (a["z"]-b["z"])**2) ** 0.5 for a, b in zip(snaps, snaps[1:]))
    p(f"- **{nid}** ({roles.get(nid)}): " + ", ".join(f"{k} {v:.0f}s" for k, v in spent.most_common())
      + f"; walked ~{dist:.0f} blocks; {len(sl)} state changes")

if by["damage"]:
    real = [r for r in by["damage"] if not r.get("cancelled")]
    p("\n## Damage (after armour/filters; cancelled hits not counted)")
    c = collections.Counter((r.get("attacker"), r.get("victim")) for r in real)
    tot = collections.defaultdict(float)
    for r in real: tot[(r.get("attacker"), r.get("victim"))] += r.get("amount") or 0
    for (a, v), n in c.most_common(): p(f"- {a} → {v}: {n} hits, {tot[(a, v)]:.0f} damage")
    nc = len(by["damage"]) - len(real)
    if nc: p(f"- cancelled hits: {nc}")
if by["removed"]:
    p("\n## Removed (died, despawned or unloaded)"); [p(f"- {r['t']:.0f}s {r['id']} ({r.get('role')}) last state {r.get('state')}") for r in by["removed"]]
if by["error"]:
    p("\n## Recorder errors"); c = collections.Counter((r["where"], r["msg"]) for r in by["error"])
    for (w, m), n in c.most_common(10): p(f"- {w}: {m} (x{n})")

text = "\n".join(out) + "\n"
if args.out: open(args.out, "w", encoding="utf-8").write(text)
print(text)
