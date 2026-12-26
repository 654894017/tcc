package com.damon.tcc;

import cn.hutool.core.thread.NamedThreadFactory;
import com.damon.tcc.annotation.GlobalBizId;
import com.damon.tcc.config.TccGlobalConfig;
import com.damon.tcc.exception.BizIdInvalidException;
import com.damon.tcc.exception.TccLocalTransactionException;
import com.damon.tcc.exception.TccPrepareException;
import com.damon.tcc.globallog.ITccGlobalLogService;
import com.damon.tcc.globallog.TccGlobalLog;
import com.damon.tcc.globalrunnable.TccGlobalLogAsyncCheckRunnable;
import com.damon.tcc.globalrunnable.TccGlobalLogAsyncCommitRunnable;
import com.damon.tcc.transaction.ILocalTransactionService;
import com.damon.tcc.transaction.TccLocalTransactionSupplier;
import com.damon.tcc.utils.ShardTailNumber;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;


public abstract class TccGlobalService<R, D, C extends GlobalBizId> {
    private final Logger log = LoggerFactory.getLogger(TccGlobalService.class);
    private final ExecutorService asyncExecutorService;
    private final ITccGlobalLogService tccLogService;
    private final ILocalTransactionService localTransactionService;
    private final String bizType;
    private final TccGlobalConfig tccGlobalConfig;

