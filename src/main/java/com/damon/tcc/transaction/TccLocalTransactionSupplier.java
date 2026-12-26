package com.damon.tcc.transaction;

import com.damon.tcc.annotation.GlobalBizId;
import com.damon.tcc.globallog.ITccGlobalLogService;
import com.damon.tcc.globallog.TccGlobalLog;

import java.util.function.BiFunction;
import java.util.function.Supplier;

public class TccLocalTransactionSupplier<R, PD, O extends GlobalBizId> implements Supplier<R> {
    private final ITccGlobalLogService tccLogService;
    private final TccGlobalLog tccGlobalLog;
    private final BiFunction<O, PD, R> localTransactionPhaseFunction;
    private final O parameter;
    private final PD processData;

    public TccLocalTransactionSupplier(
            ITccGlobalLogService tccLogService,
            TccGlobalLog tccGlobalLog,
            BiFunction<O, PD, R> localTransactionPhaseFunction,
            O parameter,
            PD processData
    ) {
        this.tccGlobalLog = tccGlobalLog;
        this.tccLogService = tccLogService;
        this.localTransactionPhaseFunction = localTransactionPhaseFunction;
        this.parameter = parameter;
        this.processData = processData;
    }

    @Override
    public R get() {
        tccGlobalLog.commitLocal();
        tccLogService.update(tccGlobalLog);
        return localTransactionPhaseFunction.apply(parameter, processData);
    }
}
