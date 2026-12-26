package com.damon.tcc.branchlog;

public interface ITccBranchLogService {

    void create(TccBranchLog tccLog);

    void update(TccBranchLog tccBranchLog);

    TccBranchLog get(Long bizId, Long branchBizId);

}
