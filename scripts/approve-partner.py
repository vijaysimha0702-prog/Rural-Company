"""Approve an explicit partner application; execute only as a repository administrator."""
import json, os, re
import requests
from google.oauth2 import service_account
from google.auth.transport.requests import Request
uid=os.environ["RC_PARTNER_UID"].strip()
if not re.fullmatch(r"[A-Za-z0-9_-]{1,128}",uid):raise SystemExit("Invalid Firebase user ID")
base=os.environ["RC_FIREBASE_DATABASE_URL"].rstrip("/")
if base!="https://rural-company-78e5c-default-rtdb.asia-southeast1.firebasedatabase.app":raise SystemExit("Unexpected Firebase project")
cred=service_account.Credentials.from_service_account_info(json.loads(os.environ["FIREBASE_RELEASE_SERVICE_ACCOUNT"]),scopes=["https://www.googleapis.com/auth/firebase.database","https://www.googleapis.com/auth/userinfo.email"])
cred.refresh(Request())
headers={"Authorization":f"Bearer {cred.token}"}
r=requests.get(base+"/partnerApplications/"+uid+".json",headers=headers,timeout=25)
r.raise_for_status()
if not isinstance(r.json(),dict):raise SystemExit("No partner application for supplied UID")
r=requests.put(base+"/partners/"+uid+".json",headers=headers,json=True,timeout=25)
r.raise_for_status()
print("Partner approved")
