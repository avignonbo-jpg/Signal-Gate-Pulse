# Pre-Play checklist (nothing goes to Google Play until every box is ticked)

Enforced by a build tripwire at the end of `android/app/build.gradle`: a Play bundle
(`bundle…Release`) will not build while any line below still starts with `- [ ]`, or while the
debug-only caller-number log (item 2) still exists in the source. Release APKs (what CI builds) only
print a reminder. Tick a box by changing `- [ ]` to `- [x]` in a commit that also adds a ledger entry.
Nothing has been uploaded to Google Play yet.

- [ ] **Final applicationId.** Decide and apply the id that will live on Play; it is permanent after the first upload (owner decision D12; currently `com.signalgate.multipoint.pulse`, dropping "multipoint" was suggested). Do this in its own branch, early, and not mixed with other work. Change **applicationId only**: the Kotlin package and `namespace` (`com.signalgate.pulse`) stay as they are; the earlier rename trouble came from mixing the two (see the comment block in `scripts/verify-launch-and-capture.sh`). Change these together in one commit: `android/app/build.gradle` (the default id near line 33 and the `pulse` flavor id near line 154), `scripts/check-architecture-drift.sh` Rule 0 (three lines: the id check, and the two launch-script component checks), `scripts/verify-launch-and-capture.sh` (the documented component string), `.github/workflows/crash-diagnostic.yml` (the component strings), `scripts/capture-device-behavior.sh` (the `PKG` line), and the docs that spell the old id out. Then run the drift script, a full CI run, the crash-diagnostic workflow and the instrumented tests, and uninstall the old package from test phones (the new id installs as a separate app).
- [ ] **Remove the debug-only caller-number log (exception EX-06, owner decision D18).** It is needed for live-device testing and must not ship. In `android/app/src/main/java/com/signalgate/pulse/logic/CallScreeningEngine.kt` delete the comment block and the `if (BuildConfig.DEBUG) { … } else { … }` around the log line ending in `// EX-06`, keep only the redacted message, and drop the now-unused `BuildConfig` import if nothing else uses it. Then `grep -rn '// EX-06' android/app/src` must print nothing and `scripts/check-architecture-drift.sh` must pass. The build guard also refuses a Play bundle while the marker exists.
- [ ] 16 KB page-size check passes for the native libraries (`scripts/check-16kb-alignment.sh`; Build Plan T-414).
- [ ] Version identity for the release: create the tag `release-X.Y.Z`, run `scripts/version-identity.sh --write`, commit `android/version.properties`, and confirm `scripts/version-identity.sh --check` passes (programme S2.1).
- [ ] Final EULA text and `EULA_CURRENT_VERSION` replace the placeholder, and a privacy-policy URL is ready for the Play listing (Build Plan T-403).
- [ ] Permission register approved; the five unused permissions removed or justified (Build Plan T-401, T-402).
- [ ] Release signing secrets are in place; a signed release build and an Android App Bundle both build on CI.
- [ ] Release-candidate gates RC-01 to RC-17 have evidence in the ledger (Build Plan section 12.2).
- [ ] Store listing and in-app wording match what v1.0 does, including that detection quality is deliberately basic (Build Plan T-409).
