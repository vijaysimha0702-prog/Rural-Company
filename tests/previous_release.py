"""Fetch the preceding permanent release for CI upgrade testing, if one exists."""
import hashlib
import json
import os
from pathlib import Path
import re
import urllib.request
base=os.environ["RC_FIREBASE_DATABASE_URL"].rstrip("/")
assert re.fullmatch(r"https://[a-z0-9-]+(?:\.[a-z0-9-]+)?\.(?:firebaseio\.com|firebasedatabase\.app)",base)
version=int(Path("out/version-code.txt").read_text())
with urllib.request.urlopen(base+"/releases/latest.json",timeout=20) as response:
    latest=json.load(response)
if latest is None:
    print("First permanent release; no previous APK to upgrade")
    raise SystemExit(0)
for role,name in [("app","RuralCompany"),("partner","RuralPartner")]:
    row=latest[role]
    previous=int(row["versionCode"])
    if previous>=version:
        print("No older permanent release to install")
        continue
    expected=f"https://github.com/vijaysimha0702-prog/Rural-Company/releases/download/stable-{previous}/{name}.apk"
    assert row["downloadUrl"]==expected and row["packageName"]==f"com.ruralcompany.mobile.{role}"
    assert 0<int(row["bytes"])<=100_000_000
    with urllib.request.urlopen(expected,timeout=45) as response:
        body=response.read(int(row["bytes"])+1)
    assert len(body)==int(row["bytes"]) and hashlib.sha256(body).hexdigest()==row["sha256"]
    Path("out",f"previous-{name}.apk").write_bytes(body)
