package com.damon.sample.points.infra.config;

import com.damon.tcc.config.TccBranchConfig;
import com.damon.tcc.transaction.DefaultLocalTransactionService;
import com.damon.tcc.transaction.ILocalTransactionService;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

@Configuration
public class TccPointsBranchConfig {

    private final String bizType = "order";

    @Bean
    public static DataSource dataSource() {
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setUsername("root");
        dataSource.setPassword("root");
        dataSource.setMaximumPoolSize(100);
        dataSource.setMinimumIdle(100);
        dataSource.setJdbcUrl("jdbc:mysql://localhost:3306/tcc?allowPublicKeyRetrieval=true&characterEncoding=utf8&useSSL=false&serverTimezone=UTC&rewriteBatchedStatements=true&allowMultiQueries=true");
        return dataSource;
    }

    @Bean("pointsDefaultLocalTransactionService")
    public DefaultLocalTransactionService pointsDefaultLocalTransactionService() {
        return new DefaultLocalTransactionService();
    }

    @Bean
    public TccBranchConfig tccBranchConfig(
            @Qualifier("pointsDefaultLocalTransactionService") ILocalTransactionService localTransactionService,
            DataSource datasource
    ) {
        return new TccBranchConfig(datasource, bizType, localTransactionService);
    }


}
