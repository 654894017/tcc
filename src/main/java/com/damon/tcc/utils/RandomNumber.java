package com.damon.tcc.utils;

import java.util.concurrent.ThreadLocalRandom;

public class RandomNumber {
    private final int length;

    public RandomNumber(int length) {
        if (length <= 0) {
            throw new IllegalArgumentException("长度必须大于0");
        }
        this.length = length;
    }

    /**
     * 生成指定长度的随机数字字符串
     *
     * @return 指定长度的随机数字字符串，不足的部分用0填充
     * @throws IllegalArgumentException 如果长度小于等于0
     */
    public String generate() {
        StringBuilder builder = new StringBuilder(length);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < length; i++) {
            builder.append((char) ('0' + random.nextInt(10)));
        }
        return builder.toString();
    }

}