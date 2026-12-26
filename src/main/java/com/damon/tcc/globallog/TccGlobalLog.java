package com.damon.tcc.globallog;

import com.damon.tcc.config.TccCheckConfig;

public class TccGlobalLog {
    public static final int NOT_DEAD = 0;
    public static final int DEAD = 1;

    private Long id;
    private Long bizId;
    private Integer status;
    private int version;
    private int checkedTimes;
    private Long lastUpdateTime;
    private Long createTime;
    private String partition;
    private Integer isDead;
    private Long executeTime;

    public TccGlobalLog(Long bizId) {
        this(bizId, new TccCheckConfig());
    }

    /**
     * @param checkConfig 检查策略，其 checkIntervalSeconds 在创建时作为保护期，
     *                    使在途事务在保护期内不会被失败日志扫描命中
     */
    public TccGlobalLog(Long bizId, TccCheckConfig checkConfig) {
        Long createTime = System.currentTimeMillis();
        this.checkedTimes = 0;
        this.version = 0;
        this.status = TccGlobalLogStatusEnum.CREATED.getStatus();
        this.createTime = createTime;
        this.lastUpdateTime = createTime;
        this.bizId = bizId;
        this.isDead = NOT_DEAD;
        this.executeTime = createTime + checkConfig.getCheckIntervalSeconds() * 1000L;
    }

    public TccGlobalLog() {
    }

    public void rollback() {
        this.version = this.version + 1;
        this.status = TccGlobalLogStatusEnum.ROOBACKED.getStatus();
        this.lastUpdateTime = System.currentTimeMillis();
        this.isDead = NOT_DEAD;
    }

    public void commit() {
        this.version = this.version + 1;
        this.status = TccGlobalLogStatusEnum.COMMITED.getStatus();
        this.lastUpdateTime = System.currentTimeMillis();
        this.isDead = NOT_DEAD;

    }

    public void commitLocal() {
        this.version = this.version + 1;
        this.status = TccGlobalLogStatusEnum.LOCAL_COMMITED.getStatus();
        this.lastUpdateTime = System.currentTimeMillis();
    }

    /**
     * 记录一次检查失败：递增失败次数，并按指数退避计算下一次检查的执行时间
     * （第 1 次立即执行，之后按 checkIntervalSeconds * multiplier^(n-2) 秒递增，
     * 不超过 checkBackoffMaxDelaySeconds 秒）；当累计失败次数达到阈值时标记为死亡日志。
     *
     * @param checkConfig 检查策略配置
     */
    public void check(TccCheckConfig checkConfig) {
        this.version = this.version + 1;
        this.checkedTimes = this.checkedTimes + 1;
        this.lastUpdateTime = System.currentTimeMillis();
        this.executeTime = this.lastUpdateTime + backoffMillis(this.checkedTimes, checkConfig);
        if (this.checkedTimes >= checkConfig.getFailedCheckTimes()) {
            this.isDead = DEAD;
        }
    }

    private long backoffMillis(int checkedTimes, TccCheckConfig checkConfig) {
        if (checkedTimes <= 1) {
            return 0L;
        }
        int exponent = Math.min(checkedTimes - 2, 30);
        double backoffSeconds = checkConfig.getCheckIntervalSeconds()
                * Math.pow(checkConfig.getCheckBackoffMultiplier(), exponent);
        long delaySeconds = (long) Math.min(backoffSeconds, checkConfig.getCheckBackoffMaxDelaySeconds());
        return delaySeconds * 1000L;
    }

    public boolean isDead() {
        return DEAD == (this.isDead == null ? NOT_DEAD : this.isDead);
    }

    public boolean isCreated() {
        return this.status.equals(TccGlobalLogStatusEnum.CREATED.getStatus());
    }

    public boolean isCommited() {
        return this.status.equals(TccGlobalLogStatusEnum.COMMITED.getStatus());
    }

    public boolean isLocalCommited() {
        return this.status.equals(TccGlobalLogStatusEnum.LOCAL_COMMITED.getStatus());
    }

    public boolean isRollbacked() {
        return this.status.equals(TccGlobalLogStatusEnum.ROOBACKED.getStatus());
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getBizId() {
        return bizId;
    }

    public void setBizId(Long bizId) {
        this.bizId = bizId;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    public int getCheckedTimes() {
        return checkedTimes;
    }

    public void setCheckedTimes(int checkedTimes) {
        this.checkedTimes = checkedTimes;
    }

    public Long getLastUpdateTime() {
        return lastUpdateTime;
    }

    public void setLastUpdateTime(Long lastUpdateTime) {
        this.lastUpdateTime = lastUpdateTime;
    }

    public Long getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Long createTime) {
        this.createTime = createTime;
    }

    public String getPartition() {
        return partition;
    }

    public void setPartition(String partition) {
        this.partition = partition;
    }

    public Integer getIsDead() {
        return isDead;
    }

    public void setIsDead(Integer isDead) {
        this.isDead = isDead;
    }

    public Long getExecuteTime() {
        return executeTime;
    }

    public void setExecuteTime(Long executeTime) {
        this.executeTime = executeTime;
    }

    @Override
    public String toString() {
        return "TccLog{" +
                "id=" + id +
                ", bizId=" + bizId +
                ", status=" + status +
                ", version=" + version +
                ", checkedTimes=" + checkedTimes +
                ", isDead=" + isDead +
                ", executeTime=" + executeTime +
                ", lastUpdateTime=" + lastUpdateTime +
                ", createTime=" + createTime +
                '}';
    }

}
