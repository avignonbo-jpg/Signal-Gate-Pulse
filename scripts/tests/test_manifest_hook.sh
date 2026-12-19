#!/bin/bash
# 10-manifest-register.sh: baseline, unchanged, undeclared change, declared change, flags.
. "$(dirname "$0")/lib.sh"
TMP="$(mktemp -d)"; trap 'rm -rf "$TMP"' EXIT
HOOK="$REPO_ROOT/scripts/termux/hooks.d/10-manifest-register.sh"
R="$TMP/r"; MF="$R/android/app/src/main/AndroidManifest.xml"; mkdir -p "$(dirname "$MF")"
cat > "$MF" <<XML
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-permission android:name="android.permission.READ_CONTACTS" />
    <application android:allowBackup="false" android:name=".MainApplication">
        <activity android:name=".MainActivity" android:exported="true">
            <intent-filter><action android:name="android.intent.action.MAIN" /></intent-filter>
        </activity>
        <service android:name=".ScreeningService" android:exported="true" android:permission="android.permission.BIND_SCREENING_SERVICE" />
    </application>
</manifest>
XML
run() { PULSE_ROOT="$R" PULSE_ENTRY_FILES="$1" bash "$HOOK"; }

echo "[manifest] baseline"
run "x.md" >"$TMP/o" 2>&1; assert_rc $? 0 "first run exits 0"
assert_has "$R/docs/manifest-register.txt" "uses-permission android.permission.READ_CONTACTS" "register lists the permission"
assert_has "$R/docs/manifest-register.txt" "service .ScreeningService exported=true permission=android.permission.BIND_SCREENING_SERVICE" "register lists the service with exported and permission"
assert_has "$R/docs/manifest-register.txt" "application allowBackup=false" "register lists the backup flag"
assert_has "$R/docs/manifest-register.txt" "intent-action .MainActivity android.intent.action.MAIN" "register lists intent actions"
cp "$R/docs/manifest-register.txt" "$TMP/reg1"

echo "[manifest] unchanged"
run "x.md" >"$TMP/o" 2>&1; assert_rc $? 0 "unchanged manifest exits 0"
assert_same_file "$R/docs/manifest-register.txt" "$TMP/reg1" "register untouched"

echo "[manifest] a change the entry does not mention is flagged"
sed -i 's#<uses-permission android:name="android.permission.READ_CONTACTS" />#&<uses-permission android:name="android.permission.READ_CALL_LOG" />#' "$MF"
run "x.md" >"$TMP/o" 2>&1; assert_rc $? 1 "undeclared permission added -> exit 1"
assert_has "$TMP/o" "READ_CALL_LOG" "difference names the new permission"
assert_same_file "$R/docs/manifest-register.txt" "$TMP/reg1" "register NOT updated for an undeclared change"
grep -q "does not list AndroidManifest.xml" "$TMP/o" && pass "message explains what to do" || fail "message explains what to do"

echo "[manifest] a declared change updates the register"
run "android/app/src/main/AndroidManifest.xml, y.md" >"$TMP/o" 2>&1; assert_rc $? 0 "declared change exits 0"
assert_has "$R/docs/manifest-register.txt" "READ_CALL_LOG" "register now has the permission"

echo "[manifest] flags and exported changes are caught"
sed -i 's/allowBackup="false"/allowBackup="true"/' "$MF"
run "x.md" >"$TMP/o" 2>&1; assert_rc $? 1 "allowBackup flipped -> exit 1"
sed -i 's/allowBackup="true"/allowBackup="false"/' "$MF"
sed -i 's/android:name=".ScreeningService" android:exported="true"/android:name=".ScreeningService" android:exported="false"/' "$MF"
run "x.md" >"$TMP/o" 2>&1; assert_rc $? 1 "exported flipped -> exit 1"

echo "[manifest] it never edits the manifest and tolerates absence"
cp "$MF" "$TMP/mf.before"; run "x.md" >/dev/null 2>&1; assert_same_file "$MF" "$TMP/mf.before" "manifest byte-for-byte unchanged by the hook"
rm "$MF"; run "x.md" >"$TMP/o" 2>&1; assert_rc $? 0 "missing manifest is skipped, not an error"
printf 'not xml' > "$MF"; run "x.md" >"$TMP/o" 2>&1; assert_rc $? 1 "unparseable manifest exits 1"

echo "[manifest] the real manifest parses and yields the expected surface"
PULSE_ROOT="$TMP/real" ; mkdir -p "$TMP/real/docs"
PULSE_ROOT="$TMP/real" PULSE_MANIFEST="$REPO_ROOT/android/app/src/main/AndroidManifest.xml" PULSE_ENTRY_FILES=x bash "$HOOK" >"$TMP/o" 2>&1; assert_rc $? 0 "real manifest produces a register"
n="$(grep -c '^uses-permission ' "$TMP/real/docs/manifest-register.txt")"; assert_eq "$n" "11" "register lists all 11 uses-permission elements"
finish
