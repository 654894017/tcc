package com.damon.tcc;

import com.damon.tcc.annotation.BranchBizId;
import com.damon.tcc.config.TccBranchConfig;
import com.damon.tcc.exception.BizIdInvalidException;
import com.damon.tcc.branchhandler.TccBranchLogCancelHandler;
import com.damon.tcc.branchhandler.TccBranchLogCommitHandler;
import com.damon.tcc.branchhandler.TccBranchLogPrepareHandler;
import com.damon.tcc.branchlog.ITccBranchLogService;
import com.damon.tcc.branchlog.TccBranchLog;
import com.damon.tcc.transaction.ILocalTransactionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Consumer;
import java.util.function.Function;

/**
 * tcc分支事务服务
 *
 * @param <R>
 * @param <P>
 */
public abstract class TccBranchService<R, P extends BranchBizId> {
    private final Logger log = LoggerFactory.getLogger(TccBranchService.class);
    private final String bizType;
    private final ITccBranchLogService tccBranchLogService;
    private final ILocalTransactionService localTransactionService;

    protected TccBranchService(TccBranchConfig tccBranchConfig) {
        this.tccBranchLogService = tccBranchConfig.getTccBranchLogService();
        this.localTransactionService = tccBranchConfig.getLocalTransactionService();
        this.bizType = tccBranchConfig.getBizType();
    }

    /**
     * try执行业务，进行资源预留
     *
     * @param parameter
     * @param prepare
     * @return
     */
    protected R prepare(P parameter, Function<P, R> prepare) {
        validateParameter(parameter);
        R result = localTransactionService.execute(() ->
                new TccBranchLogPrepareHandler<>(tccBranchLogService, prepare::apply, bizType).execute(parameter)
        );
        log.info("Branch-transaction Business Type: {}, Business ID: {}, prepare succeeded", bizType, parameter.getBizId());
        return result;
    }

    /**
     * commit预留的资源
     *
     * @param parameter
     * @param commit
     */
    protected void commit(P parameter, Consumer<P> commit) {
        validateParameter(parameter);
        TccBranchLog tccBranchLog = tccBranchLogService.get(parameter.getBizId(), parameter.getBranchBizId());
        if (tccBranchLog == null) {
            log.warn("Cannot find the corresponding business type: {}, Business ID: {}, associated branch-transaction log, commit operation cannot be performed",
                    bizType, parameter.getBizId());
            return;
        }
        if (tccBranchLog.isCommited() || tccBranchLog.isCanceled()) {
            log.info("Business Type: {}, Business ID: {}, the associated branch-transaction log has already completed Commit or Cancel processing, skipping Commit operation",
                    bizType, parameter.getBizId());
            return;
        }
        localTransactionService.execute(() -> {
            new TccBranchLogCommitHandler<>(tccBranchLogService, commit::accept, bizType, tccBranchLog).execute(parameter);
            return null;
        });
        log.info("Branch-transaction Business Type: {}, Business ID: {}, commit succeeded", bizType, parameter.getBizId());
    }

    /**
     * cancel预留的资源
     *
     * @param parameter
     * @param cancel
     */
    protected void cancel(P parameter, Consumer<P> cancel) {
        validateParameter(parameter);
        TccBranchLog tccBranchLog = tccBranchLogService.get(parameter.getBizId(), parameter.getBranchBizId());
        if (tccBranchLog == null) {
            TccBranchLog branchLog = new TccBranchLog(parameter.getBizId(), parameter.getBranchBizId());
            branchLog.cancel();
            tccBranchLogService.create(branchLog);
            log.warn("Cannot find the corresponding business type: {}, Business ID: {}, associated branch-transaction log, cancel operation cannot be performed",
                    bizType, parameter.getBizId());
            return;
        }
        if (tccBranchLog.isCommited() || tccBranchLog.isCanceled()) {
            log.info("Business Type: {}, Business ID: {}, the associated branch-transaction log has already completed Commit or Cancel processing, skipping Cancel operation",
                    bizType, parameter.getBizId());
            return;
        }
        localTransactionService.execute(() -> {
            new TccBranchLogCancelHandler<>(tccBranchLogService, cancel::accept, bizType, tccBranchLog).execute(parameter);
            return null;
        });
        log.info("Branch-transaction Business Type: {}, Business ID: {}, asynchronous cancel succeeded", bizType, parameter.getBizId());
    }

    private void validateParameter(P parameter) {
        if (parameter == null || parameter.getBizId() == null || parameter.getBranchBizId() == null) {
            throw new BizIdInvalidException("Business ID and Branch-Business ID must not be null, Business Type: " + bizType);
        }
    }

}
