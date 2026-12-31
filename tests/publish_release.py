"""Publish immutable release history and monotonic latest metadata to Firebase."""
import hashlib
import json
import os
from pathlib import Path
import re
import time

import requests
from google.oauth2 import service_account
from google.auth.transport.requests import Request

base=os.environ["RC_FIREBASE_DATABASE_URL"].rstrip("/")
assert re.fullmatch(r"https://[a-z0-9-]+(?:\.[a-z0-9-]+)?\.(?:firebaseio\.com|firebasedatabase\.app)",base)
code=int(Path("out/version-code.txt").read_text().strip())
version=Path("out/version-name.txt").read_text().strip()
prefix=Path("out/package-prefix.txt").read_text().strip()
assert prefix=="com.ruralcompany.mobile"
tag=f"stable-{code}"
assert os.environ["RELEASE_TAG"]==tag
metadata={}
for role,filename in [("app","RuralCompany.apk"),("partner","RuralPartner.apk")]:
    payload=Path("out",filename).read_bytes()
    metadata[role]=dict(packageName=f"{prefix}.{role}",versionCode=code,versionName=version,
        downloadUrl=f"https://github.com/vijaysimha0702-prog/Rural-Company/releases/download/{tag}/{filename}",
        sha256=hashlib.sha256(payload).hexdigest(),bytes=len(payload),
        notes="Rural Company tested release. Review the release notes on GitHub.")
credential=service_account.Credentials.from_service_account_info(
    json.loads(os.environ["FIREBASE_RELEASE_SERVICE_ACCOUNT"]),
    scopes=["https://www.googleapis.com/auth/firebase.database","https://www.googleapis.com/auth/userinfo.email"])
credential.refresh(Request())
headers={"Authorization":f"Bearer {credential.token}"}
endpoint=f"{base}/releases.json"
for attempt in range(6):
    response=requests.get(endpoint,headers={**headers,"X-Firebase-ETag":"true"},timeout=25)
    response.raise_for_status()
    etag=response.headers["ETag"]
    state=response.json() or {}
    history=state.setdefault("versions",{})
    # A retry must never advertise different bytes under a published version.
    if str(code) in history and history[str(code)]!=metadata:
        raise RuntimeError("Version already recorded with different APK bytes")
    history[str(code)]=metadata
    latest=state.get("latest",{})
    latest_code=max((row.get("versionCode",0) for row in latest.values()),default=0)
    if code>=latest_code:
        state["latest"]=metadata
    written=requests.put(endpoint,headers={**headers,"If-Match":etag},json=state,timeout=25)
    if written.status_code==412:
        time.sleep(1)
        continue
    written.raise_for_status()
    break
else:
    raise RuntimeError("Concurrent release metadata updates; retry publishing")
verify=requests.get(f"{base}/releases/versions/{code}.json",timeout=20)
verify.raise_for_status()
assert verify.json()==metadata
print(f"Firebase release version {code} recorded and verified for both apps")
