package com.damon.tcc.config;

import com.damon.tcc.branchlog.ITccBranchLogService;
import com.damon.tcc.branchlog.TccBranchLogService;
import com.damon.tcc.transaction.ILocalTransactionService;

import javax.sql.DataSource;

public class TccBranchConfig {

    private final DataSource dataSource;
    private ITccBranchLogService tccBranchLogService;
    private ILocalTransactionService localTransactionService;
    private String bizType;

    public TccBranchConfig(String bizType, ILocalTransactionService localTransactionService, DataSource dataSource) {
        this.tccBranchLogService = new TccBranchLogService(dataSource, bizType);
        this.localTransactionService = localTransactionService;
        this.bizType = bizType;
        this.dataSource = dataSource;
    }

    public ITccBranchLogService getTccBranchLogService() {
        return tccBranchLogService;
    }

    public void setTccBranchLogService(ITccBranchLogService tccBranchLogService) {
        this.tccBranchLogService = tccBranchLogService;
    }

    public ILocalTransactionService getLocalTransactionService() {
        return localTransactionService;
    }

    public void setLocalTransactionService(ILocalTransactionService localTransactionService) {
        this.localTransactionService = localTransactionService;
    }

    public String getBizType() {
        return bizType;
    }

    public void setBizType(String bizType) {
        this.bizType = bizType;
    }

    public DataSource getDataSource() {
        return dataSource;
    }
}
