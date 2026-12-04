package com.nirvana.programtemple.common.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.AnnotatedElement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.ClassUtils;

import com.nirvana.programtemple.program.config.ProgramDataSourceConfig;
import com.nirvana.programtemple.temple.config.TempleDataSourceConfig;

// 도메인마다 DB 연결이 따로라, 트랜잭션은 반드시 자기 도메인의 트랜잭션 매니저로 열어야 한다
// 기본 @Transactional 을 쓰거나 다른 도메인 매니저를 쓰면 실행 중에야 터지므로 여기서 미리 잡는다
class DomainTransactionUsageTest {

	@ParameterizedTest(name = "{0}")
	@CsvSource({
		"com.nirvana.programtemple.temple, " + TempleDataSourceConfig.TRANSACTION_MANAGER,
		"com.nirvana.programtemple.program, " + ProgramDataSourceConfig.TRANSACTION_MANAGER
	})
	void transactionsUseOwnDomainManager(String domainPackage, String expectedManager) throws Exception {
		List<String> violations = new ArrayList<>();
		for (Class<?> type : classesIn(domainPackage)) {
			Stream.concat(Stream.of(type), Arrays.stream(type.getDeclaredMethods()))
				.filter(element -> usesOtherManager(element, expectedManager))
				.forEach(element -> violations.add(element.toString()));
		}
		assertThat(violations).isEmpty();
	}

	private static boolean usesOtherManager(AnnotatedElement element, String expectedManager) {
		Transactional transactional = AnnotatedElementUtils.findMergedAnnotation(element, Transactional.class);
		return transactional != null && !expectedManager.equals(transactional.transactionManager());
	}

	private static List<Class<?>> classesIn(String basePackage) throws ClassNotFoundException {
		ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
		scanner.addIncludeFilter((reader, factory) -> true);
		List<Class<?>> classes = new ArrayList<>();
		for (var candidate : scanner.findCandidateComponents(basePackage)) {
			classes.add(ClassUtils.forName(candidate.getBeanClassName(), null));
		}
		assertThat(classes).isNotEmpty();
		return classes;
	}
}
