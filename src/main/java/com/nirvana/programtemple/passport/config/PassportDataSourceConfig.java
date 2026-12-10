package com.nirvana.programtemple.passport.config;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.transaction.PlatformTransactionManager;

import com.nirvana.programtemple.common.persistence.DomainEntityManagerFactories;
import com.zaxxer.hikari.HikariDataSource;

import jakarta.persistence.EntityManagerFactory;

// 패스포트 도메인 전용 DB 연결. 계정은 nirvana_passport 스키마 권한만 가진다 (#27)
// 엔티티·Repository 는 스탬프 기능 작업 때 passport.entity, passport.repository 에 추가한다
@Configuration
@EnableJpaRepositories(
	basePackages = PassportDataSourceConfig.REPOSITORY_PACKAGE,
	entityManagerFactoryRef = PassportDataSourceConfig.ENTITY_MANAGER_FACTORY,
	transactionManagerRef = PassportDataSourceConfig.TRANSACTION_MANAGER)
public class PassportDataSourceConfig {

	public static final String TRANSACTION_MANAGER = "passportTransactionManager";
	static final String ENTITY_MANAGER_FACTORY = "passportEntityManagerFactory";
	static final String REPOSITORY_PACKAGE = "com.nirvana.programtemple.passport.repository";
	private static final String ENTITY_PACKAGE = "com.nirvana.programtemple.passport.entity";
	private static final String DATA_SOURCE = "passportDataSource";
	private static final String PERSISTENCE_UNIT = "passport";

	@Bean(DATA_SOURCE)
	@ConfigurationProperties("nirvana.datasource.passport")
	public HikariDataSource passportDataSource() {
		return new HikariDataSource();
	}

	@Bean(ENTITY_MANAGER_FACTORY)
	public LocalContainerEntityManagerFactoryBean passportEntityManagerFactory(
		@Qualifier(DATA_SOURCE) DataSource dataSource) {
		return DomainEntityManagerFactories.create(dataSource, PERSISTENCE_UNIT, ENTITY_PACKAGE);
	}

	@Bean(TRANSACTION_MANAGER)
	public PlatformTransactionManager passportTransactionManager(
		@Qualifier(ENTITY_MANAGER_FACTORY) EntityManagerFactory entityManagerFactory) {
		return new JpaTransactionManager(entityManagerFactory);
	}
}
