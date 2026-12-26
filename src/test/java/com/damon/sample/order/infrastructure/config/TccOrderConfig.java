package com.damon.sample.order.infrastructure.config;

import com.damon.tcc.config.TccGlobalConfig;
import com.damon.tcc.transaction.DefaultLocalTransactionService;
import com.damon.tcc.transaction.ILocalTransactionService;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

@Configuration
public class TccOrderConfig {
    private final String bizType = "order";

    @Bean("orderDefaultLocalTransactionService")
    public ILocalTransactionService orderDefaultLocalTransactionService() {
        return new DefaultLocalTransactionService();
    }

    @Bean
    public TccGlobalConfig tccConfig(@Qualifier("orderDefaultLocalTransactionService") ILocalTransactionService localTransactionService,
                                   DataSource dataSource) {
        return new TccGlobalConfig(bizType, localTransactionService, dataSource);
    }

    @Bean
    public DataSource dataSource() {
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setUsername("root");
        dataSource.setPassword("root");
        dataSource.setMaximumPoolSize(100);
        dataSource.setMinimumIdle(100);
        dataSource.setJdbcUrl("jdbc:mysql://localhost:3306/tcc?allowPublicKeyRetrieval=true&characterEncoding=utf8&useSSL=false&serverTimezone=UTC&rewriteBatchedStatements=true&allowMultiQueries=true");
        return dataSource;
    }


}
