# Signal-Gate-Pulse candidate test patch

Target branch: `test/sqlcipher-4.6.1-candidate`

This patch adds five JVM test classes matched to the production APIs inspected on the candidate branch:
- `BloomFilterEngineTest`
- `PrecedenceEngineTest`
- `SanitizationEngineTest`
- `CallLogRepositoryTest`
- `SettingRepositoryTest`

## Apply
Extract this ZIP at the repository root, preserving the included paths. Apply only to the candidate worktree, not `consumer-v1`.

## Validate
From `android/`:

```bash
./gradlew :app:testPulseDebugUnitTest --no-daemon
```

Then run:

```bash
git status --short
git diff --check
git diff --stat
```

The existing candidate `Pulse Consumer CI` workflow already runs the JVM unit-test task, so no separate workflow is needed for these test classes. A push to the candidate branch should trigger it.

## Scope
These are JVM tests, not SQLCipher instrumentation tests. They do not establish encrypted database open/reopen, wrong-key rejection, encrypted migration, release ABI packaging, or Keystore integration. No repository files, branch refs, commits, or PR metadata were changed while preparing this patch.
