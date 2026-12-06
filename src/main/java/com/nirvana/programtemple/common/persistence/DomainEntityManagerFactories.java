package com.nirvana.programtemple.common.persistence;

import java.util.Map;

import javax.sql.DataSource;

import org.hibernate.boot.model.naming.PhysicalNamingStrategyStandardImpl;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;

// 도메인마다 따로 만드는 EntityManagerFactory 의 공통 설정
// 도메인이 DB 연결을 나눠 쓰므로 Spring Boot 기본 JPA 설정(spring.jpa.*) 대신 여기서 지정한다
public final class DomainEntityManagerFactories {

	private static final Map<String, Object> JPA_PROPERTIES = Map.of(
		// 테이블은 DDL 로 이미 만들어 둠. 앱이 스키마를 바꾸지 않는다
		"hibernate.hbm2ddl.auto", "none",
		// 코드의 이름(camelCase)을 그대로 칸 이름으로 쓴다
		"hibernate.physical_naming_strategy", PhysicalNamingStrategyStandardImpl.class.getName());

	private DomainEntityManagerFactories() {
	}

	public static LocalContainerEntityManagerFactoryBean create(DataSource dataSource, String persistenceUnitName,
		Class<?> entityPackageMarker) {
		return create(dataSource, persistenceUnitName, entityPackageMarker.getPackageName());
	}

	// 아직 엔티티가 없는 도메인(passport)은 패키지 이름으로 지정한다
	public static LocalContainerEntityManagerFactoryBean create(DataSource dataSource, String persistenceUnitName,
		String entityPackage) {
		LocalContainerEntityManagerFactoryBean factory = new LocalContainerEntityManagerFactoryBean();
		factory.setDataSource(dataSource);
		factory.setPersistenceUnitName(persistenceUnitName);
		factory.setPackagesToScan(entityPackage);
		factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
		factory.setJpaPropertyMap(JPA_PROPERTIES);
		return factory;
	}
}
