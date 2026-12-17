package com.acme.idrecon.bootstrap;

import com.acme.idrecon.adapters.out.persistence.jdbc.JdbcConnectionHolder;
import com.acme.idrecon.adapters.out.persistence.jdbc.JdbcDataSourceRepository;
import com.acme.idrecon.adapters.out.persistence.jdbc.JdbcIdentityClusterRepository;
import com.acme.idrecon.adapters.out.persistence.jdbc.JdbcIdentityRecordRepository;
import com.acme.idrecon.adapters.out.persistence.jdbc.JdbcTransactionRunner;
import com.acme.idrecon.application.port.out.DataSourceRepository;
import com.acme.idrecon.application.port.out.IdentityClusterRepository;
import com.acme.idrecon.application.port.out.IdentityRecordRepository;
import com.acme.idrecon.application.port.out.TransactionRunner;
import com.acme.idrecon.application.service.IdentityRegistryService;
import com.acme.idrecon.application.service.ReconciliationService;
import com.acme.idrecon.domain.service.IdentityMatchingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

@Configuration
public class ApplicationConfig {

    @Bean
    public JdbcConnectionHolder jdbcConnectionHolder() {
        return new JdbcConnectionHolder();
    }

    @Bean
    public TransactionRunner transactionRunner(DataSource dataSource, JdbcConnectionHolder holder) {
        return new JdbcTransactionRunner(dataSource, holder);
    }

    @Bean
    public DataSourceRepository dataSourceRepository(JdbcConnectionHolder holder, DataSource dataSource) {
        return new JdbcDataSourceRepository(holder, dataSource);
    }

    @Bean
    public IdentityRecordRepository identityRecordRepository(JdbcConnectionHolder holder, ObjectMapper objectMapper, DataSource dataSource) {
        return new JdbcIdentityRecordRepository(holder, objectMapper, dataSource);
    }

    @Bean
    public IdentityClusterRepository identityClusterRepository(JdbcConnectionHolder holder, DataSource dataSource) {
        return new JdbcIdentityClusterRepository(holder, dataSource);
    }

    @Bean
    public IdentityMatchingService identityMatchingService() {
        return new IdentityMatchingService();
    }

    @Bean
    public IdentityRegistryService identityRegistryService(DataSourceRepository dataSourceRepository,
                                                           IdentityRecordRepository identityRecordRepository,
                                                           TransactionRunner transactionRunner) {
        return new IdentityRegistryService(dataSourceRepository, identityRecordRepository, transactionRunner);
    }

    @Bean
    public ReconciliationService reconciliationService(IdentityRecordRepository identityRecordRepository,
                                                       IdentityClusterRepository identityClusterRepository,
                                                       IdentityMatchingService identityMatchingService,
                                                       TransactionRunner transactionRunner) {
        return new ReconciliationService(identityRecordRepository, identityClusterRepository, identityMatchingService, transactionRunner);
    }
}
