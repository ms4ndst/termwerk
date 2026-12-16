#!/usr/bin/env bash
# Changes the password of the signing key and writes it to keystore.properties. The key itself stays the same, so
# phones keep accepting updates. The password is typed, never shown, and not passed on a command line.
set -euo pipefail
umask 077
cd "$(dirname "$0")/.."
store=release.keystore
props=keystore.properties

value() { sed -n "s/^$1=//p" "$props" | tr -d '\r' | sed 's/\\\(.\)/\1/g'; }
[ -f "$store" ] && [ -f "$props" ] || { echo "Needs $store and $props in $PWD" >&2; exit 1; }
command -v keytool >/dev/null || { echo "Needs keytool, from a JDK" >&2; exit 1; }
alias_name=$(value keyAlias)
OLD=$(value storePassword)

read -rsp "New password (at least 12 characters): " NEW; echo
read -rsp "The same again: " again; echo
[ "$NEW" = "$again" ] || { echo "They aren't the same. Nothing changed." >&2; exit 1; }
[ "${#NEW}" -ge 12 ] || { echo "Too short. Nothing changed." >&2; exit 1; }
[ "$NEW" != "$OLD" ] || { echo "That's the old one. Nothing changed." >&2; exit 1; }
LC_ALL=C; case "$NEW" in *[!\ -~]*) echo "Only plain letters, digits and signs, please. Nothing changed." >&2; exit 1;; esac
export OLD NEW

# Everything happens on copies, which only replace the real files once the new password has been seen to work.
work=$(mktemp -d ./.signing.XXXXXX)
trap 'rm -rf "$work"' EXIT
cp "$store" "$work/store"
keytool -storepasswd -keystore "$work/store" -storepass:env OLD -new:env NEW
# Making a request needs the private key, so this fails if its password didn't change along.
keytool -certreq -keystore "$work/store" -alias "$alias_name" -storepass:env NEW -keypass:env NEW -file "$work/request"
escaped=$(printf '%s' "$NEW" | sed 's/[\\ ]/\\&/g')
{ grep -v -E '^(storePassword|keyPassword)=' "$props" || true; printf 'storePassword=%s\nkeyPassword=%s\n' "$escaped" "$escaped"; } > "$work/props"
mv "$work/store" "$store"
mv "$work/props" "$props"
echo "Done. Keep a copy of $store and $props somewhere safe, and the password in your password manager."
