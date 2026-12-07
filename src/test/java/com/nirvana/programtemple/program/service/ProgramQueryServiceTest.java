package com.nirvana.programtemple.program.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.ErrorCode;
import com.nirvana.programtemple.program.dto.request.CreateProgramRequest;
import com.nirvana.programtemple.program.dto.response.ProgramManagementResponse;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramCategory;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;
import com.nirvana.programtemple.program.repository.ProgramRepository;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;

@ExtendWith(MockitoExtension.class)
class ProgramQueryServiceTest {

	private static final UUID OPERATOR_UUID = UUID.randomUUID();
	private static final UUID MY_TEMPLE_UUID = UUID.randomUUID();

	@Mock
	private ProgramRepository programRepository;

	@Mock
	private ProgramReader programReader;

	@Mock
	private MyTempleResolver myTempleResolver;

	@InjectMocks
	private ProgramQueryService programQueryService;

	@Test
	void getMyProgram_returnsProgramOfMyTempleWithTimetables() {
		Program program = program();
		UUID programUuid = UUID.fromString(program.getUuid());
		given(myTempleResolver.resolve(OPERATOR_UUID, OperatorAction.PROGRAM_READ)).willReturn(MY_TEMPLE_UUID);
		given(programReader.getProgramOfTemple(programUuid, MY_TEMPLE_UUID)).willReturn(program);
		given(programReader.getTimetables(program)).willReturn(List.of());

		ProgramManagementResponse response = programQueryService.getMyProgram(OPERATOR_UUID, programUuid);

		assertThat(response.programUuid()).isEqualTo(program.getUuid());
		assertThat(response.timetables()).isEmpty();
	}

	@Test
	void getMyProgram_hidesProgramOfAnotherTemple() {
		given(myTempleResolver.resolve(OPERATOR_UUID, OperatorAction.PROGRAM_READ)).willReturn(MY_TEMPLE_UUID);
		willThrow(new BusinessException(ProgramErrorCode.PROGRAM_NOT_FOUND))
			.given(programReader).getProgramOfTemple(any(), any());

		assertErrorCode(() -> programQueryService.getMyProgram(OPERATOR_UUID, UUID.randomUUID()),
			ProgramErrorCode.PROGRAM_NOT_FOUND);
	}

	@Test
	void getMyProgram_operatorWithoutTempleGets404() {
		willThrow(new BusinessException(TempleErrorCode.TEMPLE_NOT_FOUND))
			.given(myTempleResolver).resolve(OPERATOR_UUID, OperatorAction.PROGRAM_READ);

		assertErrorCode(() -> programQueryService.getMyProgram(OPERATOR_UUID, UUID.randomUUID()),
			TempleErrorCode.TEMPLE_NOT_FOUND);
		verify(programReader, never()).getProgramOfTemple(any(), any());
	}

	private static Program program() {
		return new CreateProgramRequest(MY_TEMPLE_UUID, "템플스테이", ProgramCategory.DAY, null, 30000, 20000, null,
			null, null, null, null, null, "이용규칙", null, null, null).toEntity(OPERATOR_UUID.toString());
	}

	private static void assertErrorCode(Runnable action, ErrorCode expected) {
		assertThatThrownBy(action::run)
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(expected);
	}
}
