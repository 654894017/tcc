package com.damon.tcc.config;

import com.damon.tcc.globallog.ITccGlobalLogService;
import com.damon.tcc.globallog.TccGlobalLogService;
import com.damon.tcc.transaction.ILocalTransactionService;

import javax.sql.DataSource;

/**
 * 全局事务服务（TccGlobalService）的配置。
 * <p>
 * 用于指定业务类型、数据源、本地事务执行器，以及异步线程池、日志分片、失败日志分页
 * 与检查策略（{@link TccCheckConfig}）等运行参数。
 * <p>
 * 提供两个构造器：默认构造器使用下方 DEFAULT_* 常量与默认检查策略；
 * 自定义构造器可逐项指定全部参数。所有数值参数均须为非空且大于 0，
 * 对象参数（bizType、localTransactionService、dataSource、checkConfig）不可为空，
 * 否则抛出 {@link IllegalArgumentException}。
 */
public class TccGlobalConfig {
    /** 默认异步线程池核心线程数：16 */
    public static final int DEFAULT_ASYNC_THREAD_MIN_NUMBER = 16;
    /** 默认异步线程池最大线程数：32 */
    public static final int DEFAULT_ASYNC_THREAD_MAX_NUMBER = 32;
    /** 默认异步线程池队列容量：1024 */
    public static final int DEFAULT_ASYNC_QUEUE_SIZE = 1024;
    /** 默认失败日志分页大小：100 条/页 */
    public static final int DEFAULT_TCC_FAILED_LOG_PAGE_SIZE = 100;
    /** 默认分片长度：2 位（partition 尾号位数） */
    public static final int DEFAULT_PARTITION_LENGTH = 2;

    /** 本地事务执行器，负责将本地业务与全局事务日志纳入同一事务域 */
    private final ILocalTransactionService localTransactionService;
    /** 全局事务日志服务，内部根据 bizType 与数据源创建 */
    private final ITccGlobalLogService tccLogService;
    /** 业务类型，决定全局/分支日志表名后缀 */
    private final String bizType;
    /** 统一异步线程池核心线程数 */
    private final Integer asyncThreadMinNumber;
    /** 统一异步线程池最大线程数 */
    private final Integer asyncThreadMaxNumber;
    /** 统一异步线程池队列容量 */
    private final Integer asyncQueueSize;
    /** 失败/死信日志按 id 游标分批扫描时的每页大小 */
    private final Integer tccFailedLogPageSize;
    /** 全局事务日志所在数据源 */
    private final DataSource dataSource;
    /** 分片长度（partition 尾号位数），用于分片扫描日志 */
    private final Integer partitionLength;
    /** 检查策略：在途保护期、失败次数阈值与指数退避参数 */
    private final TccCheckConfig checkConfig;

    /**
     * 默认配置：异步线程池 16/32/1024，失败日志分页 100，分片长度 2，
     * 检查策略使用 {@link TccCheckConfig} 的默认值（5 次、20s、2 倍、上限 160s）。
     *
     * @param bizType                 业务类型，对应日志表名后缀（如 "order"）
     * @param localTransactionService 本地事务执行器
     * @param dataSource              全局事务日志数据源
     */
    public TccGlobalConfig(String bizType, ILocalTransactionService localTransactionService, DataSource dataSource) {
        this(bizType, localTransactionService, dataSource,
                DEFAULT_ASYNC_THREAD_MIN_NUMBER, DEFAULT_ASYNC_THREAD_MAX_NUMBER, DEFAULT_ASYNC_QUEUE_SIZE,
                DEFAULT_TCC_FAILED_LOG_PAGE_SIZE, DEFAULT_PARTITION_LENGTH,
                new TccCheckConfig());
    }

