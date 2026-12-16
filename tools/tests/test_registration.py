"""Load-order check (trial 4: 'SystemType dependency isn't registered: PursuitMovement').

Hytale refuses a system whose getDependencies() names one of *our* systems that isn't registered yet, and the whole
plugin then fails to set up. This reads WarmindPlugin.setup's registerSystem order and every SystemDependency in our
sources, and fails if a system depends (BEFORE or AFTER) on one of ours registered later or never.
"""
import pathlib, re, sys

root = pathlib.Path(__file__).resolve().parents[2] / "plugin/src/main/java/dev/warmind/hytale"
plugin = (root / "WarmindPlugin.java").read_text(encoding="utf-8")
order = [m.group(1).split(".")[-1] for m in re.finditer(r"registerSystem\(new ([\w.]+)\(\)\)", plugin)]
ours = {p.stem: p for p in root.rglob("*.java")}
fails = 0
for i, name in enumerate(order):
    src = ours.get(name)
    if src is None:
        continue
    for dep in re.findall(r"SystemDependency<>\(\s*Order\.\w+\s*,\s*([\w.]+)\.class", src.read_text(encoding="utf-8")):
        dep = dep.split(".")[-1]
        if dep not in ours:
            continue  # a vanilla system, registered by the game before plugins
        ok = dep in order[:i]
        print(("ok   " if ok else "FAIL ") + f"{name} depends on {dep}: " + ("registered before it" if ok else "NOT registered before it"))
        fails += not ok
print(("ok   " if order else "FAIL ") + f"found {len(order)} registered systems")
sys.exit(1 if fails or not order else 0)
