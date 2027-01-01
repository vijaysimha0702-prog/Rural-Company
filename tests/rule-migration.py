"""No credentials or network: verify strict predecessor-only migration."""
import json, sys
from pathlib import Path
from copy import deepcopy
sys.path.insert(0,str(Path("scripts").resolve()))
from booking_rule_migration import merge_rules

expected=json.loads(Path("firebase/database.rules.json").read_text())["rules"]
predecessors=json.loads(Path("scripts/booking-rule-predecessors.json").read_text())
names=tuple(predecessors["1.6.42"])
for version,previous in predecessors.items():
    live={"rules":{".read":False,".write":False,"other":{"sentinel":True},**deepcopy(previous)}}
    migrated=merge_rules(live,expected,{},predecessors,names)
    assert migrated["rules"]["other"]=={"sentinel":True}
    assert all(migrated["rules"][name]==expected[name] for name in names)
    assert merge_rules(migrated,expected,{},predecessors,names)==migrated
    bad=deepcopy(live)
    bad["rules"]["liveBookingQueue"]["$id"][".write"]=True
    try: merge_rules(bad,expected,{},predecessors,names)
    except SystemExit as error: assert "Admin review required" in str(error)
    else: raise AssertionError("Unreviewed rules accepted")
    print("PASS exact predecessor migration",version)
