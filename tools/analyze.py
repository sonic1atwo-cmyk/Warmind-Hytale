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
def f(x, n=1): return "-" if x is None else (f"{x:.{n}f}" if isinstance(x, (int, float)) else str(x))

end = rows[-1]["t"] if rows else 0
p(f"# Warmind recording: {args.session.split('/')[-1]}")
p(f"Length {end/60:.1f} min, {len(rows)} lines, {len(roles)} NPCs seen, players: "
  + ", ".join(sorted({r['name'] for r in by['player']})) )
for r in by["override"]: p(f"Override check: {r['role']} loaded from `{r['source']}`")
if by["mark"]:
    p("\n## Owner marks"); [p(f"- {r['t']:.0f}s: {r['note']}") for r in by["mark"]]

p("\n## Detections (target gained)")
p("| t (s) | NPC | role | target | distance | player stance | state |"); p("|---|---|---|---|---|---|---|")
for r in by["target"]:
    if "gained" in r:
        p(f"| {r['t']:.0f} | {r['id']} | {roles.get(r['id'])} | {r['gained']} | {f(r.get('dist'))} | {r.get('playerStance') or '-'} | {r.get('state') or '-'} |")
gd = [r["dist"] for r in by["target"] if "gained" in r and isinstance(r.get("dist"), (int, float))]
if gd: p(f"\nDetection distance: min {min(gd):.1f}, median {sorted(gd)[len(gd)//2]:.1f}, max {max(gd):.1f} ({len(gd)} detections)")
stance = collections.defaultdict(list)
for r in by["target"]:
    if "gained" in r and isinstance(r.get("dist"), (int, float)): stance[r.get("playerStance") or "?"].append(r["dist"])
for s, v in sorted(stance.items()): p(f"- stance {s}: {len(v)} detections, median distance {sorted(v)[len(v)//2]:.1f}")

p("\n## Losing a target, and getting back to normal")
p("| t (s) | NPC | lost | states after | back to idle/patrol after (s) |"); p("|---|---|---|---|---|")
states = collections.defaultdict(list)
for r in by["state"]: states[r["id"]].append(r)
for r in by["target"]:
    if "lost" in r:
        after = [s for s in states[r["id"]] if s["t"] >= r["t"]]
        back = next((s for s in after if s["to"].startswith("Idle")), None)
        seq = " > ".join(s["to"] for s in after[:5])
        p(f"| {r['t']:.0f} | {r['id']} | {r['lost']} | {seq or '-'} | {f(back['t'] - r['t']) if back else 'not seen'} |")

p("\n## Stuck episodes (moved < 0.5 blocks for 4 s while not idle)")
p("| t (s) | NPC | role | state | where | freed after (s) |"); p("|---|---|---|---|---|---|")
unst = collections.defaultdict(list)
for r in by["unstuck"]: unst[r["id"]].append(r)
for r in by["stuck"]:
    u = next((x for x in unst[r["id"]] if x["t"] >= r["t"]), None)
    p(f"| {r['t']:.0f} | {r['id']} | {roles.get(r['id'])} | {r.get('state')} | {f(r['x'],0)},{f(r['y'],0)},{f(r['z'],0)} | {f(u['after']) if u else 'never'} |")

p("\n## Per-NPC timeline (time spent in each state)")
for nid, sl in states.items():
    spent = collections.Counter()
    for a, b in zip(sl, sl[1:] + [{"t": end}]): spent[a["to"]] += b["t"] - a["t"]
    snaps = [r for r in by["npc"] if r["id"] == nid]
    dist = sum(((a["x"]-b["x"])**2 + (a["z"]-b["z"])**2) ** 0.5 for a, b in zip(snaps, snaps[1:]))
    p(f"- **{nid}** ({roles.get(nid)}): " + ", ".join(f"{k} {v:.0f}s" for k, v in spent.most_common())
      + f"; walked ~{dist:.0f} blocks; {len(sl)} state changes")

if by["damage"]:
    p("\n## Damage"); c = collections.Counter((r.get("attacker"), r.get("victim")) for r in by["damage"])
    tot = collections.defaultdict(float)
    for r in by["damage"]: tot[(r.get("attacker"), r.get("victim"))] += r.get("amount") or 0
    for (a, v), n in c.most_common(): p(f"- {a} → {v}: {n} hits, {tot[(a, v)]:.0f} damage")
if by["removed"]:
    p("\n## Removed (died, despawned or unloaded)"); [p(f"- {r['t']:.0f}s {r['id']} ({r.get('role')}) last state {r.get('state')}") for r in by["removed"]]
if by["error"]:
    p("\n## Recorder errors"); c = collections.Counter((r["where"], r["msg"]) for r in by["error"])
    for (w, m), n in c.most_common(10): p(f"- {w}: {m} (x{n})")

text = "\n".join(out) + "\n"
if args.out: open(args.out, "w", encoding="utf-8").write(text)
print(text)
