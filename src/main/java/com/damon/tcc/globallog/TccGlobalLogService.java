package com.damon.tcc.globallog;

import com.damon.tcc.exception.BizIdConflictException;
import com.damon.tcc.exception.OptimisticLockException;
import com.damon.tcc.utils.RandomNumber;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.util.List;

public class TccGlobalLogService implements ITccGlobalLogService {
    private final String INSETR_TCC_LOG = "insert into tcc_global_log_%s (biz_id, status, is_dead, `partition`, checked_times, execute_time, create_time, last_update_time, version) values(?, ?, ?, ?, ?, ?, ?, ?, ?)";
    private final String UPDATE_TCC_LOG = "update tcc_global_log_%s set version = ? , status = ?, last_update_time = ?, checked_times = ?, is_dead = ?, execute_time = ? where biz_id = ? and version = ?";
    private final String GET_TCC_LOG = "select * from tcc_global_log_%s where biz_id = ? ";
    private final String QUERY_FAILED_TCC_LOG_BY_ID = "select * from tcc_global_log_%s where status in (1,3) and is_dead = 0 and `partition` = ? and id > ? and execute_time <= ?  order by id asc limit ?";
    private final String QUERY_DEAD_TCC_LOG_BY_ID = "select * from tcc_global_log_%s where status in (1,3) and is_dead = 1 and `partition` = ? and id > ? and execute_time <= ? order by id asc limit ?";
    private final String bizType;
    private final JdbcTemplate jdbcTemplate;
    private final RandomNumber randomNumber;

    public TccGlobalLogService(DataSource dataSource, String bizType, Integer randomLength) {
        this.jdbcTemplate = new JdbcTemplate(dataSource);
        this.bizType = bizType;
        this.randomNumber = new RandomNumber(randomLength);
    }

    @Override
    public void create(TccGlobalLog tccGlobalLog) {
        try {
            jdbcTemplate.update(
                    String.format(INSETR_TCC_LOG, bizType),
                    tccGlobalLog.getBizId(),
                    tccGlobalLog.getStatus(),
                    tccGlobalLog.getIsDead(),
                    randomNumber.generate(),
                    tccGlobalLog.getCheckedTimes(),
                    tccGlobalLog.getExecuteTime(),
                    tccGlobalLog.getCreateTime(),
                    tccGlobalLog.getLastUpdateTime(),
                    tccGlobalLog.getVersion()
            );
        } catch (DuplicateKeyException e) {
            throw new BizIdConflictException(e);
        }
    }

    @Override
    public void update(TccGlobalLog tccGlobalLog) {
        int i = jdbcTemplate.update(
                String.format(UPDATE_TCC_LOG, bizType),
                tccGlobalLog.getVersion(),
                tccGlobalLog.getStatus(),
                tccGlobalLog.getLastUpdateTime(),
                tccGlobalLog.getCheckedTimes(),
                tccGlobalLog.getIsDead(),
                tccGlobalLog.getExecuteTime(),
                tccGlobalLog.getBizId(),
                tccGlobalLog.getVersion() - 1
        );
        if (i != 1) {
            throw new OptimisticLockException("update tcc main_log failed, log info : " + tccGlobalLog);
        }
    }

    @Override
    public List<TccGlobalLog> queryFailedLogsById(String partition, Integer pageSize, Long lastId) {
        return jdbcTemplate.query(String.format(QUERY_FAILED_TCC_LOG_BY_ID, bizType),
                new BeanPropertyRowMapper<>(TccGlobalLog.class),
                partition,
                System.currentTimeMillis(),
                lastId,
                pageSize
        );
    }

    @Override
    public List<TccGlobalLog> queryDeadLogsById(String partition, Integer pageSize, Long lastId) {
        return jdbcTemplate.query(String.format(QUERY_DEAD_TCC_LOG_BY_ID, bizType),
                new BeanPropertyRowMapper<>(TccGlobalLog.class),
                partition,
                System.currentTimeMillis(),
                lastId,
                pageSize
        );
    }

    @Override
    public TccGlobalLog get(Long bizId) {
        List<TccGlobalLog> tccGlobalLogs = jdbcTemplate.query(String.format(GET_TCC_LOG, bizType),
                new BeanPropertyRowMapper<>(TccGlobalLog.class), bizId
        );
        return tccGlobalLogs.isEmpty() ? null : tccGlobalLogs.get(0);
    }
}
