package com.kamonity.config;

import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
public class SpacesDataSourceConfig {
    @Bean
    @Primary
    @ConfigurationProperties("spring.datasource")
    DataSourceProperties applicationDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean(name="applicationDataSource")
    @Primary
    DataSource applicationDataSource(@Qualifier("applicationDataSourceProperties") DataSourceProperties properties) {
        return properties.initializeDataSourceBuilder().build();
    }

    @Bean(name="jdbcTemplate")
    @Primary
    JdbcTemplate applicationJdbcTemplate(@Qualifier("applicationDataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    @Bean
    @ConfigurationProperties("spaces.datasource")
    DataSourceProperties spacesDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean(name="spacesDataSource")
    DataSource spacesDataSource(@Qualifier("spacesDataSourceProperties") DataSourceProperties properties) {
        return properties.initializeDataSourceBuilder().build();
    }

    @Bean(name="spacesJdbcTemplate")
    JdbcTemplate spacesJdbcTemplate(@Qualifier("spacesDataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }
}
