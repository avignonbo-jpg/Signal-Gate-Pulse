SignalGate Pulse — Phase R bundle: how to use it from Termux
============================================================

What this does
  Your repo is at 27dc736 with the snapshot-1b38a22 programme files sitting in the working tree, uncommitted.
  install-phase-r.sh turns that into governed, committed work on ONE NEW LOCAL BRANCH (phase-r/all), in four
  stages, running the repo's own gates after each stage. It never pushes and never touches consumer-v1.

  1  commit the 1b38a22 programme work (48 files) as one commit (a patch proves the tree matches first)
  2  D18: keep ONE debug-only caller-number log line, marked // EX-06 (needed for live-device testing)
  3  governance: archive the old files from fda4c83, append the ledger entries, adopt Contract v2.1, Source of
     Truth rev B2, Build Plan, findings, Manus file, README pointers; let the continuity gate honour the
     accepted ledger reset (efb5c64); add the T-003 and 16 KB scripts (not wired into CI)
  4  pre-Play tripwire: PRE-PLAY-CHECKLIST.md + a Gradle guard: a Play bundle will not build until the checklist
     is ticked and the EX-06 line is removed (release APKs only print a reminder)

Steps
  1. unzip -o ~/storage/downloads/pulse-phase-r-bundle.zip -d ~/
  2. cd ~/Signal-Gate-Pulse
     git fetch origin
     git rev-parse --is-shallow-repository      (if it prints true: git fetch --unshallow)
     Do NOT run git checkout or git pull yet if `git status` shows the snapshot files: you are on consumer-v1 at
     27dc736 and that is what the installer expects.
  3. bash ~/pulse-phase-r-bundle/install-phase-r.sh ~/pulse-phase-r-bundle
     If it prints STOP, nothing was pushed; the message says how to discard the branch.
  4. bash ~/pulse-phase-r-bundle/verify-phase-r.sh        PASS/FAIL list for T-001..T-005, D18 and the tripwire
     git --no-pager log --oneline -9
     git --no-pager diff --stat consumer-v1..phase-r/all
     git --no-pager diff consumer-v1..phase-r/all -- README.md
  5. Publish only after step 4 looks right. These start CI, so watch the run:
       git push -u origin phase-r/all            (review on GitHub first), or
       git checkout consumer-v1 && git merge --ff-only phase-r/all && git push origin consumer-v1

What to expect from CI (none of it has run yet)
  - The snapshot's Kotlin has never been built in your repo, and the Gradle tripwire has never been run by Gradle.
    If the release APK job breaks, the tripwire commit is the last one: git revert <that commit>.
  - A release APK should still build and print a REMINDER line. Only bundle...Release is meant to fail.

If the installer reports the continuity gate names another commit besides efb5c64
  That is a second ledger removal in history. Look at it; only accept it deliberately by rerunning on a fresh
  branch with ACCEPT_RESET_HASHES="efb5c64 <other hash>".

Other things in this bundle
  scripts/check-16kb-alignment.sh   run now, any time:  pkg install curl unzip binutils && bash scripts/check-16kb-alignment.sh
  docs/                             the documents the installer copies in
  ledger-entries/                   the ledger entries it appends (read them before you run it)
