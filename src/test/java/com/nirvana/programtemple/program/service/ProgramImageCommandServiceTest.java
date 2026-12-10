package com.nirvana.programtemple.program.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.program.dto.request.CreateProgramRequest;
import com.nirvana.programtemple.program.dto.request.ReplaceProgramImagesRequest;
import com.nirvana.programtemple.program.dto.response.ProgramImageResponse;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramCategory;
import com.nirvana.programtemple.program.entity.ProgramMedia;
import com.nirvana.programtemple.program.entity.ProgramStatus;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;
import com.nirvana.programtemple.program.repository.ProgramMediaRepository;
import com.nirvana.programtemple.program.repository.ProgramRepository;

@ExtendWith(MockitoExtension.class)
class ProgramImageCommandServiceTest {

	private static final UUID OPERATOR_UUID = UUID.randomUUID();

	@Mock
	private ProgramRepository programRepository;

	@Mock
	private ProgramMediaRepository mediaRepository;

	@Mock
	private ProgramReader programReader;

	@Mock
	private OperatorPermissionChecker permissionChecker;

	@Mock
	private ProgramImageValidator imageValidator;

	@Mock
	private ProgramEventRecorder eventRecorder;

	@InjectMocks
	private ProgramImageCommandService imageCommandService;

	@Test
	void replaceImages_keepsOrderAndRecordsOnlyChangedMedia() {
		Program program = givenProgram();
		UUID kept = UUID.randomUUID();
		UUID removed = UUID.randomUUID();
		UUID added = UUID.randomUUID();
		given(mediaRepository.findByProgramOrderBySortOrderAsc(program))
			.willReturn(List.of(media(program, kept), media(program, removed)));
		given(mediaRepository.saveAll(anyList())).willAnswer(invocation -> invocation.getArgument(0));

		List<ProgramImageResponse> images = imageCommandService.replaceImages(UUID.randomUUID(),
			new ReplaceProgramImagesRequest(List.of(item(added, true), item(kept, false))), OPERATOR_UUID);

		assertThat(images).extracting(ProgramImageResponse::mediaUuid)
			.containsExactly(added.toString(), kept.toString());
		verify(eventRecorder).recordMediaAttached(program, List.of(added.toString()), OPERATOR_UUID);
		verify(eventRecorder).recordMediaDetached(program, List.of(removed.toString()), OPERATOR_UUID);
		verify(eventRecorder).recordProgramUpserted(program);
	}

	@Test
	void replaceImages_rejectsRemovingAllImagesOfProgramOnSale() {
		Program program = givenProgram();
		program.changeStatus(ProgramStatus.ACTIVE, OPERATOR_UUID.toString());

		assertThatThrownBy(() -> imageCommandService.replaceImages(UUID.randomUUID(),
			new ReplaceProgramImagesRequest(List.of()), OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.PROGRAM_IMAGE_REQUIRED);
		verify(mediaRepository, never()).deleteAll(any());
	}

	@Test
	void detachAll_recordsDetachedMedia() {
		Program program = program();
		UUID mediaUuid = UUID.randomUUID();
		given(mediaRepository.findByProgramOrderBySortOrderAsc(program))
			.willReturn(List.of(media(program, mediaUuid)));

		imageCommandService.detachAll(program, OPERATOR_UUID);

		verify(eventRecorder).recordMediaDetached(program, List.of(mediaUuid.toString()), OPERATOR_UUID);
		verify(eventRecorder, never()).recordMediaAttached(any(), any(), any());
	}

	private Program givenProgram() {
		Program program = program();
		given(programReader.getProgram(any())).willReturn(program);
		return program;
	}

	private static Program program() {
		return new CreateProgramRequest(UUID.randomUUID(), "템플스테이", ProgramCategory.TEMPLE_STAY, null, 30000, 20000, null,
			null, null, null, null, null, "이용규칙", null, null, null).toEntity(OPERATOR_UUID.toString());
	}

	private static ProgramMedia media(Program program, UUID mediaUuid) {
		return item(mediaUuid, false).toEntity(program, 1000, OPERATOR_UUID.toString());
	}

	private static ReplaceProgramImagesRequest.Item item(UUID mediaUuid, boolean thumbnailed) {
		return new ReplaceProgramImagesRequest.Item(mediaUuid, "media/" + mediaUuid + ".jpg", thumbnailed);
	}
}
