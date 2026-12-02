#!/usr/bin/env bash
# check-16kb-alignment.sh — report whether native libraries are 16 KB page-size compatible.
#
# Why: Google Play requires apps that target Android 15+ (this app targets SDK 35)
# to run on devices with 16 KB memory pages. A 64-bit native library is compatible
# only if every LOAD segment in its ELF program headers is aligned to at least
# 0x4000 (16384). SQLCipher ships such libraries (sqlcipher-android 4.5.5 is the
# declared version), so each ABI's .so must be inspected. Zip alignment of the APK
# is a separate mandatory check for APK inputs; missing zipalign is a failure.
#
# Usage (Termux: pkg install curl unzip binutils):
#   bash check-16kb-alignment.sh                 # downloads sqlcipher-android 4.5.5 from Maven Central
#   bash check-16kb-alignment.sh 4.6.1           # another sqlcipher-android version
#   bash check-16kb-alignment.sh /path/app.apk   # inspect a built APK instead
#   AAR_FILE=/path/lib.aar bash check-16kb-alignment.sh   # inspect a local AAR (no network)
#
# Exit code: 0 all 64-bit libraries pass; 1 at least one fails; 2 nothing could be inspected.
# Nothing is modified; downloads go to a temp directory that is removed on exit.
set -euo pipefail

for tool in readelf unzip; do
  command -v "$tool" >/dev/null || { echo "Missing tool: $tool (Termux: pkg install binutils unzip curl)"; exit 2; }
done

ARG="${1:-4.5.5}"
WORK="$(mktemp -d)"; trap 'rm -rf "$WORK"' EXIT
SRC=""

if [ -n "${AAR_FILE:-}" ]; then
  SRC="$AAR_FILE"
elif [ -f "$ARG" ]; then
  SRC="$ARG"
else
  command -v curl >/dev/null || { echo "Missing tool: curl"; exit 2; }
  URL="https://repo1.maven.org/maven2/net/zetetic/sqlcipher-android/${ARG}/sqlcipher-android-${ARG}.aar"
  echo "Downloading $URL"
  curl -fsSL "$URL" -o "$WORK/lib.aar" || { echo "Download failed (HTTP error or no network)."; exit 2; }
  SRC="$WORK/lib.aar"
fi

unzip -q -o "$SRC" -d "$WORK/x"
# AAR keeps libraries under jni/<abi>/, an APK under lib/<abi>/.
mapfile -t LIBS < <(find "$WORK/x" \( -path '*/jni/*/*.so' -o -path '*/lib/*/*.so' \) | sort)
[ "${#LIBS[@]}" -gt 0 ] || { echo "No native libraries found in $SRC."; exit 2; }

FAIL=0
SEEN_64=0
printf '%-14s %-28s %-10s %s\n' ABI LIBRARY MIN_ALIGN VERDICT
for so in "${LIBS[@]}"; do
  abi="$(basename "$(dirname "$so")")"
  name="$(basename "$so")"
  is_64=0
  case "$abi" in
    arm64-v8a|x86_64) is_64=1; SEEN_64=1 ;;
  esac

  # The last column of each LOAD line in `readelf -lW` is the segment alignment.
  min=""
  while read -r a; do
    v=$((a))
    if [ -z "$min" ] || [ "$v" -lt "$min" ]; then min="$v"; fi
  done < <(readelf -lW "$so" | awk '$1=="LOAD" {print $NF}')

  if [ -z "$min" ]; then
    printf '%-14s %-28s %-10s %s\n' "$abi" "$name" "?" "UNREADABLE"
    if [ "$is_64" -eq 1 ]; then FAIL=1; fi
    continue
  fi

  case "$abi" in
    arm64-v8a|x86_64)
      if [ "$min" -ge 16384 ]; then verdict="PASS (16 KB ok)"; else verdict="FAIL (needs >= 0x4000)"; FAIL=1; fi ;;
    *) verdict="n/a (32-bit ABI, not required)" ;;
  esac
  printf '%-14s %-28s 0x%-8x %s\n' "$abi" "$name" "$min" "$verdict"
done

if [ "$SEEN_64" -eq 0 ]; then
  echo "FAIL: no 64-bit native libraries were found to inspect."
  FAIL=1
fi

case "$SRC" in
  *.apk)
    if ! command -v zipalign >/dev/null; then
      echo "FAIL: zipalign is required for APK inspection but was not found."
      FAIL=1
    else
      echo
      echo "APK zip alignment:"
      zipalign -c -P 16 -v 4 "$SRC" | tail -3 || FAIL=1
    fi ;;
esac

echo
if [ "$FAIL" -eq 0 ]; then echo "RESULT: all inspected 64-bit libraries are 16 KB compatible."; else echo "RESULT: at least one 64-bit library is NOT 16 KB compatible."; fi
exit "$FAIL"
