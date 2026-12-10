package com.nirvana.programtemple.program.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.time.KstDateTimes;
import com.nirvana.programtemple.program.client.TempleClient;
import com.nirvana.programtemple.program.dto.request.CreateProgramRequest;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramCategory;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;
import com.nirvana.programtemple.program.repository.ProgramRepository;
import com.nirvana.programtemple.program.repository.ProgramTimetableRepository;

@ExtendWith(MockitoExtension.class)
class ProgramReaderTest {

	private static final UUID TEMPLE_UUID = UUID.randomUUID();

	@Mock
	private ProgramRepository programRepository;

	@Mock
	private ProgramTimetableRepository timetableRepository;

	@Mock
	private TempleClient templeClient;

	@InjectMocks
	private ProgramReader programReader;

	@Test
	void getOnSaleProgram_returnsProgramOfActiveTempleWithinPeriod() {
		Program program = program(null);
		given(programRepository.findOnSaleByUuid(program.getUuid())).willReturn(Optional.of(program));
		given(templeClient.sellsPrograms(TEMPLE_UUID)).willReturn(true);

		assertThat(programReader.getOnSaleProgram(UUID.fromString(program.getUuid()))).isSameAs(program);
	}

	@Test
	void getOnSaleProgram_hidesProgramOfTempleNotActive() {
		Program program = program(null);
		given(programRepository.findOnSaleByUuid(program.getUuid())).willReturn(Optional.of(program));
		given(templeClient.sellsPrograms(TEMPLE_UUID)).willReturn(false);

		assertNotFound(() -> programReader.getOnSaleProgram(UUID.fromString(program.getUuid())));
	}

	@Test
	void getOnSaleProgram_showsProgramWhosePeriodEnded() {
		LocalDate yesterday = KstDateTimes.today().minusDays(1);
		Program program = program(yesterday);
		given(programRepository.findOnSaleByUuid(program.getUuid())).willReturn(Optional.of(program));
		given(templeClient.sellsPrograms(TEMPLE_UUID)).willReturn(true);

		assertThat(programReader.getOnSaleProgram(UUID.fromString(program.getUuid()))).isSameAs(program);
	}

	@Test
	void getOnSaleProgram_hidesProgramNotOnSale() {
		UUID programUuid = UUID.randomUUID();
		given(programRepository.findOnSaleByUuid(programUuid.toString())).willReturn(Optional.empty());

		assertNotFound(() -> programReader.getOnSaleProgram(programUuid));
	}

	private static void assertNotFound(ThrowingCallable call) {
		assertThatThrownBy(call)
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.PROGRAM_NOT_FOUND);
	}

	@Test
	void getProgramOfTemple_returnsProgramOfThatTemple() {
		Program program = program();
		given(programRepository.findByUuid(program.getUuid())).willReturn(Optional.of(program));

		assertThat(programReader.getProgramOfTemple(UUID.fromString(program.getUuid()), TEMPLE_UUID))
			.isSameAs(program);
	}

	@Test
	void getProgramOfTemple_answersNotFoundForAnotherTemple() {
		Program program = program();
		given(programRepository.findByUuid(program.getUuid())).willReturn(Optional.of(program));

		assertThatThrownBy(() -> programReader.getProgramOfTemple(UUID.fromString(program.getUuid()),
			UUID.randomUUID()))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.PROGRAM_NOT_FOUND);
	}

	private static Program program() {
		return program(null);
	}

	private static Program program(LocalDate endDate) {
		return new CreateProgramRequest(TEMPLE_UUID, "템플스테이", ProgramCategory.TEMPLE_STAY, null, 30000, 20000, null,
			null, null, null, null, endDate, "이용규칙", null, null, null).toEntity(UUID.randomUUID().toString());
	}
}
