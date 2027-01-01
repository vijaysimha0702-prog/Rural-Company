"""Apply only explicitly reviewed Firebase rule transitions."""
from copy import deepcopy

def merge_rules(current, expected, legacy, predecessors, names):
    result=deepcopy(current)
    if result["rules"].get(".read") not in (False,"false") or result["rules"].get(".write") not in (False,"false"):
        raise SystemExit("Unexpected root access rules")
    for name in names:
        previous=result["rules"].get(name)
        candidates=[expected[name],legacy.get(name)]
        candidates.extend(version[name] for version in predecessors.values() if name in version)
        if previous is not None and not any(previous==candidate for candidate in candidates):
            raise SystemExit("Existing cloud rule differs: "+name+". Admin review required.")
        result["rules"][name]=deepcopy(expected[name])
    return result
