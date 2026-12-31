#!/usr/bin/env bash
# One-time setup from an owner-controlled Bash terminal. No billing APIs.
set -euo pipefail
umask 077
PROJECT=rural-company-78e5c
REPO=vijaysimha0702-prog/Rural-Company
DATABASE=https://rural-company-78e5c-default-rtdb.asia-southeast1.firebasedatabase.app
ACCOUNT="release-publisher@$PROJECT.iam.gserviceaccount.com"
BACKUP="${HOME}/.rural-company-release"
for command in gcloud gh keytool openssl base64 tr; do
  command -v "$command" >/dev/null || { echo "Install the free CLI: $command"; exit 1; }
done
gcloud auth list --filter=status:ACTIVE --format='value(account)' | grep -q . || { echo "First run gcloud auth login"; exit 1; }
gh auth status --hostname github.com >/dev/null 2>&1 || { echo "First run gh auth login --hostname github.com"; exit 1; }
gh repo view "$REPO" --json nameWithOwner --jq .nameWithOwner | grep -Fxq "$REPO"
mkdir -p "$BACKUP"
chmod 700 "$BACKUP"
KEY="$BACKUP/rural-release.p12"
PASSWORD="$BACKUP/signing-password"
FIREBASE="$BACKUP/firebase-publisher.json"
existing="$(gh variable list -R "$REPO" --json name,value --jq '.[] | select(.name=="RC_SIGNER_SHA256") | .value')"
if [[ ! -f "$KEY" ]]; then
  if [[ -n "$existing" ]] || gh secret list -R "$REPO" --json name --jq '.[].name' | grep -Fxq RC_SIGNING_KEY_B64; then
    echo "A signing key is already configured. Restore the original key; do not generate a replacement."
    exit 1
  fi
  test ! -f "$PASSWORD" || { echo "Incomplete local backup. Recover it before proceeding."; exit 1; }
  openssl rand -hex 32 > "$PASSWORD"
  keytool -genkeypair -alias rc -keyalg RSA -keysize 3072 -validity 10000 -storetype PKCS12 -keystore "$KEY" -storepass:file "$PASSWORD" -keypass:file "$PASSWORD" -dname 'CN=Rural Company'
fi
test -s "$PASSWORD"
fingerprint="$(keytool -exportcert -alias rc -keystore "$KEY" -storepass:file "$PASSWORD" | openssl dgst -sha256 | awk '{print $NF}')"
[[ "$fingerprint" =~ ^[a-f0-9]{64}$ ]]
[[ -z "$existing" || "$existing" == "$fingerprint" ]] || { echo "Signing certificate mismatch. Aborting."; exit 1; }

# This dedicated account has database permissions on this NEW project only.
if ! gcloud iam service-accounts describe "$ACCOUNT" --project="$PROJECT" >/dev/null 2>&1; then
  gcloud iam service-accounts create release-publisher --project="$PROJECT" --display-name="Rural release publisher"
fi
gcloud projects add-iam-policy-binding "$PROJECT" --member="serviceAccount:$ACCOUNT" --role="roles/firebasedatabase.admin" --condition=None --quiet >/dev/null
if [[ ! -s "$FIREBASE" ]]; then
  gcloud iam service-accounts keys create "$FIREBASE" --iam-account="$ACCOUNT" --project="$PROJECT"
fi
# Never print or paste private keys. The authenticated GitHub CLI encrypts secrets.
base64 < "$KEY" | tr -d '\n' | gh secret set RC_SIGNING_KEY_B64 -R "$REPO"
gh secret set RC_SIGNING_PASSWORD -R "$REPO" < "$PASSWORD"
gh secret set FIREBASE_RELEASE_SERVICE_ACCOUNT -R "$REPO" < "$FIREBASE"
gh variable set RC_SIGNER_SHA256 -R "$REPO" --body "$fingerprint"
gh variable set RC_FIREBASE_DATABASE_URL -R "$REPO" --body "$DATABASE"
echo "Signing and Firebase secrets configured."
echo "Keep a secure offline backup of the keystore and password in $BACKUP."
echo "Do not share or commit these files. Trigger the Rural Company workflow to build the permanent release."
