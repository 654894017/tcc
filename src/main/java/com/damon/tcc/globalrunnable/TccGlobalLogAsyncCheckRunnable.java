package com.damon.tcc.globalrunnable;

import com.damon.tcc.annotation.GlobalBizId;
import com.damon.tcc.config.TccCheckConfig;
import com.damon.tcc.exception.BizIdInvalidException;
import com.damon.tcc.globallog.ITccGlobalLogService;
import com.damon.tcc.globallog.TccGlobalLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Consumer;
import java.util.function.Function;

public class TccGlobalLogAsyncCheckRunnable<O extends GlobalBizId> implements Runnable {
    private final Logger log = LoggerFactory.getLogger(TccGlobalLogAsyncCheckRunnable.class);
    private final ITccGlobalLogService tccLogService;
    private final String bizType;
    private final Consumer<O> commitPhaseConsumer;
    private final Consumer<O> cancelPhaseConsumer;
    private Function<Long, O> callbackParameterFunction;
    private TccGlobalLog tccGlobalLog;
    private O parameter;
    private final TccCheckConfig checkConfig;

    public TccGlobalLogAsyncCheckRunnable(
            ITccGlobalLogService tccLogService,
            String bizType,
            Consumer<O> commitPhaseConsumer,
            Consumer<O> cancelPhaseConsumer,
            O parameter,
            TccCheckConfig checkConfig
    ) {
        this.tccLogService = tccLogService;
        this.bizType = bizType;
        this.commitPhaseConsumer = commitPhaseConsumer;
        this.cancelPhaseConsumer = cancelPhaseConsumer;
        this.parameter = parameter;
        this.checkConfig = checkConfig;
    }

    public TccGlobalLogAsyncCheckRunnable(
            ITccGlobalLogService tccLogService, String bizType,
            Consumer<O> commitPhaseConsumer,
            Consumer<O> cancelPhaseConsumer,
            Function<Long, O> callbackParameterFunction,
            TccGlobalLog tccGlobalLog,
            TccCheckConfig checkConfig
    ) {
        this.callbackParameterFunction = callbackParameterFunction;
        this.tccLogService = tccLogService;
        this.bizType = bizType;
        this.commitPhaseConsumer = commitPhaseConsumer;
        this.cancelPhaseConsumer = cancelPhaseConsumer;
        this.tccGlobalLog = tccGlobalLog;
        this.checkConfig = checkConfig;
    }

    @Override
    public void run() {
        try {
            if (parameter == null) {
                parameter = callbackParameterFunction.apply(tccGlobalLog.getBizId());
                if (parameter == null) {
                    throw new BizIdInvalidException("Invalid Business ID: " + tccGlobalLog.getBizId());
                }
            }else{
                tccGlobalLog = tccLogService.get(parameter.getBizId());
                if (tccGlobalLog == null) {
                    throw new BizIdInvalidException("Invalid Business ID: " + parameter.getBizId());
                }
            }
            this.check(parameter, tccGlobalLog);
        } catch (Exception e) {
            handleException(e);
        }
    }

    protected void handleException(Exception e) {
        Long bizId = resolveBizId();
        try {
            log.error("Business Type: {}, Business ID: {}, Asynchronous check failed", bizType, bizId, e);
            if (bizId == null) {
                return;
            }
            TccGlobalLog globalLog = tccLogService.get(bizId);
            if (globalLog == null) {
                log.error("Business Type: {}, Business ID: {}, Invalid BizId", bizType, bizId);
                return;
            }
            globalLog.check(checkConfig);
            tccLogService.update(globalLog);
        } catch (Exception exception) {
            log.error("Business Type: {}, Business ID: {}, Failed to update retry count for log", bizType, bizId, exception);
        }
    }

    private Long resolveBizId() {
        if (parameter != null) {
            return parameter.getBizId();
        }
        return tccGlobalLog != null ? tccGlobalLog.getBizId() : null;
    }

    /**
     * 检查事务是否成功
     * <p>
     * 1.如果事务状态为：已完成本地事务，则执行commit行为
     * <p>
     * 2.如果事务状态为：创建事务状态，则执行cancel行为
     *
     * @param parameter
     */
    protected void check(O parameter, TccGlobalLog tccGlobalLog) {
        if (tccGlobalLog.isCommited() || tccGlobalLog.isRollbacked()) {
            log.warn("The corresponding TCC log has already been committed or rolled back. Skipping commit state check. Business Type: {}, Business ID: {}",
                    bizType, parameter.getBizId());
            return;
        }
        if (tccGlobalLog.isLocalCommited()) {
            tccGlobalLog.commit();
            commitPhaseConsumer.accept(parameter);
            tccLogService.update(tccGlobalLog);
            log.info("Business Type: {}, Business ID: {}, Asynchronous retry commit successful", bizType, parameter.getBizId());
        } else {
            tccGlobalLog.rollback();
            cancelPhaseConsumer.accept(parameter);
            tccLogService.update(tccGlobalLog);
            log.info("Business Type: {}, Business ID: {}, Asynchronous retry cancel successful", bizType, parameter.getBizId());
        }
    }
}
