package com.damon.tcc.branchhandler;

import com.damon.tcc.annotation.BranchBizId;
import com.damon.tcc.exception.TccCancelException;
import com.damon.tcc.branchlog.ITccBranchLogService;
import com.damon.tcc.branchlog.TccBranchLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Consumer;

public class TccBranchLogCancelHandler<P extends BranchBizId> {
    private final Logger log = LoggerFactory.getLogger(TccBranchLogCancelHandler.class);
    private final ITccBranchLogService tccBranchLogService;
    private final Consumer<P> cancelPhaseConsumer;
    private final String bizType;
    private final TccBranchLog tccBranchLog;

    public TccBranchLogCancelHandler(ITccBranchLogService tccBranchLogService, Consumer<P> cancelPhaseConsumer, String bizType, TccBranchLog tccBranchLog) {
        this.tccBranchLogService = tccBranchLogService;
        this.cancelPhaseConsumer = cancelPhaseConsumer;
        this.bizType = bizType;
        this.tccBranchLog = tccBranchLog;
    }

    public void execute(P parameter) {
        try {
            tccBranchLog.cancel();
            tccBranchLogService.update(tccBranchLog);
            cancelPhaseConsumer.accept(parameter);
        } catch (Exception e) {
            log.error("Branch-transaction Business Type: {}, Business ID: {}, Branch-Business ID: {}, cancel failed",
                    bizType, parameter.getBizId(), parameter.getBranchBizId(), e);
            throw new TccCancelException(e);
        }
    }
}
