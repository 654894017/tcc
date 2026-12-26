package com.damon.tcc.branchlog;

import com.damon.tcc.exception.BizIdConflictException;
import com.damon.tcc.exception.OptimisticLockException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.util.List;

public class TccBranchLogService implements ITccBranchLogService {
    private final String INSETR_TCC_BRANCH_LOG = "insert into tcc_branch_log_%s (biz_id, branch_biz_id, status, last_update_time, create_time, version) values(?, ?, ?, ?, ?, ?)";
    private final String UPDATE_TCC_BRANCH_LOG = "update tcc_branch_log_%s set status = ?, last_update_time = ?, version = ? where biz_id = ? and branch_biz_id = ? and version = ?";
    private final String GET_TCC_BRANCH_LOG = "select * from tcc_branch_log_%s where biz_id = ? and branch_biz_id = ?";
    private final String bizType;
    private final JdbcTemplate jdbcTemplate;

    public TccBranchLogService(DataSource dataSource, String bizType) {
        this.jdbcTemplate = new JdbcTemplate(dataSource);
        this.bizType = bizType;
    }

    @Override
    public void create(TccBranchLog tccBranchLog) {
        try {
            jdbcTemplate.update(
                    String.format(INSETR_TCC_BRANCH_LOG, bizType),
                    tccBranchLog.getBizId(),
                    tccBranchLog.getBranchBizId(),
                    tccBranchLog.getStatus(),
                    tccBranchLog.getLastUpdateTime(),
                    tccBranchLog.getCreateTime(),
                    tccBranchLog.getVersion()
            );
        } catch (DuplicateKeyException e) {
            throw new BizIdConflictException(e);
        }
    }

    @Override
    public void update(TccBranchLog tccBranchLog) {
        int i = jdbcTemplate.update(
                String.format(UPDATE_TCC_BRANCH_LOG, bizType),
                tccBranchLog.getStatus(),
                tccBranchLog.getLastUpdateTime(),
                tccBranchLog.getVersion(),
                tccBranchLog.getBizId(),
                tccBranchLog.getBranchBizId(),
                tccBranchLog.getVersion() - 1
        );
        if (i != 1) {
            throw new OptimisticLockException("update tcc branch log failed");
        }
    }

    @Override
    public TccBranchLog get(Long bizId, Long branchBizId) {
        List<TccBranchLog> tccBranchLogs = jdbcTemplate.query(
                String.format(GET_TCC_BRANCH_LOG, bizType),
                new BeanPropertyRowMapper<>(TccBranchLog.class), bizId, branchBizId
        );
        return tccBranchLogs.isEmpty() ? null : tccBranchLogs.get(0);
    }

}
