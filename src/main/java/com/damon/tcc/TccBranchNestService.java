package com.damon.tcc;

import com.damon.tcc.annotation.BranchBizId;
import com.damon.tcc.config.TccBranchNestConfig;
import com.damon.tcc.exception.BizIdInvalidException;
import com.damon.tcc.exception.TccCancelException;
import com.damon.tcc.exception.TccCommitException;
import com.damon.tcc.exception.TccPrepareException;
import com.damon.tcc.branchhandler.TccNestBranchLogPrepareHandler;
import com.damon.tcc.branchhandler.TccBranchLogCancelHandler;
import com.damon.tcc.branchhandler.TccBranchLogCommitHandler;
import com.damon.tcc.branchlog.ITccBranchLogService;
import com.damon.tcc.branchlog.TccBranchLog;
import com.damon.tcc.transaction.ILocalTransactionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * tcc嵌套分支事务服务，如果存在分支事务嵌套的场景使用该类
 *
 * @param <R>
 * @param <P>
 */
public abstract class TccBranchNestService<R, P extends BranchBizId> {
    private final Logger log = LoggerFactory.getLogger(TccBranchNestService.class);
    private final String bizType;
    private final ITccBranchLogService tccBranchLogService;
    private final ILocalTransactionService localTransactionService;

    public TccBranchNestService(TccBranchNestConfig config) {
        this.tccBranchLogService = config.getTccBranchLogService();
        this.localTransactionService = config.getLocalTransactionService();
        this.bizType = config.getBizType();
    }

    /**
     * @param parameter
     * @param prepare
     * @param executeLocalTransactionFunction
     * @param <PD>
     * @return
     */
    protected <PD> R prepare(P parameter, Function<P, PD> prepare, BiFunction<P, PD, R> executeLocalTransactionFunction) {
        validateParameter(parameter);
        try {
            PD pd = prepare.apply(parameter);
            R result = localTransactionService.execute(() ->
                    new TccNestBranchLogPrepareHandler<>(tccBranchLogService, executeLocalTransactionFunction, bizType).execute(parameter, pd)
            );
            log.info("Branch-transaction Business Type: {}, Business ID: {}, try succeeded", bizType, parameter.getBizId());
            return result;
        } catch (Exception e) {
            log.error("Branch-transaction Business Type: {}, Business ID: {}, try failed", bizType, parameter.getBizId(), e);
            throw new TccPrepareException(e);
        }
    }

    /**
     * @param parameter
     * @param commitConsumer                  调用外部服务先执行commit动作
     * @param executeLocalTransactionConsumer 外部服务调用成功后需要执行本地事务
     */
    protected void commit(P parameter, Consumer<P> commitConsumer, Consumer<P> executeLocalTransactionConsumer) {
        validateParameter(parameter);
        try {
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
            commitConsumer.accept(parameter);
            localTransactionService.execute(() -> {
                new TccBranchLogCommitHandler<>(tccBranchLogService, executeLocalTransactionConsumer, bizType, tccBranchLog).execute(parameter);
                return null;
            });
            log.info("Branch-transaction Business Type: {}, Business ID: {}, asynchronous commit succeeded", bizType, parameter.getBizId());
        } catch (Exception e) {
            log.error("Branch-transaction Business Type: {}, Business ID: {}, commit failed", bizType, parameter.getBizId(), e);
            throw new TccCommitException(e);
        }
    }

    /**
     * @param parameter
     * @param cancel                          调用外部服务先执行cancel动作
     * @param executeLocalTransactionConsumer 外部服务调用成功后需要执行本地事务
     */
    protected void cancel(P parameter, Consumer<P> cancel, Consumer<P> executeLocalTransactionConsumer) {
        validateParameter(parameter);
        try {
            TccBranchLog tccBranchLog = tccBranchLogService.get(parameter.getBizId(), parameter.getBranchBizId());
            if (tccBranchLog == null) {
                cancel.accept(parameter);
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
            cancel.accept(parameter);
            localTransactionService.execute(() -> {
                new TccBranchLogCancelHandler<>(tccBranchLogService, executeLocalTransactionConsumer, bizType, tccBranchLog).execute(parameter);
                return null;
            });
            log.info("Branch-transaction Business Type: {}, Business ID: {}, asynchronous cancel succeeded", bizType, parameter.getBizId());
        } catch (Exception e) {
            log.error("Branch-transaction Business Type: {}, Business ID: {}, cancel failed", bizType, parameter.getBizId(), e);
            throw new TccCancelException(e);
        }
    }

    private void validateParameter(P parameter) {
        if (parameter == null || parameter.getBizId() == null || parameter.getBranchBizId() == null) {
            throw new BizIdInvalidException("Business ID and Branch-Business ID must not be null, Business Type: " + bizType);
        }
    }

}
