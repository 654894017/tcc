package com.damon.tcc.branchhandler;

import com.damon.tcc.annotation.BranchBizId;
import com.damon.tcc.exception.TccCommitException;
import com.damon.tcc.branchlog.ITccBranchLogService;
import com.damon.tcc.branchlog.TccBranchLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Consumer;

public class TccBranchLogCommitHandler<P extends BranchBizId> {
    private final Logger log = LoggerFactory.getLogger(TccBranchLogCommitHandler.class);
    private final ITccBranchLogService tccBranchLogService;
    private final Consumer<P> commitPhaseConsumer;
    private final String bizType;
    private final TccBranchLog tccBranchLog;

    public TccBranchLogCommitHandler(ITccBranchLogService tccBranchLogService, Consumer<P> commitPhaseConsumer, String bizType, TccBranchLog tccBranchLog) {
        this.tccBranchLogService = tccBranchLogService;
        this.commitPhaseConsumer = commitPhaseConsumer;
        this.bizType = bizType;
        this.tccBranchLog = tccBranchLog;
    }

    public void execute(P parameter) {
        try {
            tccBranchLog.commit();
            tccBranchLogService.update(tccBranchLog);
            commitPhaseConsumer.accept(parameter);
        } catch (Exception e) {
            log.error("Branch-transaction Business Type: {}, Business ID: {}, Branch-Business ID: {}, commit failed",
                    bizType, parameter.getBizId(), parameter.getBranchBizId(), e);
            throw new TccCommitException(e);
        }
    }
}
