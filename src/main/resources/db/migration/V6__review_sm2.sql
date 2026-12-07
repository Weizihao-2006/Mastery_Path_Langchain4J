-- SM-2 复习调度：记录连续通过次数
ALTER TABLE knowledge_point
    ADD COLUMN repetitions INTEGER NOT NULL DEFAULT 0;

-- 旧数据没有连续次数，按已有间隔粗略回填
UPDATE knowledge_point
SET repetitions = CASE
    WHEN interval_days <= 0 THEN 0
    WHEN interval_days = 1 THEN 1
    ELSE 2
END;
