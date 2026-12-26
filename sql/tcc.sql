CREATE TABLE `order_tcc_global_log`
(
    `id`               bigint NOT NULL AUTO_INCREMENT COMMENT '自增主键',
    `biz_id`           bigint NOT NULL COMMENT '业务id',
    `status`           tinyint    NOT NULL DEFAULT '0' COMMENT '状态: 1 创建事务成功 2  回滚成功  3 完成本地事务成功  4 提交事务成功',
    `is_dead`          tinyint    NOT NULL DEFAULT '0' COMMENT '是否死亡标记: 0 否 1 是',
    `shard`            varchar(4) NOT NULL COMMENT '分片',
    `checked_times`    tinyint    NOT NULL DEFAULT '0' COMMENT '失败检查次数',
    `execute_time`    bigint    NOT NULL DEFAULT '0' COMMENT '执行时间',
    `create_time`      bigint NOT NULL DEFAULT '0' COMMENT '创建时间',
    `last_update_time` bigint NOT NULL DEFAULT '0' COMMENT '最后更新时间',
    `version`          int    NOT NULL DEFAULT '0' COMMENT '版本号',
    PRIMARY KEY (`id`),
    UNIQUE KEY         `uk_bizid` (`biz_id`),
    KEY                `idx_status_isdead_shard_id_executetime` (`status`,`is_dead`,`shard`,`id`,`execute_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin COMMENT='全局事务日志表';

CREATE TABLE `order_tcc_branch_log`
(
    `id`               bigint NOT NULL AUTO_INCREMENT COMMENT '自增主键',
    `biz_id`           bigint NOT NULL COMMENT '业务id',
    `branch_biz_id`       bigint NOT NULL DEFAULT '0' COMMENT '分支业务id',
    `status`           tinyint    NOT NULL DEFAULT '0' COMMENT '状态: 1 创建事务成功 2  提交事务成功  3 回滚事务成功',
    `version`          int    NOT NULL DEFAULT '0' COMMENT '版本号',
    `create_time`      bigint NOT NULL DEFAULT '0' COMMENT '创建时间',
    `last_update_time` bigint NOT NULL DEFAULT '0' COMMENT '最后更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY         `uk_bizid_branchbizid` (`biz_id`, `branch_biz_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin COMMENT='分支事务日志表';