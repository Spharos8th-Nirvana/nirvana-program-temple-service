package com.nirvana.programtemple.temple.config;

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
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.repository.TempleRepository;
import com.zaxxer.hikari.HikariDataSource;

import jakarta.persistence.EntityManagerFactory;

// 사찰 도메인 전용 DB 연결. 계정은 nirvana_temple 스키마 권한만 가진다
// 서비스를 나눌 때 이 설정을 그대로 들고 나가면 된다
@Configuration
@EnableJpaRepositories(
	basePackageClasses = TempleRepository.class,
	entityManagerFactoryRef = TempleDataSourceConfig.ENTITY_MANAGER_FACTORY,
	transactionManagerRef = TempleDataSourceConfig.TRANSACTION_MANAGER)
public class TempleDataSourceConfig {

	public static final String TRANSACTION_MANAGER = "templeTransactionManager";
	static final String ENTITY_MANAGER_FACTORY = "templeEntityManagerFactory";
	private static final String DATA_SOURCE = "templeDataSource";
	private static final String PERSISTENCE_UNIT = "temple";

	@Bean(DATA_SOURCE)
	@ConfigurationProperties("nirvana.datasource.temple")
	public HikariDataSource templeDataSource() {
		return new HikariDataSource();
	}

	@Bean(ENTITY_MANAGER_FACTORY)
	public LocalContainerEntityManagerFactoryBean templeEntityManagerFactory(
		@Qualifier(DATA_SOURCE) DataSource dataSource) {
		return DomainEntityManagerFactories.create(dataSource, PERSISTENCE_UNIT, Temple.class);
	}

	@Bean(TRANSACTION_MANAGER)
	public PlatformTransactionManager templeTransactionManager(
		@Qualifier(ENTITY_MANAGER_FACTORY) EntityManagerFactory entityManagerFactory) {
		return new JpaTransactionManager(entityManagerFactory);
	}
}
