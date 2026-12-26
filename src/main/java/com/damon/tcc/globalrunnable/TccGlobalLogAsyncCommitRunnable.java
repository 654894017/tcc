package com.damon.tcc.globalrunnable;

import com.damon.tcc.annotation.GlobalBizId;
import com.damon.tcc.config.TccCheckConfig;
import com.damon.tcc.exception.TccCommitException;
import com.damon.tcc.globallog.ITccGlobalLogService;
import com.damon.tcc.globallog.TccGlobalLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Consumer;

public class TccGlobalLogAsyncCommitRunnable<O extends GlobalBizId> implements Runnable {
    private final Logger log = LoggerFactory.getLogger(TccGlobalLogAsyncCommitRunnable.class);
    private final ITccGlobalLogService tccLogService;
    private final TccGlobalLog tccGlobalLog;
    private final String bizType;
    private final Consumer<O> commitPhaseConsumer;
    private final O object;
    private final TccCheckConfig checkConfig;

    public TccGlobalLogAsyncCommitRunnable(
            ITccGlobalLogService tccLogService,
            TccGlobalLog tccGlobalLog,
            String bizType,
            Consumer<O> commitPhaseConsumer,
            O object,
            TccCheckConfig checkConfig
    ) {
        this.tccLogService = tccLogService;
        this.tccGlobalLog = tccGlobalLog;
        this.bizType = bizType;
        this.commitPhaseConsumer = commitPhaseConsumer;
        this.object = object;
        this.checkConfig = checkConfig;
    }

    @Override
    public void run() {
        try {
            tccGlobalLog.commit();
            commitPhaseConsumer.accept(object);
            tccLogService.update(tccGlobalLog);
            log.info("Business Type: {}, Business ID: {}, Asynchronous commit successful", bizType, object.getBizId());
        } catch (Exception e) {
            log.error("Business Type: {}, Business ID: {}, Asynchronous commit failed", bizType, object.getBizId(), e);
            increaseCheckedTimes();
            throw new TccCommitException(e);
        }
    }

    private void increaseCheckedTimes() {
        try {
            TccGlobalLog globalLog = tccLogService.get(object.getBizId());
            if (globalLog != null) {
                globalLog.check(checkConfig);
                tccLogService.update(globalLog);
            }
        } catch (Exception exception) {
            log.error("Business Type: {}, Business ID: {}, Failed to update retry count for log", bizType, object.getBizId(), exception);
        }
    }
}
