#!/usr/bin/env bash
# Makes keystore.properties again when it's lost, from the key and its password. The password is typed, never shown, and
# not passed on a command line. The key isn't changed.
set -euo pipefail
umask 077
cd "$(dirname "$0")/.."
store=release.keystore
props=keystore.properties

[ -f "$store" ] || { echo "Needs $store in $PWD" >&2; exit 1; }
[ ! -e "$props" ] || { echo "$props is already there. Nothing changed." >&2; exit 1; }
command -v keytool >/dev/null || { echo "Needs keytool, from a JDK" >&2; exit 1; }

read -rsp "Password of the signing key: " PASS; echo
export PASS
entries=$(LC_ALL=C keytool -J-Duser.language=en -list -keystore "$store" -storepass:env PASS 2>/dev/null) ||
    { echo "That isn't the password. Nothing changed." >&2; exit 1; }
alias_name=$(printf '%s\n' "$entries" | sed -n 's/^\(.*\), [^,]*, [^,]*, PrivateKeyEntry.*/\1/p' | head -1)
[ -n "$alias_name" ] || { echo "There's no signing key in $store. Nothing changed." >&2; exit 1; }
# Making a request needs the private key, so this fails if it has another password.
keytool -certreq -keystore "$store" -alias "$alias_name" -storepass:env PASS -keypass:env PASS >/dev/null 2>&1 ||
    { echo "The key itself has another password. Nothing changed." >&2; exit 1; }

escaped=$(printf '%s' "$PASS" | sed 's/[\\ ]/\\&/g')
printf 'storePassword=%s\nkeyPassword=%s\nkeyAlias=%s\nstoreFile=../%s\n' "$escaped" "$escaped" "$alias_name" "$store" > "$props"
echo "Done. Keep a copy of $store and $props somewhere safe."