    /**
     * 自定义配置：逐项指定全局事务服务的全部运行参数。
     * <p>
     * 异步线程池为全局事务的异步提交、失败检查与死信检查共用的单一线程池；
     * 队列满时由提交线程自己执行任务（CallerRunsPolicy），起到背压作用。
     *
     * @param bizType                 业务类型，对应日志表名后缀（如 "order"）
     * @param localTransactionService 本地事务执行器，将本地业务与全局日志纳入同一事务域
     * @param dataSource              全局事务日志数据源
     * @param asyncThreadMinNumber     异步线程池核心线程数，须大于 0
     * @param asyncThreadMaxNumber     异步线程池最大线程数，须大于 0
     * @param asyncQueueSize           异步线程池队列容量，须大于 0
     * @param tccFailedLogPageSize     失败/死信日志分页查询大小，须大于 0
     * @param partitionLength          分片长度（partition 尾号位数），须大于 0
     * @param checkConfig              检查策略配置，不可为 null
     */
    public TccGlobalConfig(
            String bizType,
            ILocalTransactionService localTransactionService,
            DataSource dataSource,
            Integer asyncThreadMinNumber,
            Integer asyncThreadMaxNumber,
            Integer asyncQueueSize,
            Integer tccFailedLogPageSize,
            Integer partitionLength,
            TccCheckConfig checkConfig
    ) {
        validate(bizType, localTransactionService, dataSource,
                asyncThreadMinNumber, asyncThreadMaxNumber, asyncQueueSize,
                tccFailedLogPageSize, partitionLength, checkConfig);
        this.localTransactionService = localTransactionService;
        this.tccLogService = new TccGlobalLogService(dataSource, bizType, partitionLength);
        this.bizType = bizType;
        this.asyncThreadMinNumber = asyncThreadMinNumber;
        this.asyncThreadMaxNumber = asyncThreadMaxNumber;
        this.asyncQueueSize = asyncQueueSize;
        this.tccFailedLogPageSize = tccFailedLogPageSize;
        this.dataSource = dataSource;
        this.partitionLength = partitionLength;
        this.checkConfig = checkConfig;
    }
    
    private void validate(
            String bizType,
            ILocalTransactionService localTransactionService,
            DataSource dataSource,
            Integer asyncThreadMinNumber,
            Integer asyncThreadMaxNumber,
            Integer asyncQueueSize,
            Integer tccFailedLogPageSize,
            Integer partitionLength,
            TccCheckConfig checkConfig
    ) {
        if (bizType == null || bizType.isEmpty()) {
            throw new IllegalArgumentException("bizType must not be empty");
        }
        if (localTransactionService == null) {
            throw new IllegalArgumentException("localTransactionService must not be null");
        }
        if (dataSource == null) {
            throw new IllegalArgumentException("dataSource must not be null");
        }
        if (checkConfig == null) {
            throw new IllegalArgumentException("checkConfig must not be null");
        }
        requirePositive(asyncThreadMinNumber, "asyncThreadMinNumber");
        requirePositive(asyncThreadMaxNumber, "asyncThreadMaxNumber");
        requirePositive(asyncQueueSize, "asyncQueueSize");
        requirePositive(tccFailedLogPageSize, "tccFailedLogPageSize");
        requirePositive(partitionLength, "partitionLength");
    }

    /** 要求数值参数非空且大于 0 */
    private void requirePositive(Integer value, String name) {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException(name + " must be positive");
        }
    }

    /** 获取死亡判定阈值（委托自 {@link TccCheckConfig#getFailedCheckTimes()}） */
    public Integer getFailedCheckTimes() {
        return checkConfig.getFailedCheckTimes();
    }

    /** 获取失败/死信日志分页大小 */
    public Integer getTccFailedLogPageSize() {
        return tccFailedLogPageSize;
    }

    /** 获取本地事务执行器 */
    public ILocalTransactionService getLocalTransactionService() {
        return localTransactionService;
    }

    /** 获取全局事务日志服务 */
    public ITccGlobalLogService getTccLogService() {
        return tccLogService;
    }

    /** 获取业务类型 */
    public String getBizType() {
        return bizType;
    }

    /** 获取异步线程池核心线程数 */
    public Integer getAsyncThreadMinNumber() {
        return asyncThreadMinNumber;
    }

    /** 获取异步线程池最大线程数 */
    public Integer getAsyncThreadMaxNumber() {
        return asyncThreadMaxNumber;
    }

    /** 获取异步线程池队列容量 */
    public Integer getAsyncQueueSize() {
        return asyncQueueSize;
    }

    /** 获取数据源 */
    public DataSource getDataSource() {
        return dataSource;
    }

    /** 获取分片长度（partition 尾号位数） */
    public Integer getPartitionLength() {
        return partitionLength;
    }

    /** 获取检查策略配置 */
    public TccCheckConfig getCheckConfig() {
        return checkConfig;
    }
}
