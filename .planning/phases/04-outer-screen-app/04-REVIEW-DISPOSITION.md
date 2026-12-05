---
phase: 04-outer-screen-app
source: 04-REVIEW.md
updated: 2026-12-05
counts: { critical: 0, warning: 10, info: 7 }
---

# Phase 04 — Code review disposition

| Finding | Severity | Disposition | Note |
|---------|----------|-------------|------|
| WR-01 previous rows under new title | warning | accepted | User decision item 26 (ADR-169): one-frame title over previous rows is acceptable. |
| WR-02 failed undo re-push without generation guard | warning | fixed | 3bd8da1 |
| WR-03 start()/refresh() race; start() re-runs on fold | warning | fixed | 96e5247 |
| WR-04 second tap on optimistic row → false discard banner | warning | fixed | 8a0bcc1 |
| WR-05 DataStore corruption crashes every launch | warning | fixed | 6a98a51; also closes SECURITY.md §5.4. |
| WR-06 non-primary doc-id prefix mapping; switchFile stores unchecked path | warning | partial | a114884 (existence check). `home:` mapping needs user decision. |
| WR-07 TalkBack custom actions on non-merged container | warning | fixed | 1652586; confirm with TalkBack on device. |
| WR-08 notices not announced; sheets don't hide background | warning | partial | 0e9d030; spoken sheet/menu/panel titles need user decision. |
| WR-09 unlabeled Settings controls | warning | partial | ed44502; stepper wording and time-button reading need user decision. |
| WR-10 task state exposed only via next action | warning | fixed | 73b442b; confirm spoken state names (e.g. "Desconocido"). |
| IN-01 unreachable Loading-with-previous branch | info | accepted | User decision item 27 (ADR-171). |
| IN-02 dismissDiscard() never called | info | accepted | User decision item 32 (ADR-172). |
| IN-03 run() offers undo for unpushed entry | info | open | |
| IN-04 overrides kept until next gesture | info | open | |
| IN-05 onNoticeTimeout() has no id | info | open | |
| IN-06 pasted words glued on invalid tag | info | open | |
| IN-07 reduce motion read once | info | open | Phase 8 motion work may cover it. |
