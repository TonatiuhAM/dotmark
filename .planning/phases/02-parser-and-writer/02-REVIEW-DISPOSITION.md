---
phase: 02
review: 02-REVIEW.md
titles: json
findings:
  - id: WR-01
    severity: warning
    disposition: open
    title: "`Document` invariants permit a last line that cannot round-trip"
  - id: WR-02
    severity: warning
    disposition: open
    title: "`Document` has no way to hold \"no trailing newline\" state independent of the last line, so deleting the last line changes the file's EOF convention silently"
  - id: IN-01
    severity: info
    disposition: open
    title: "Literal invisible U+FEFF character in source"
  - id: IN-02
    severity: info
    disposition: open
    title: "Date inheritance crosses year headings (spec-literal, flagged assumption)"
  - id: IN-03
    severity: info
    disposition: open
    title: "`makeChildOfPrevious` KDoc over-promises the resulting hierarchy"
  - id: IN-04
    severity: info
    disposition: open
    title: "Duplicated \"same entry after re-parse\" logic and tag grammar"
  - id: IN-05
    severity: info
    disposition: open
    title: "Impossible-state guard in `fixDayHeading`"
open: 7
total: 7
recorded: 2026-12-04T18:55:16.136Z
---

# Phase 02: Code Review Disposition

| Finding | Severity | Disposition | Source |
|---------|----------|-------------|--------|
| WR-01 | warning | open | - |
| WR-02 | warning | open | - |
| IN-01 | info | open | - |
| IN-02 | info | open | - |
| IN-03 | info | open | - |
| IN-04 | info | open | - |
| IN-05 | info | open | - |

Dispositions: `open` (recorded, not yet triaged), `fixed`, `skipped`, `deferred`.
Set `deferred` by hand and put the reason in the Source cell; both are preserved. A `|` in the reason is kept as prose and escaped on the next run.
Re-running the gate keeps every row it can. A row the current review no longer reports is kept and its Source cell flagged, so a finding does not leave this record silently. ONE exception: when a finding id is REUSED by a different finding, the earlier decision cannot keep a row — the id is taken — and it is dropped. A RECORDED decision (anything but `open`) is named on the console when that happens; a row still at `open` is replaced silently, because `open` records no decision to lose.
