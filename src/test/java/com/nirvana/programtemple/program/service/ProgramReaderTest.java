package com.nirvana.programtemple.program.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.program.dto.request.CreateProgramRequest;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramCategory;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;
import com.nirvana.programtemple.program.repository.ProgramRepository;

@ExtendWith(MockitoExtension.class)
class ProgramReaderTest {

	private static final UUID TEMPLE_UUID = UUID.randomUUID();

	@Mock
	private ProgramRepository programRepository;

	@InjectMocks
	private ProgramReader programReader;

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
		return new CreateProgramRequest(TEMPLE_UUID, "템플스테이", ProgramCategory.DAY, null, 30000, 20000, null,
			null, null, null, null, null, "이용규칙", null, null, null).toEntity(UUID.randomUUID().toString());
	}
}
