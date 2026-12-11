#!/usr/bin/env bash
# Signs a staged Maven repository and uploads it to the Central Portal as USER_MANAGED (a human clicks Publish on
# central.sonatype.com). Runs in the privileged release job: no Gradle, no project code.
#
# Usage: central-upload.sh <staging-dir> <version>
# Env:   GPG_PRIVATE_KEY, GPG_PASSPHRASE, MAVEN_CENTRAL_USERNAME, MAVEN_CENTRAL_PASSWORD (Central Portal user token)
set -euo pipefail

staging="$1"
version="$2"
[ -d "$staging" ] || { echo "no staging dir: $staging" >&2; exit 1; }

export GNUPGHOME="$(mktemp -d)"
trap 'rm -rf "$GNUPGHOME"' EXIT
printf '%s' "$GPG_PRIVATE_KEY" | gpg --batch --import

# The bundle holds artifacts, checksums and signatures only.
find "$staging" -name 'maven-metadata*' -delete
find "$staging" -type f ! -name '*.md5' ! -name '*.sha1' ! -name '*.sha256' ! -name '*.sha512' ! -name '*.asc' |
  while read -r f; do
    gpg --batch --yes --pinentry-mode loopback --passphrase "$GPG_PASSPHRASE" --armor --detach-sign "$f"
    [ -f "$f.md5" ] || md5sum "$f" | cut -d' ' -f1 > "$f.md5"
    [ -f "$f.sha1" ] || sha1sum "$f" | cut -d' ' -f1 > "$f.sha1"
  done

bundle="$(mktemp -d)/bundle.zip"
(cd "$staging" && zip -qr "$bundle" .)

token="$(printf '%s:%s' "$MAVEN_CENTRAL_USERNAME" "$MAVEN_CENTRAL_PASSWORD" | base64 | tr -d '\n')"
curl --fail-with-body -sS -X POST \
  -H "Authorization: Bearer $token" \
  -F "bundle=@$bundle" \
  "https://central.sonatype.com/api/v1/publisher/upload?publishingType=USER_MANAGED&name=asyncapi-tools-kmp-$version"
echo
