package com.damon.tcc.branchlog;


public enum TccBranchLogStatusEnum {
    PREPARE(1, "创建事务成功"),
    COMMITTED(2, "提交事务成功"),
    CANCELED(3, "回滚事务成功");
    private final Integer status;
    private final String message;

    TccBranchLogStatusEnum(Integer status, String message) {
        this.status = status;
        this.message = message;
    }

    public Integer getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

}
