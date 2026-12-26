package com.damon.tcc.branchlog;


public class TccBranchLog {
    private Long id;
    private Long bizId;
    private Long branchBizId;
    private Integer status;
    private int version;
    private Long lastUpdateTime;
    private Long createTime;

    public TccBranchLog(Long bizId, Long branchBizId) {
        this.bizId = bizId;
        this.status = TccBranchLogStatusEnum.PREPARE.getStatus();
        this.version = 0;
        this.createTime = System.currentTimeMillis();
        this.lastUpdateTime = createTime;
        this.branchBizId = branchBizId;
    }

    public TccBranchLog() {
    }

    public void commit() {
        this.status = TccBranchLogStatusEnum.COMMITTED.getStatus();
        this.version = this.version + 1;
        this.lastUpdateTime = System.currentTimeMillis();
    }

    public void cancel() {
        this.status = TccBranchLogStatusEnum.CANCELED.getStatus();
        this.version = this.version + 1;
        this.lastUpdateTime = System.currentTimeMillis();
    }

    public Boolean isCreated() {
        return TccBranchLogStatusEnum.PREPARE.getStatus().equals(this.status);
    }

    public Boolean isCommited() {
        return TccBranchLogStatusEnum.COMMITTED.getStatus().equals(this.status);
    }

    public Boolean isCanceled() {
        return TccBranchLogStatusEnum.CANCELED.getStatus().equals(this.status);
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

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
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

    public Long getBranchBizId() {
        return branchBizId;
    }

    public void setBranchBizId(Long branchBizId) {
        this.branchBizId = branchBizId;
    }
}
