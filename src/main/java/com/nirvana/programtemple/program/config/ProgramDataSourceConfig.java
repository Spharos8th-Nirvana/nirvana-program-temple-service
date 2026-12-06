package com.nirvana.programtemple.program.config;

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
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.repository.ProgramRepository;
import com.zaxxer.hikari.HikariDataSource;

import jakarta.persistence.EntityManagerFactory;

// 프로그램 도메인 전용 DB 연결. 계정은 nirvana_program 스키마 권한만 가진다
// 서비스를 나눌 때 이 설정을 그대로 들고 나가면 된다
@Configuration
@EnableJpaRepositories(
	basePackageClasses = ProgramRepository.class,
	entityManagerFactoryRef = ProgramDataSourceConfig.ENTITY_MANAGER_FACTORY,
	transactionManagerRef = ProgramDataSourceConfig.TRANSACTION_MANAGER)
public class ProgramDataSourceConfig {

	public static final String TRANSACTION_MANAGER = "programTransactionManager";
	static final String ENTITY_MANAGER_FACTORY = "programEntityManagerFactory";
	private static final String DATA_SOURCE = "programDataSource";
	private static final String PERSISTENCE_UNIT = "program";

	@Bean(DATA_SOURCE)
	@ConfigurationProperties("nirvana.datasource.program")
	public HikariDataSource programDataSource() {
		return new HikariDataSource();
	}

	@Bean(ENTITY_MANAGER_FACTORY)
	public LocalContainerEntityManagerFactoryBean programEntityManagerFactory(
		@Qualifier(DATA_SOURCE) DataSource dataSource) {
		return DomainEntityManagerFactories.create(dataSource, PERSISTENCE_UNIT, Program.class);
	}

	@Bean(TRANSACTION_MANAGER)
	public PlatformTransactionManager programTransactionManager(
		@Qualifier(ENTITY_MANAGER_FACTORY) EntityManagerFactory entityManagerFactory) {
		return new JpaTransactionManager(entityManagerFactory);
	}
}
