#!/usr/bin/env bash
# Creates a release signing key for AI Career Assistant, outside version control.
#
#   scripts/create-release-keystore.sh
#
# Writes keystore/release.jks and keystore.properties (both git-ignored) with random
# passwords. Back both files up somewhere safe: an app on Google Play can only be updated
# with the same key (or through Play App Signing's key upgrade).
set -euo pipefail
cd "$(dirname "$0")/.."

if [[ -f keystore.properties || -f keystore/release.jks ]]; then
  echo "A release keystore already exists (keystore.properties / keystore/release.jks). Not overwriting it." >&2
  exit 1
fi

mkdir -p keystore
# openssl rather than `tr < /dev/urandom | head`, which fails under pipefail (SIGPIPE).
password="$(openssl rand -hex 24)"
alias="career-assistant"

keytool -genkeypair -v \
  -keystore keystore/release.jks -storetype PKCS12 \
  -alias "$alias" -keyalg RSA -keysize 4096 -validity 10000 \
  -storepass "$password" -keypass "$password" \
  -dname "CN=AI Career Assistant, O=Personal, C=TR" >/dev/null

cat > keystore.properties <<PROPS
storeFile=keystore/release.jks
storePassword=$password
keyAlias=$alias
keyPassword=$password
PROPS
chmod 600 keystore.properties keystore/release.jks

echo "Created keystore/release.jks and keystore.properties."
echo "Back them up; they are git-ignored and cannot be recovered."
echo "For CI, store these as secrets:"
echo "  CAREER_ASSISTANT_KEYSTORE_BASE64  = \$(base64 < keystore/release.jks)"
echo "  CAREER_ASSISTANT_KEYSTORE_PASSWORD, CAREER_ASSISTANT_KEY_ALIAS, CAREER_ASSISTANT_KEY_PASSWORD"
