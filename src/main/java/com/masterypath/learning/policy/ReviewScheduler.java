package com.masterypath.learning.policy;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * 复习排期（纯函数）。
 *
 * <p>{@code intervalDays} 是"下一次复习间隔多少天"；{@code reviewDueAt} 是具体到期时间。
 * 当前规则只处理答对：首次间隔 1 天，之后沿用已有间隔；答错不改变排期。
 */
public final class ReviewScheduler {

    public static final int FIRST_INTERVAL_DAYS = 1;

    public record Schedule(int intervalDays, String reviewDueAt) {
    }

    private ReviewScheduler() {
    }

    public static Schedule afterCorrect(int currentIntervalDays, Instant now) {
        int interval = currentIntervalDays <= 0 ? FIRST_INTERVAL_DAYS : currentIntervalDays;
        return new Schedule(interval, now.plus(interval, ChronoUnit.DAYS).toString());
    }

    /** 到期判断与存储格式保持一致：ISO-8601 字符串可直接按字典序比较。 */
    public static boolean isDue(String reviewDueAt, Instant now) {
        return reviewDueAt != null && !reviewDueAt.isBlank()
                && reviewDueAt.compareTo(now.toString()) <= 0;
    }
}
