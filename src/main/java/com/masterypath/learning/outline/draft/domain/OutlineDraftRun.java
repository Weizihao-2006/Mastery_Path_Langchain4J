package com.masterypath.learning.outline.draft.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Formula;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "outline_draft_run")
@Getter
@Setter
@NoArgsConstructor
public class OutlineDraftRun {

    @Id
    private String id;

    @Column(nullable = false)
    private String pathId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OutlineDraftStatus status;

    // 加载时从步骤表读取；本次事务追加步骤后同步内存中的下一序号。
    @Formula("(select count(*) from outline_draft_step s where s.run_id = {alias}.id)")
    private int stepCount;

    @Column(nullable = false)
    private int maxSteps;

    private String responsesJson;

    private String pendingQuestionsJson;

    private String planJson;

    private String revisionRequest;

    private String stopReason;

    @Column(nullable = false)
    private String createdAt;

    @Column(nullable = false)
    private String updatedAt;

    public static OutlineDraftRun create(String pathId, int maxSteps) {
        OutlineDraftRun run = new OutlineDraftRun();
        run.id = UUID.randomUUID().toString();
        run.pathId = pathId;
        run.status = OutlineDraftStatus.RUNNING;
        run.maxSteps = maxSteps;
        String now = Instant.now().toString();
        run.createdAt = now;
        run.updatedAt = now;
        return run;
    }
}
