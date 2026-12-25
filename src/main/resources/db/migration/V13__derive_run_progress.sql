-- 步数由步骤记录推导。旧库若因并发出现重复序号，按原序号和插入顺序修复，保留每一行。
WITH ordered AS (
    SELECT id, row_number() OVER (PARTITION BY run_id ORDER BY step_index, id) - 1 AS position
    FROM coach_step
)
UPDATE coach_step AS s SET step_index = ordered.position
FROM ordered WHERE ordered.id = s.id AND s.step_index <> ordered.position;

DROP INDEX ix_coach_step_run;
CREATE UNIQUE INDEX ux_coach_step_position ON coach_step(run_id, step_index);
ALTER TABLE coach_run DROP COLUMN step_count;

WITH ordered AS (
    SELECT id, row_number() OVER (PARTITION BY run_id ORDER BY step_index, id) - 1 AS position
    FROM outline_draft_step
)
UPDATE outline_draft_step AS s SET step_index = ordered.position
FROM ordered WHERE ordered.id = s.id AND s.step_index <> ordered.position;

DROP INDEX ix_outline_draft_step_run;
CREATE UNIQUE INDEX ux_outline_draft_step_position ON outline_draft_step(run_id, step_index);
ALTER TABLE outline_draft_run DROP COLUMN step_count;

-- 一个学习会话可以经历多次练习；恢复最新练习、查询历史题目都按 session_id 过滤。
CREATE INDEX ix_coach_run_session ON coach_run(session_id, created_at DESC, id DESC);
CREATE INDEX ix_question_session ON question(session_id, created_at);

-- 已有 UNIQUE(path_id, library_id) 覆盖 path_id 前缀查询。
DROP INDEX ix_path_library_path;

-- 是否掌握由 MasteryPolicy 根据 mastery 实时判断，避免同时写分数与标志位。
ALTER TABLE knowledge_point DROP COLUMN mastered;