    public TccGlobalService(TccGlobalConfig config) {
        this.tccLogService = config.getTccLogService();
        this.bizType = config.getBizType();
        this.localTransactionService = config.getLocalTransactionService();
        this.asyncExecutorService = new ThreadPoolExecutor(
                config.getAsyncThreadMinNumber(),
                config.getAsyncThreadMaxNumber(),
                120L, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(config.getAsyncQueueSize()),
                new NamedThreadFactory(config.getBizType() + "-tcc-async-pool-", false),
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
        this.tccGlobalConfig = config;
    }

    protected TccFailedLogIterator queryFailedLogs(String partition) {
        int pageSize = tccGlobalConfig.getTccFailedLogPageSize();
        return new TccFailedLogIterator(pageSize, lastId ->
                tccLogService.queryFailedLogsById(partition, pageSize, lastId)
        );
    }

    protected TccFailedLogIterator queryDeadLogs(String partition) {
        int pageSize = tccGlobalConfig.getTccFailedLogPageSize();
        return new TccFailedLogIterator(pageSize, lastId ->
                tccLogService.queryDeadLogsById(partition, pageSize, lastId)
        );
    }

    private void executeLogCheck(Integer shardTotal, Integer shardIndex, Function<String, TccFailedLogIterator> queryFunc) {
        List<String> tailNumbers = new ShardTailNumber(shardTotal, shardIndex, tccGlobalConfig.getPartitionLength()).generateTailNumbers();
        tailNumbers.forEach(tailNumber -> {
            TccFailedLogIterator iterator = queryFunc.apply(tailNumber);
            check(iterator);
        });
    }

    protected void executeDeadLogCheck() {
        this.executeDeadLogCheck(1, 0);
    }

    /**
     * 执行一次死信日志检查
     */
    protected void executeDeadLogCheck(Integer shardTotal, Integer shardIndex) {
        executeLogCheck(shardTotal, shardIndex, this::queryDeadLogs);
    }

    protected void executeFailedLogCheck() {
        this.executeFailedLogCheck(1, 0);
    }

    /**
     * 执行事务状态检查，供上游业务系统调用
     */
    protected void executeFailedLogCheck(Integer shardTotal, Integer shardIndex) {
        executeLogCheck(shardTotal, shardIndex, this::queryFailedLogs);
    }

    protected void check(TccFailedLogIterator iterator) {
        while (iterator.hasNext()) {
            List<TccGlobalLog> tccGlobalLogs = iterator.next();
            tccGlobalLogs.forEach(tccLog -> {
                asyncExecutorService.execute(
                        new TccGlobalLogAsyncCheckRunnable<>(
                                tccLogService,
                                bizType,
                                this::commit,
                                this::cancel,
                                this::callbackParameter,
                                tccLog,
                                tccGlobalConfig.getCheckConfig()
                        )
                );
            });
        }
    }

    /**
     * 执行业务
     * <p>
     * 该方法不会抛出TccCommitException和TccCancelException, 因为commit和cancel方法都是异步执行.
     *
     * @param parameter
     * @return
     * @throws TccPrepareException
     * @throws TccLocalTransactionException
     */
    protected R process(C parameter) throws TccPrepareException, TccLocalTransactionException {
        if (parameter == null || parameter.getBizId() == null) {
            throw new BizIdInvalidException("Business ID must not be null, Business Type: " + bizType);
        }
        TccGlobalLog tccGlobalLog = createTccGlobalLog(parameter);
        log.info("Business Type: {}, Business ID: {}, Transaction log created successfully", bizType, parameter.getBizId());
        D processData = this.executePrepare(parameter);
        log.info("Business Type: {}, Business ID: {}, Pre-execution successful", bizType, parameter.getBizId());
        R result = this.executeLocalTransaction(parameter, tccGlobalLog, processData);
        log.info("Business Type: {}, Business ID: {}, Local transaction successful", bizType, parameter.getBizId());
        this.executeCommit(parameter, tccGlobalLog);
        return result;
    }

    private TccGlobalLog createTccGlobalLog(C parameter) {
        TccGlobalLog tccGlobalLog = new TccGlobalLog(parameter.getBizId(), tccGlobalConfig.getCheckConfig());
        tccLogService.create(tccGlobalLog);
        return tccGlobalLog;
    }

    private D executePrepare(C parameter) {
        try {
            return prepare(parameter);
        } catch (Exception exception) {
            log.error("Business Type: {}, Business ID: {}, Pre-execution failed", bizType, parameter.getBizId(), exception);
            asyncExecutorService.execute(
                    new TccGlobalLogAsyncCheckRunnable<>(
                            tccLogService,
                            bizType,
                            this::commit,
                            this::cancel,
                            parameter,
                            tccGlobalConfig.getCheckConfig()
                    )
            );
            throw new TccPrepareException(exception);
        }
    }

    private void executeCommit(C parameter, TccGlobalLog tccGlobalLog) {
        asyncExecutorService.execute(
                new TccGlobalLogAsyncCommitRunnable<>(
                        tccLogService,
                        tccGlobalLog,
                        bizType,
                        this::commit,
                        parameter,
                        tccGlobalConfig.getCheckConfig()
                )
        );
    }

    private R executeLocalTransaction(C parameter, TccGlobalLog tccGlobalLog, D processData) {
        try {
            return localTransactionService.execute(
                    new TccLocalTransactionSupplier<>(
                            tccLogService,
                            tccGlobalLog,
                            this::executeLocalTransaction,
                            parameter,
                            processData
                    )
            );
        } catch (Exception exception) {
            log.error("Business Type: {}, Business ID: {}, Local transaction execution failed", bizType, parameter.getBizId(), exception);
            asyncExecutorService.execute(
                    new TccGlobalLogAsyncCheckRunnable<>(
                            tccLogService,
                            bizType,
                            this::commit,
                            this::cancel,
                            parameter,
                            tccGlobalConfig.getCheckConfig()
                    )
            );
            throw new TccLocalTransactionException(exception);
        }
    }

    /**
     * 检查tcc日志是否失败时，需要回调获取业务id对应的实体对象入参
     *
     * @param bizId 实体对象id（业务id）
     * @return
     */
    protected abstract C callbackParameter(Long bizId);

    /**
     * 业务逻辑错误，建议通过返回自定义异常 BusinessException,
     * <p>
     * 服务调用者可以比较好的应对较复杂的业务逻辑
     *
     * @param object
     * @return 返回的结果作为本地事务方法的入参(prepareExecuteResult)
     */
    protected abstract D prepare(C object);

    /**
     * 执行本地事务方法和tcc事务日志在一个事务域内处理
     *
     * @param object
     * @param prepareExecuteResult prepare 方法返回的结果
     * @return
     */
    protected abstract R executeLocalTransaction(C object, D prepareExecuteResult);

    protected abstract void commit(C object);

    protected abstract void cancel(C object);

}
