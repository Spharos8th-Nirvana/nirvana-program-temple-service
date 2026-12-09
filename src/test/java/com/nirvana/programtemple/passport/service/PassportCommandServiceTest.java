package com.nirvana.programtemple.passport.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import com.nirvana.programtemple.passport.entity.UserPassport;
import com.nirvana.programtemple.passport.repository.UserPassportRepository;

@ExtendWith(MockitoExtension.class)
class PassportCommandServiceTest {

	private static final UUID USER_UUID = UUID.randomUUID();

	@Mock
	private UserPassportRepository passportRepository;

	@InjectMocks
	private PassportCommandService passportCommandService;

	@Test
	void getOrCreate_returnsExistingPassportWithoutSaving() {
		UserPassport existing = UserPassport.of(USER_UUID);
		given(passportRepository.findByUserUuid(USER_UUID.toString())).willReturn(Optional.of(existing));

		UserPassport result = passportCommandService.getOrCreate(USER_UUID);

		assertThat(result).isSameAs(existing);
		then(passportRepository).should(org.mockito.Mockito.never()).saveAndFlush(any());
	}

	@Test
	void getOrCreate_createsPassportWhenMissing() {
		given(passportRepository.findByUserUuid(USER_UUID.toString())).willReturn(Optional.empty());
		given(passportRepository.saveAndFlush(any(UserPassport.class))).willAnswer(call -> call.getArgument(0));

		UserPassport result = passportCommandService.getOrCreate(USER_UUID);

		assertThat(result.getUserUuid()).isEqualTo(USER_UUID.toString());
		assertThat(result.getUuid()).isNotBlank();
		assertThat(result.getCreatedAt()).isNotNull();
	}

	@Test
	void getOrCreate_rereadsWhenAnotherRequestCreatedItFirst() {
		UserPassport created = UserPassport.of(USER_UUID);
		given(passportRepository.findByUserUuid(USER_UUID.toString()))
			.willReturn(Optional.empty(), Optional.of(created));
		given(passportRepository.saveAndFlush(any(UserPassport.class)))
			.willThrow(new DataIntegrityViolationException("duplicate userUuid"));

		UserPassport result = passportCommandService.getOrCreate(USER_UUID);

		assertThat(result).isSameAs(created);
	}

	@Test
	void getOrCreate_throwsOriginalErrorWhenStillMissingAfterConflict() {
		DataIntegrityViolationException failure = new DataIntegrityViolationException("other violation");
		given(passportRepository.findByUserUuid(USER_UUID.toString())).willReturn(Optional.empty());
		given(passportRepository.saveAndFlush(any(UserPassport.class))).willThrow(failure);

		assertThatThrownBy(() -> passportCommandService.getOrCreate(USER_UUID)).isSameAs(failure);
	}
}
