package com.masterypath.learning.entity;

import com.masterypath.learning.policy.MasteryPolicy;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "knowledge_point")
@Getter
@Setter
@NoArgsConstructor
public class KnowledgePoint {

    @Id
    private String id;

    @Column(nullable = false)
    private String moduleId;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private double mastery;

    private String reviewDueAt;

    @Column(nullable = false)
    private double easeFactor = 2.5;

    @Column(nullable = false)
    private int intervalDays;

    @Column(nullable = false)
    private int repetitions;

    @Column(nullable = false)
    private String createdAt;

    @Column(nullable = false)
    private String updatedAt;

    public boolean isMastered() {
        return MasteryPolicy.isMastered(mastery);
    }

    /** 历史数据中未掌握的知识点也可能带有排期。 */
    public String getReviewDueAt() {
        return isMastered() ? reviewDueAt : null;
    }

    public static KnowledgePoint create(String moduleId, String title, String type) {
        KnowledgePoint point = new KnowledgePoint();
        point.id = UUID.randomUUID().toString();
        point.moduleId = moduleId;
        point.title = title;
        point.type = type;
        String now = Instant.now().toString();
        point.createdAt = now;
        point.updatedAt = now;
        return point;
    }
}
