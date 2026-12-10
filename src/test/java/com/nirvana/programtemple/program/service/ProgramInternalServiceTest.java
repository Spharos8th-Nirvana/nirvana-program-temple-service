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
import com.nirvana.programtemple.program.exception.ProgramErrorCode;
import com.nirvana.programtemple.program.repository.ProgramRepository;
import com.nirvana.programtemple.program.repository.ProgramScheduleRepository;

@ExtendWith(MockitoExtension.class)
class ProgramInternalServiceTest {

	@Mock
	private ProgramRepository programRepository;
	@Mock
	private ProgramScheduleRepository scheduleRepository;
	@Mock
	private ScheduleSaleTracker saleTracker;
	@InjectMocks
	private ProgramInternalService service;

	@Test
	void hasOnSalePrograms_delegatesToRepository() {
		UUID templeUuid = UUID.randomUUID();
		given(programRepository.existsOnSaleByTempleUuid(templeUuid.toString())).willReturn(true);

		assertThat(service.hasOnSalePrograms(templeUuid)).isTrue();
	}

	@Test
	void getProgram_whenMissing_throwsNotFound() {
		UUID programUuid = UUID.randomUUID();
		given(programRepository.findByUuid(programUuid.toString())).willReturn(Optional.empty());

		assertThatThrownBy(() -> service.getProgram(programUuid))
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(ProgramErrorCode.PROGRAM_NOT_FOUND));
	}

	@Test
	void getSchedule_whenMissing_throwsNotFound() {
		UUID scheduleUuid = UUID.randomUUID();
		given(scheduleRepository.findByUuid(scheduleUuid.toString())).willReturn(Optional.empty());

		assertThatThrownBy(() -> service.getSchedule(scheduleUuid))
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(ProgramErrorCode.SCHEDULE_NOT_FOUND));
	}
}
