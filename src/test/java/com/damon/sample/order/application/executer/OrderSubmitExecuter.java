package com.damon.sample.order.application.executer;

import cn.hutool.core.util.IdUtil;
import com.damon.sample.order.domain.Order;
import com.damon.sample.order.domain.gateway.IPointsGateway;
import com.damon.tcc.TccGlobalService;
import com.damon.tcc.config.TccGlobalConfig;
import com.damon.tcc.exception.TccLocalTransactionException;
import com.damon.tcc.exception.TccPrepareException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class OrderSubmitExecuter extends TccGlobalService<Long, Map<String, Boolean>, Order> {
    private final JdbcTemplate jdbcTemplate;
    private final IPointsGateway pointsGateway;

    @Autowired
    public OrderSubmitExecuter(TccGlobalConfig config, IPointsGateway pointsGateway) {
        super(config);
        this.jdbcTemplate = new JdbcTemplate(config.getDataSource());
        this.pointsGateway = pointsGateway;
    }


    /**
     * 检查死亡的日志，用于纠正事务是否需要回滚还是提交
     */
    @Override
    public void executeDeadLogCheck(Integer shardTotal, Integer shardIndex) {
        super.executeDeadLogCheck(shardTotal, shardIndex);
    }

    /**
     * 检查失败的日志，用于检查事务是否需要回滚还是提交
     */
    @Override
    public void executeFailedLogCheck(Integer shardTotal, Integer shardIndex) {
        super.executeFailedLogCheck(shardTotal, shardIndex);
    }


    /**
     * 执行失败日志检查的时候需要回查请求参数（因为事务日志未记录方法请求参数，所以需要回查一下）
     *
     * @param bizId 实体对象id（业务id）
     * @return
     */
    @Override
    protected Order callbackParameter(Long bizId) {
        return jdbcTemplate.queryForObject("select * from tcc_demo_order where order_id = ? ", new BeanPropertyRowMapper<>(Order.class), bizId);
    }

    /**
     * 创建订单 （1 预先创建订单  2 执行try动作）
     *
     * @param userId
     * @param points
     * @return
     */
    public Long execute(Long userId, Long points) {
        Long orderId = IdUtil.getSnowflakeNextId();
        // 预创建订单
        jdbcTemplate.update("insert into tcc_demo_order(order_id, user_id, status, deduction_points) values (?, ?, ? ,? )",
                orderId, userId, 0, points);
        Order order = new Order(orderId, 0, userId, points);
        try {
            return super.process(order);
        } catch (TccPrepareException e) {
            throw e;
        } catch (TccLocalTransactionException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("系统异常", e);
        }
    }

    /**
     * try执行用户积分扣除
     *
     * @param order
     * @return
     */
    @Override
    protected Map<String, Boolean> prepare(Order order) {
        Boolean result = pointsGateway.tryDeductionPoints(order.getOrderId(), order.getUserId(), order.getDeductionPoints());
        Map<String, Boolean> map = new HashMap<>();
        map.put("flag", result);
        return map;
    }

    @Override
    protected Long executeLocalTransaction(Order object, Map<String, Boolean> map) {
        int result = jdbcTemplate.update("update tcc_demo_order set status = ?  where order_id = ? ", 1, object.getOrderId());
        if (result == 0) {
            throw new RuntimeException("无效的订单id : " + object.getOrderId());
        }
        return object.getOrderId();
    }

    /**
     * commit积分
     *
     * @param order
     */
    @Override
    protected void commit(Order order) {
        pointsGateway.commitDeductionPoints(order.getOrderId(), order.getUserId(), order.getDeductionPoints());
    }

    /**
     * cancel回滚积分
     *
     * @param order
     */
    @Override
    protected void cancel(Order order) {
        pointsGateway.cancelDeductionPoints(order.getOrderId(), order.getUserId(), order.getDeductionPoints());
    }
}
