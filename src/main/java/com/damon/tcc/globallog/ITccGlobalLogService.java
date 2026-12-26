package com.damon.tcc.globallog;

import java.util.List;

public interface ITccGlobalLogService {
    void create(TccGlobalLog tccGlobalLog);

    void update(TccGlobalLog tccGlobalLog);

    List<TccGlobalLog> queryFailedLogsById(String shard, Integer pageSize, Long lastId);

    List<TccGlobalLog> queryDeadLogsById(String shard, Integer pageSize, Long lastId);

    TccGlobalLog get(Long bizId);
}
