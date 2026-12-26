package com.damon.tcc.branchhandler;

import com.damon.tcc.annotation.BranchBizId;
import com.damon.tcc.exception.TccPrepareException;
import com.damon.tcc.branchlog.ITccBranchLogService;
import com.damon.tcc.branchlog.TccBranchLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Function;

public class TccBranchLogPrepareHandler<R, P extends BranchBizId> {
    private final Logger log = LoggerFactory.getLogger(TccBranchLogPrepareHandler.class);
    private final ITccBranchLogService tccBranchLogService;
    private final Function<P, R> tryPhaseFunction;
    private final String bizType;

    public TccBranchLogPrepareHandler(ITccBranchLogService tccBranchLogService, Function<P, R> tryPhaseFunction, String bizType) {
        this.tccBranchLogService = tccBranchLogService;
        this.tryPhaseFunction = tryPhaseFunction;
        this.bizType = bizType;
    }

    public R execute(P parameter) {
        TccBranchLog tccBranchLog = new TccBranchLog(parameter.getBizId(), parameter.getBranchBizId());
        try {
            tccBranchLogService.create(tccBranchLog);
            return tryPhaseFunction.apply(parameter);
        } catch (Exception e) {
            log.error("Branch-transaction Business Type: {}, Business ID: {}, Branch-Business ID: {}, try failed",
                    bizType, parameter.getBizId(), parameter.getBranchBizId(), e);
            throw new TccPrepareException(e);
        }
    }
}
