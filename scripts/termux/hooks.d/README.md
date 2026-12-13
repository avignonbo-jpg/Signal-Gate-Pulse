# Record hooks

`pulse-record.sh` runs every **executable** `*.sh` file in this folder, in name order,
after an entry has been written to `PROJECT_LEDGER.md` and `Source-Of-Truth.md` and the
ledger gate has passed. Use this for any further file that must be updated per entry.

Each hook receives these environment variables: `PULSE_ROOT`, `PULSE_ENTRY_DATE`,
`PULSE_ENTRY_TITLE`, `PULSE_ENTRY_FILES`, `PULSE_ENTRY_COMMIT`, `PULSE_ENTRY_STATUS`,
`PULSE_ENTRY_SCOPE`. A hook that exits non-zero makes `pulse-record.sh` exit 3 (the
ledger and SoT are already written at that point). Files that are not executable,
such as this one, are ignored.
