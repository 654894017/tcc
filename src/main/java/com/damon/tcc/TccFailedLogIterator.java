package com.damon.tcc;

import com.damon.tcc.globallog.TccGlobalLog;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Function;

/**
 * 基于自增主键 id 游标的分批日志迭代器。
 * 每批从当前最大 id 之后继续查询，避免异步更新日志状态导致 offset 漂移。
 */
public class TccFailedLogIterator implements Iterator<List<TccGlobalLog>> {
    private final Integer pageSize;
    private final Function<Long, List<TccGlobalLog>> failedLogFunction;
    private long cursor = Long.MIN_VALUE;
    private boolean hasMore = true;

    public TccFailedLogIterator(Integer pageSize, Function<Long, List<TccGlobalLog>> failedLogFunction) {
        this.pageSize = pageSize;
        this.failedLogFunction = failedLogFunction;
    }

    @Override
    public boolean hasNext() {
        return hasMore;
    }

    @Override
    public List<TccGlobalLog> next() {
        if (!hasNext()) {
            return new ArrayList<>(0);
        }
        List<TccGlobalLog> tccGlobalLogs = failedLogFunction.apply(cursor);
        if (tccGlobalLogs == null || tccGlobalLogs.isEmpty()) {
            hasMore = false;
            return new ArrayList<>(0);
        }
        long maxId = cursor;
        for (TccGlobalLog tccGlobalLog : tccGlobalLogs) {
            if (tccGlobalLog.getId() != null && tccGlobalLog.getId() > maxId) {
                maxId = tccGlobalLog.getId();
            }
        }
        if (maxId <= cursor) {
            hasMore = false;
        } else {
            cursor = maxId;
            hasMore = tccGlobalLogs.size() >= pageSize;
        }
        return tccGlobalLogs;
    }

}
