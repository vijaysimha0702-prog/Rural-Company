"""Merge booking rules without replacing existing authentication/release rules."""
import json, os
from pathlib import Path
import requests
from google.oauth2 import service_account
from google.auth.transport.requests import Request
from booking_rule_migration import merge_rules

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
# Accept only the exact previously shipped queue validation, leaving other rules unchanged.
legacy["bookingQueue"]=json.loads(json.dumps(expected["bookingQueue"]))
legacy["bookingQueue"]["$id"]["paymentMethod"][".validate"]="newData.isString() && newData.val().matches(/^(CASH|UPI|GPAY|PHONEPE|PAYTM|CREDIT_CARD|DEBIT_CARD|WALLET|NET_BANKING|PAY_LATER)$/)"
legacy["bookingQueue"]["$id"]["payment"][".validate"]="newData.isString() && newData.val().matches(/^(CASH|TEST|TEST_REFUNDED)$/) && ((newData.val() == 'CASH' && newData.parent().child('paymentMethod').val() == 'CASH') || (newData.val() != 'CASH' && newData.parent().child('paymentMethod').val() != 'CASH'))"
# Exact v1.6.40 rules are eligible for the request-only launch upgrade.
legacy["liveBookingQueue"]=json.loads(json.dumps(expected["liveBookingQueue"]))
legacy["liveBookingQueue"]["$id"][".write"]=legacy["liveBookingQueue"]["$id"][".write"].replace("(!root.child('liveSettings').child('enabled').exists() || root.child('liveSettings').child('enabled').val() == true)","root.child('liveSettings').child('enabled').val() == true")
legacy["liveSettings"]=json.loads(json.dumps(expected["liveSettings"]))
legacy["liveSettings"][".validate"]="newData.hasChildren(['enabled','readyPartnerUid']) && newData.child('readyPartnerUid').isString() && ((newData.child('enabled').val() == false && newData.child('readyPartnerUid').val() == '') || (newData.child('enabled').val() == true && root.child('partners').child(newData.child('readyPartnerUid').val()).val() == true))"
# Exact, repository-reviewed predecessor snapshots allow the advance and grouped
# payment migrations without accepting unexpected production edits.
predecessors=json.loads(Path("scripts/booking-rule-predecessors.json").read_text())
names=("bookingQueue","bookingDetails","partners","partnerApplications","addresses","services","admins","upiConfig","upiClaims","upiVerifiedRefs","liveSettings","liveBookingQueue","liveBookingDetails","liveUpiConfig","liveUpiClaims","liveUpiVerifiedRefs")
current=merge_rules(current,expected,legacy,predecessors,names)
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
existing=r.json()
# RTDB serializes densely populated numeric keys as a JSON array.
# Preserve every non-null entry and patch only absent numeric keys.
if existing is None:
    existing={}
elif isinstance(existing,list):
    existing={str(index): value for index,value in enumerate(existing) if value is not None}
if not isinstance(existing,dict) or any(not key.isdecimal() or not isinstance(value,dict) for key,value in existing.items()):
    raise SystemExit("Unexpected catalogue structure")
missing={key: value for key,value in services.items() if key not in existing}
if missing:
    r=requests.patch(base+"/services.json",headers=headers,json=missing,timeout=25)
    r.raise_for_status()
print("Firebase booking rules verified; missing catalogue entries added",len(missing))
