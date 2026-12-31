"""Merge booking rules without replacing existing authentication/release rules."""
import json, os
from pathlib import Path
import requests
from google.oauth2 import service_account
from google.auth.transport.requests import Request

base=os.environ["RC_FIREBASE_DATABASE_URL"].rstrip("/")
if base!="https://rural-company-78e5c-default-rtdb.asia-southeast1.firebasedatabase.app":
    raise SystemExit("Unexpected Firebase project")
credential=service_account.Credentials.from_service_account_info(json.loads(os.environ["FIREBASE_RELEASE_SERVICE_ACCOUNT"]),scopes=["https://www.googleapis.com/auth/firebase.database","https://www.googleapis.com/auth/userinfo.email"])
credential.refresh(Request())
headers={"Authorization":f"Bearer {credential.token}"}
url=base+"/.settings/rules.json"
live=requests.get(url,headers=headers,timeout=25)
live.raise_for_status()
current=live.json()
expected=json.loads(Path("firebase/database.rules.json").read_text())["rules"]
assert current["rules"].get(".read") in (False,"false") and current["rules"].get(".write") in (False,"false")
# Permit only the exact previous partner rules when upgrading admin access.
legacy = {
    "partners": {"$uid":{".read":"auth != null && auth.uid == $uid",".write":False}},
    "partnerApplications": {"$uid":{".read":"auth != null && auth.uid == $uid",".write":"auth != null && auth.uid == $uid && root.child('users').child(auth.uid).exists() && !data.exists() && newData.exists()",".validate":"newData.hasChildren(['requestedAt','email'])","requestedAt":{".validate":"newData.isNumber() && newData.val() == now"},"email":{".validate":"newData.isString() && newData.val() == auth.token.email"},"$other":{".validate":False}}}
}
for name in ("bookingQueue","bookingDetails","partners","partnerApplications","addresses","services","admins"):
    previous=current["rules"].get(name)
    if previous is not None and previous!=expected[name] and previous!=legacy.get(name):
        raise SystemExit("Existing cloud rule differs: "+name+". Admin review required.")
    current["rules"][name]=expected[name]
response=requests.put(url,headers=headers,json=current,timeout=25)
response.raise_for_status()
verified=requests.get(url,headers=headers,timeout=25)
verified.raise_for_status()
assert verified.json()==current
services={}
for line in Path("src/main/resources/catalog.tsv").read_text().splitlines():
    cols=line.split("\t")
    services[cols[0]]={"id":int(cols[0]),"name":cols[3],"price":int(cols[4])}
r=requests.get(base+"/services.json",headers=headers,timeout=25)
r.raise_for_status()
existing=r.json() or {}
if not isinstance(existing,dict):
    raise SystemExit("Unexpected catalogue structure")
missing={key: value for key,value in services.items() if key not in existing}
if missing:
    r=requests.patch(base+"/services.json",headers=headers,json=missing,timeout=25)
    r.raise_for_status()
print("Firebase booking rules verified; missing catalogue entries added",len(missing))
