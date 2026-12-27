#!/usr/bin/env bash
# Creates the permanent key used to sign ThumbDS and stores it as secrets of the GitHub repository.
# Run it once, in your own computer. Requires the GitHub CLI (gh), already logged in, and keytool, which is included in any JDK.
set -euo pipefail

REPO="${THUMBDS_REPO:-gpressutto5/thumbDS-android}"
DIRECTORY="${THUMBDS_KEY_DIR:-$HOME/thumbds-signing}"
KEYSTORE="$DIRECTORY/thumbds.jks"
REF="$(git -C "$(dirname "$0")" branch --show-current 2> /dev/null || true)"
REF="${REF:-master}"
PASSWORD_FILE="$DIRECTORY/password.txt"

fail() { echo "Error: $1" >&2; exit 1; }

command -v gh > /dev/null || fail "GitHub CLI not found. Install it from https://cli.github.com"
keytool -help > /dev/null 2>&1 || fail "keytool not found. Install a JDK first"
gh auth status > /dev/null 2>&1 || fail "Run 'gh auth login' first"

umask 077
if [ -e "$KEYSTORE" ]; then
  [ -s "$PASSWORD_FILE" ] || fail "$KEYSTORE already exists but $PASSWORD_FILE doesn't"
  echo "Using the existing key in $DIRECTORY"
else
  mkdir -p "$DIRECTORY"
  openssl rand -hex 24 > "$PASSWORD_FILE"
  keytool -genkeypair -keystore "$KEYSTORE" -storetype PKCS12 -storepass:file "$PASSWORD_FILE" -alias thumbds \
    -keyalg RSA -keysize 4096 -validity 36500 -dname "CN=ThumbDS"
fi

base64 < "$KEYSTORE" | tr -d '\n' | gh secret set THUMBDS_KEYSTORE --repo "$REPO"
tr -d '\n' < "$PASSWORD_FILE" | gh secret set THUMBDS_KEYSTORE_PASSWORD --repo "$REPO"
gh workflow run build.yaml --repo "$REPO" --ref "$REF"

echo
echo "Done. A build of $REF signed with the new key is starting: https://github.com/$REPO/actions"
echo "Back up $DIRECTORY somewhere safe, such as a password manager. If you lose it, nobody who has the app will be able to update it."
