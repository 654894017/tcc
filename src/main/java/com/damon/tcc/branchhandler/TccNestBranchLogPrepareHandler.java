package com.damon.tcc.branchhandler;

import com.damon.tcc.annotation.BranchBizId;
import com.damon.tcc.exception.TccPrepareException;
import com.damon.tcc.branchlog.ITccBranchLogService;
import com.damon.tcc.branchlog.TccBranchLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.BiFunction;

/**
 * 嵌套分支事务try阶段处理器
 *
 * @param <R>  try本地事务返回结果数据
 * @param <PD> try阶段处理结果数据
 * @param <P>  请求参数
 * @author xianpinglu
 */
public class TccNestBranchLogPrepareHandler<R, PD, P extends BranchBizId> {
    private final Logger log = LoggerFactory.getLogger(TccNestBranchLogPrepareHandler.class);
    private final ITccBranchLogService tccBranchLogService;
    private final BiFunction<P, PD, R> localTransactionFunction;
    private final String bizType;

    public TccNestBranchLogPrepareHandler(ITccBranchLogService tccBranchLogService, BiFunction<P, PD, R> localTransactionFunction, String bizType) {
        this.tccBranchLogService = tccBranchLogService;
        this.localTransactionFunction = localTransactionFunction;
        this.bizType = bizType;
    }

    public R execute(P parameter, PD pd) {
        TccBranchLog tccBranchLog = new TccBranchLog(parameter.getBizId(), parameter.getBranchBizId());
        try {
            tccBranchLogService.create(tccBranchLog);
            return localTransactionFunction.apply(parameter, pd);
        } catch (Exception e) {
            log.error("Branch-transaction Business Type: {}, Business ID: {}, Branch-Business ID: {}, try failed",
                    bizType, parameter.getBizId(), parameter.getBranchBizId(), e);
            throw new TccPrepareException(e);
        }
    }
}
