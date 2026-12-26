package com.damon.tcc.config;

/**
 * 全局事务日志的检查策略配置，控制「在途保护期」与「失败检查的指数退避」。
 * <p>
 * 1. 创建全局事务日志时，{@code execute_time} 初始化为
 * {@code create_time + checkIntervalSeconds * 1000}，即一段保护期。处于保护期内的
 * 日志不会被失败日志扫描选中，从而避免正常执行中的事务被误判为失败。
 * <p>
 * 2. 一次检查失败后，按失败次数递增退避：第 1 次失败后立即重试，第 n 次（n &gt;= 2）
 * 的延迟为 {@code min(checkIntervalSeconds * checkBackoffMultiplier^(n-2), checkBackoffMaxDelaySeconds)} 秒。
 * 当累计失败次数达到 {@code failedCheckTimes} 时，日志被标记为死亡日志（is_dead = 1），
 * 交由死信检查流程处理。
 * <p>
 * 所有参数均须为非空且大于 0，未提供时使用默认值。
 */
public class TccCheckConfig {
    /** 默认死亡判定阈值：5 次 */
    public static final int DEFAULT_FAILED_CHECK_TIMES = 5;
    /** 默认检查间隔基数：20 秒 */
    public static final int DEFAULT_CHECK_INTERVAL_SECONDS = 20;
    /** 默认退避倍数：2 倍 */
    public static final double DEFAULT_CHECK_BACKOFF_MULTIPLIER = 2.0;
    /** 默认退避上限：160 秒 */
    public static final int DEFAULT_CHECK_BACKOFF_MAX_DELAY_SECONDS = 160;

    /**
     * 死亡判定阈值：累计检查失败达到该次数后，将日志标记为死亡日志（is_dead = 1）。
     * 默认 5 次。
     */
    private final Integer failedCheckTimes;

    /**
     * 检查间隔基数，单位秒；同时用作两处时间基准：
     * 创建全局日志时的保护期长度，以及失败检查退避的初始延迟。
     * 默认 20 秒，应大于正常全局事务的最大执行耗时。
     */
    private final Integer checkIntervalSeconds;

    /**
     * 退避倍数：每次检查失败后，下一次延迟在前一次基础上乘以该倍数，
     * 呈指数增长。默认 2.0（即 20s、40s、80s、160s ...）。
     */
    private final Double checkBackoffMultiplier;

    /**
     * 退避上限，单位秒：限制指数退避的最大延迟，防止次数增多后延迟无限增大。
     * 默认 160 秒。
     */
    private final Integer checkBackoffMaxDelaySeconds;

    public TccCheckConfig() {
        this(DEFAULT_FAILED_CHECK_TIMES, DEFAULT_CHECK_INTERVAL_SECONDS,
                DEFAULT_CHECK_BACKOFF_MULTIPLIER, DEFAULT_CHECK_BACKOFF_MAX_DELAY_SECONDS);
    }

    public TccCheckConfig(Integer failedCheckTimes, Integer checkIntervalSeconds,
                          Double checkBackoffMultiplier, Integer checkBackoffMaxDelaySeconds) {
        requirePositive(failedCheckTimes, "failedCheckTimes");
        requirePositive(checkIntervalSeconds, "checkIntervalSeconds");
        requirePositive(checkBackoffMultiplier, "checkBackoffMultiplier");
        requirePositive(checkBackoffMaxDelaySeconds, "checkBackoffMaxDelaySeconds");
        this.failedCheckTimes = failedCheckTimes;
        this.checkIntervalSeconds = checkIntervalSeconds;
        this.checkBackoffMultiplier = checkBackoffMultiplier;
        this.checkBackoffMaxDelaySeconds = checkBackoffMaxDelaySeconds;
    }

    private void requirePositive(Integer value, String name) {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException(name + " must be positive");
        }
    }

    private void requirePositive(Double value, String name) {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException(name + " must be positive");
        }
    }

    public Integer getFailedCheckTimes() {
        return failedCheckTimes;
    }

    public Integer getCheckIntervalSeconds() {
        return checkIntervalSeconds;
    }

    public Double getCheckBackoffMultiplier() {
        return checkBackoffMultiplier;
    }

    public Integer getCheckBackoffMaxDelaySeconds() {
        return checkBackoffMaxDelaySeconds;
    }
}
