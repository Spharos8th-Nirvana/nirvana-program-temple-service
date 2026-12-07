package com.nirvana.programtemple.program.config;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.core.annotation.AliasFor;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

// 프로그램 DB 연결로 여는 트랜잭션. 프로그램 도메인에서는 @Transactional 대신 이것만 쓴다
// DB 연결이 도메인마다 따로라, 기본 @Transactional 은 어느 연결을 쓸지 몰라 실패한다
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Transactional(transactionManager = ProgramDataSourceConfig.TRANSACTION_MANAGER)
public @interface ProgramTransactional {

	@AliasFor(annotation = Transactional.class, attribute = "readOnly")
	boolean readOnly() default false;

	@AliasFor(annotation = Transactional.class, attribute = "propagation")
	Propagation propagation() default Propagation.REQUIRED;
}
