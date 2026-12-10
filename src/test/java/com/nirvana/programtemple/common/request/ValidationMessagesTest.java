package com.nirvana.programtemple.common.request;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.nirvana.programtemple.temple.dto.request.ChangeTempleStatusRequest;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

// 영어 서버에서도 검증 문구가 한글로 나가는지 확인한다
class ValidationMessagesTest {

	private Locale originalLocale;
	private Validator validator;

	@BeforeEach
	void setUp() {
		originalLocale = Locale.getDefault();
		Locale.setDefault(Locale.ENGLISH);
		validator = Validation.buildDefaultValidatorFactory().getValidator();
	}

	@AfterEach
	void tearDown() {
		Locale.setDefault(originalLocale);
	}

	@Test
	void notNull_isKorean() {
		assertThat(messagesOf(new ChangeTempleStatusRequest(null, null))).containsExactly("필수 입력값입니다.");
	}

	@Test
	void minAndMax_showLimitInKorean() {
		assertThat(messagesOf(new PageQuery(-1, PageQuery.MAX_SIZE + 1)))
			.containsExactlyInAnyOrder("0 이상이어야 합니다.", PageQuery.MAX_SIZE + " 이하여야 합니다.");
	}

	private Set<String> messagesOf(Object target) {
		return validator.validate(target).stream()
			.map(ConstraintViolation::getMessage)
			.collect(java.util.stream.Collectors.toSet());
	}
}
