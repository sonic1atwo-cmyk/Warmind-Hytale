#!/usr/bin/env python3
"""Checks for tools/analyze.py, including the cases from Astra's review of 9af2a7e. Run: python3 tools/tests/test_analyze.py"""
import json, subprocess, sys, tempfile, os
HERE = os.path.dirname(os.path.abspath(__file__))
def run(lines):
    with tempfile.NamedTemporaryFile("w", suffix=".jsonl", delete=False) as fh:
        for l in lines: fh.write(json.dumps(l) + "\n")
    return subprocess.run([sys.executable, os.path.join(HERE, "..", "analyze.py"), fh.name], capture_output=True, text=True, check=True).stdout
fails = 0
def check(name, cond):
    global fails
    print(("ok   " if cond else "FAIL ") + name); fails += 0 if cond else 1

# median of 14 and 16 is 15
out = run([{"t":0,"ev":"session"},{"t":1,"ev":"seen","id":"a","role":"R"},
           {"t":2,"ev":"target","id":"a","gained":"player:P","dist":14,"targetStance":"walk"},
           {"t":3,"ev":"target","id":"a","lost":"player:P"},
           {"t":4,"ev":"target","id":"a","gained":"player:P","dist":16,"targetStance":"walk"},
           {"t":5,"ev":"target","id":"a","gained":"npc:Goblin","dist":2}])
check("median of 14 and 16 is 15", "median 15.0" in out)
check("NPC targets excluded from player stats", "(2 detections)" in out)
check("uses target's stance", "target walk: 2 detections" in out)

# removal at 3 s, session end at 100 s: Idle should be 2 s, not 99
out = run([{"t":0,"ev":"session"},{"t":1,"ev":"seen","id":"b","role":"R"},{"t":1,"ev":"state","id":"b","from":None,"to":"Idle"},
           {"t":3,"ev":"removed","id":"b","role":"R","state":"Idle"},{"t":100,"ev":"session_end"}])
check("timeline stops at removal", "Idle 2s" in out and "Idle 99s" not in out)

# Idle vs real route resumption
out = run([{"t":0,"ev":"session"},{"t":1,"ev":"seen","id":"c","role":"R"},
           {"t":2,"ev":"target","id":"c","lost":"player:P"},{"t":3,"ev":"state","id":"c","from":"Search","to":"Idle"},
           {"t":3,"ev":"route","id":"c","following":True},{"t":9,"ev":"move","id":"c","following":True}])
check("Idle after 1 s, resumed route after 7 s", "| 1.0 | 7.0 |" in out)

# cancelled damage not counted
out = run([{"t":0,"ev":"session"},{"t":1,"ev":"damage","attacker":"player:P","victim":"npc:R","amount":5,"cancelled":False},
           {"t":2,"ev":"damage","attacker":"player:P","victim":"npc:R","amount":5,"cancelled":True}])
check("cancelled hit excluded", "1 hits, 5 damage" in out and "cancelled hits: 1" in out)
# pillar stall: blocked with height and how it ended; stuck closed as interrupted
out = run([{"t":0,"ev":"session"},{"t":1,"ev":"seen","id":"d","role":"Skel"},
           {"t":5,"ev":"blocked","id":"d","state":"Combat","target":"player:P","targetDist":9.2,"targetDy":-5,"grounded":True,
            "health":80,"maxHealth":100,"maxDrop":3,"x":1,"y":84,"z":2},
           {"t":20,"ev":"unblocked","id":"d","reason":"target_lost","after":15},
           {"t":30,"ev":"stuck","id":"d","state":"Idle","following":True,"grounded":True,"x":1,"y":80,"z":2},
           {"t":33,"ev":"unstuck","id":"d","reason":"interrupted","after":3}])
check("blocked row shows dy, health, max drop and reason", "| 9.2 | -5.0 | True | 80/100 | 3.0 |" in out and "| 15.0 | target_lost |" in out)
check("stuck row shows interrupted", "| 3.0 | interrupted |" in out)
# call for help: who was told and what they did next
out = run([{"t":0,"ev":"session"},{"t":1,"ev":"seen","id":"e","role":"Skel"},{"t":1,"ev":"seen","id":"f","role":"Skel"},
           {"t":1,"ev":"state","id":"f","from":None,"to":"Idle"},
           {"t":5,"ev":"call","id":"e","role":"Skel","target":"player:P","candidates":3,"told":1,"receivers":"f"},
           {"t":5.2,"ev":"state","id":"f","from":"Idle","to":"Investigate.Maybe"}])
check("call row lists receiver and its next state", "| 1 of 3 nearby | f | f:Investigate.Maybe |" in out)
out = run([{"t":0,"ev":"session"},{"t":1,"ev":"seen","id":"g","role":"Skel"},
           {"t":3,"ev":"heard","id":"g","player":"player:P","stance":"sprint","dist":14.2,"dy":0.0,"state":"Idle"},
           {"t":3.1,"ev":"state","id":"g","from":"Idle","to":"Investigate.Maybe"}])
check("hearing row shows stance, distance and next state", "| heard | player:P | sprint | 14.2 | 0.0 | Investigate.Maybe |" in out)
out = run([{"t":0,"ev":"session"},{"t":10,"ev":"test_start","course":"step1","mob":"m1"},
           {"t":23,"ev":"test_end","course":"step1","mob":"m1","result":"PASS","why":"made it in 13.2 s","elapsed":13.2},
           {"t":30,"ev":"test_start","course":"pillar","mob":"m2"},
           {"t":40,"ev":"test_end","course":"pillar","mob":"m2","result":"INTERRUPTED","why":"cleared before a verdict","elapsed":10}])
check("test table shows pass and interrupted", "| step1 | m1 | PASS | 13.2 |" in out and "| pillar | m2 | INTERRUPTED | 10.0 |" in out)
sys.exit(1 if fails else 0)
