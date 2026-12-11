package com.nirvana.programtemple.program.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.CommonErrorCode;
import com.nirvana.programtemple.common.exception.ErrorCode;
import com.nirvana.programtemple.program.dto.request.ReplaceProgramTimetablesRequest;
import com.nirvana.programtemple.program.dto.request.ReplaceProgramTimetablesRequest.Item;
import com.nirvana.programtemple.program.dto.response.ProgramTimetableResponse;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramCategory;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;
import com.nirvana.programtemple.program.repository.ProgramTimetableRepository;

@ExtendWith(MockitoExtension.class)
class ProgramTimetableCommandServiceTest {

	private static final UUID OPERATOR_UUID = UUID.randomUUID();
	private static final UUID TEMPLE_UUID = UUID.randomUUID();

	@Mock
	private ProgramTimetableRepository timetableRepository;

	@Mock
	private ProgramReader programReader;

	@Mock
	private OperatorPermissionChecker permissionChecker;

	@InjectMocks
	private ProgramTimetableCommandService timetableCommandService;

	private final Program program = Program.builder()
		.templeUuid(TEMPLE_UUID.toString())
		.name("템플스테이")
		.category(ProgramCategory.TEMPLE_STAY)
		.adultPrice(70000)
		.youthPrice(50000)
		.nights(1)
		.rules("이용규칙")
		.createdBy(OPERATOR_UUID.toString())
		.build();

	@Test
	void replace_deletesOldRowsBeforeSavingNewOnesInDisplayOrder() {
		given(programReader.getProgram(any())).willReturn(program);
		given(timetableRepository.saveAll(anyList())).willAnswer(invocation -> invocation.getArgument(0));

		List<ProgramTimetableResponse> response = timetableCommandService.replaceTimetables(UUID.randomUUID(),
			new ReplaceProgramTimetablesRequest(List.of(item(2, 5), item(1, 18), item(1, 5))), OPERATOR_UUID);

		InOrder order = inOrder(timetableRepository);
		order.verify(timetableRepository).deleteCommonByProgramId(program.getId());
		order.verify(timetableRepository).saveAll(anyList());
		assertThat(response).extracting(ProgramTimetableResponse::dayNo).containsExactly(1, 1, 2);
		assertThat(response).extracting(ProgramTimetableResponse::startTime)
			.containsExactly(LocalTime.of(5, 0), LocalTime.of(18, 0), LocalTime.of(5, 0));
	}

	@Test
	void replace_withEmptyItemsClearsTimetable() {
		given(programReader.getProgram(any())).willReturn(program);
		given(timetableRepository.saveAll(anyList())).willAnswer(invocation -> invocation.getArgument(0));

		List<ProgramTimetableResponse> response = timetableCommandService.replaceTimetables(UUID.randomUUID(),
			new ReplaceProgramTimetablesRequest(List.of()), OPERATOR_UUID);

		verify(timetableRepository).deleteCommonByProgramId(program.getId());
		assertThat(response).isEmpty();
	}

	@Test
	void replace_rejectsMoreThanMaxRowsWithoutDeleting() {
		given(programReader.getProgram(any())).willReturn(program);
		List<Item> items = new ArrayList<>(Collections.nCopies(ProgramTimetableCommandService.MAX_ROWS + 1,
			item(1, 5)));

		assertErrorCode(() -> timetableCommandService.replaceTimetables(UUID.randomUUID(),
			new ReplaceProgramTimetablesRequest(items), OPERATOR_UUID), ProgramErrorCode.INVALID_TIMETABLE);
		verify(timetableRepository, never()).deleteCommonByProgramId(any());
	}

	@Test
	void replace_rejectsDayOutOfRangeWithoutDeleting() {
		given(programReader.getProgram(any())).willReturn(program);

		assertErrorCode(() -> timetableCommandService.replaceTimetables(UUID.randomUUID(),
			new ReplaceProgramTimetablesRequest(List.of(item(3, 5))), OPERATOR_UUID),
			ProgramErrorCode.INVALID_TIMETABLE);
		verify(timetableRepository, never()).deleteCommonByProgramId(any());
	}

	@Test
	void replace_rejectsOperatorOfAnotherTemple() {
		given(programReader.getProgram(any())).willReturn(program);
		willThrow(new BusinessException(CommonErrorCode.FORBIDDEN))
			.given(permissionChecker).check(OPERATOR_UUID, TEMPLE_UUID, OperatorAction.PROGRAM_UPDATE);

		assertErrorCode(() -> timetableCommandService.replaceTimetables(UUID.randomUUID(),
			new ReplaceProgramTimetablesRequest(List.of(item(1, 5))), OPERATOR_UUID), CommonErrorCode.FORBIDDEN);
		verify(timetableRepository, never()).deleteCommonByProgramId(any());
	}

	private static Item item(int dayNo, int startHour) {
		return new Item(dayNo, LocalTime.of(startHour, 0), LocalTime.of(startHour, 40), "예불", null);
	}

	private static void assertErrorCode(Runnable action, ErrorCode expected) {
		assertThatThrownBy(action::run)
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(expected);
	}
}
