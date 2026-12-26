package com.damon.tcc.config;

import com.damon.tcc.branchlog.ITccBranchLogService;
import com.damon.tcc.branchlog.TccBranchLogService;
import com.damon.tcc.transaction.ILocalTransactionService;

import javax.sql.DataSource;

public class TccBranchNestConfig {
    private final ILocalTransactionService localTransactionService;
    private final ITccBranchLogService tccBranchLogService;
    private final String bizType;
    private final DataSource dataSource;

    public TccBranchNestConfig(String bizType, ILocalTransactionService localTransactionService, DataSource dataSource) {
        this.localTransactionService = localTransactionService;
        this.tccBranchLogService = new TccBranchLogService(dataSource, bizType);
        this.bizType = bizType;
        this.dataSource = dataSource;
    }

    public ILocalTransactionService getLocalTransactionService() {
        return localTransactionService;
    }

    public ITccBranchLogService getTccBranchLogService() {
        return tccBranchLogService;
    }

    public String getBizType() {
        return bizType;
    }

    public DataSource getDataSource() {
        return dataSource;
    }
}
