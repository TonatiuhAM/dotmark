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
| WR-02 failed undo re-push without generation guard | warning | open | |
| WR-03 start()/refresh() race; start() re-runs on fold | warning | open | |
| WR-04 second tap on optimistic row → false discard banner | warning | open | |
| WR-05 DataStore corruption crashes every launch | warning | open | Also SECURITY.md §5.4. |
| WR-06 non-primary doc-id prefix mapping; switchFile stores unchecked path | warning | open | Needs a device check of `home:` ids. |
| WR-07 TalkBack custom actions on non-merged container | warning | open | Not yet confirmed with TalkBack. |
| WR-08 notices not announced; sheets don't hide background | warning | open | |
| WR-09 unlabeled Settings controls | warning | open | Overlaps user item 72; accessibility labels are not visual polish. |
| WR-10 task state exposed only via next action | warning | open | |
| IN-01 unreachable Loading-with-previous branch | info | accepted | User decision item 27 (ADR-171). |
| IN-02 dismissDiscard() never called | info | accepted | User decision item 32 (ADR-172). |
| IN-03 run() offers undo for unpushed entry | info | open | |
| IN-04 overrides kept until next gesture | info | open | |
| IN-05 onNoticeTimeout() has no id | info | open | |
| IN-06 pasted words glued on invalid tag | info | open | |
| IN-07 reduce motion read once | info | open | Phase 8 motion work may cover it. |
