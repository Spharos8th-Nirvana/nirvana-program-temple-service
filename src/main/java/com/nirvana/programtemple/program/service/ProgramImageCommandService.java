package com.nirvana.programtemple.program.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.program.config.ProgramTransactional;
import com.nirvana.programtemple.program.dto.request.ReplaceProgramImagesRequest;
import com.nirvana.programtemple.program.dto.response.ProgramImageResponse;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramMedia;
import com.nirvana.programtemple.program.entity.ProgramStatus;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;
import com.nirvana.programtemple.program.repository.ProgramMediaRepository;
import com.nirvana.programtemple.program.repository.ProgramRepository;

import lombok.RequiredArgsConstructor;

// 프로그램 이미지 통째 교체·전체 해제 (#65)
// [권한] 이미지 교체는 프로그램 수정으로 보고 programUpdate 를 확인한다
// 새로 붙은 사진은 MediaAttached, 빠진 사진은 MediaDetached 를 같은 트랜잭션의 outbox 에 남긴다 (PRG-I-004·005)
@Service
@RequiredArgsConstructor
public class ProgramImageCommandService {

	// [임의] 사이에 끼워 넣을 여지를 두고 1000 단위로 매긴다
	private static final int SORT_STEP = 1000;

	private final ProgramRepository programRepository;
	private final ProgramMediaRepository mediaRepository;
	private final ProgramReader programReader;
	private final OperatorPermissionChecker permissionChecker;
	private final ProgramImageValidator imageValidator;
	private final ProgramEventRecorder eventRecorder;

	@ProgramTransactional
	public List<ProgramImageResponse> replaceImages(UUID programUuid, ReplaceProgramImagesRequest request,
		UUID operatorUuid) {
		Program program = programReader.getProgram(programUuid);
		permissionChecker.check(operatorUuid, UUID.fromString(program.getTempleUuid()), OperatorAction.PROGRAM_UPDATE);
		imageValidator.validate(request.items());
		// 판매 중인 프로그램은 이미지가 최소 1장 있어야 한다 (PRG-I-002)
		if (request.items().isEmpty() && program.getStatus() == ProgramStatus.ACTIVE) {
			throw new BusinessException(ProgramErrorCode.PROGRAM_IMAGE_REQUIRED);
		}
		Set<String> before = deleteImages(program);
		List<ProgramMedia> saved = mediaRepository.saveAll(toEntities(program, request, operatorUuid.toString()));
		recordMediaChanges(program, before, mediaUuidsOf(saved), operatorUuid);
		// 카탈로그가 새 대표 이미지를 받도록 프로그램 version 을 올린 뒤 ProgramUpserted 를 남긴다
		program.markImagesChanged(operatorUuid.toString());
		programRepository.flush();
		eventRecorder.recordProgramUpserted(program);
		return ProgramImageResponse.listOf(saved);
	}

	// 프로그램을 행째 지울 때 연결 행도 지운다. 부르는 쪽 트랜잭션 안에서 실행한다
	@ProgramTransactional
	public void detachAll(Program program, UUID operatorUuid) {
		recordMediaChanges(program, deleteImages(program), Set.of(), operatorUuid);
	}

	// 지금 연결된 행을 모두 지우고 그 mediaUuid 를 돌려준다. 같은 키를 다시 넣을 수 있게 바로 내보낸다
	private Set<String> deleteImages(Program program) {
		List<ProgramMedia> current = mediaRepository.findByProgramOrderBySortOrderAsc(program);
		mediaRepository.deleteAll(current);
		mediaRepository.flush();
		return mediaUuidsOf(current);
	}

	private static List<ProgramMedia> toEntities(Program program, ReplaceProgramImagesRequest request,
		String operatorUuid) {
		List<ProgramMedia> entities = new ArrayList<>();
		for (ReplaceProgramImagesRequest.Item item : request.items()) {
			entities.add(item.toEntity(program, (entities.size() + 1) * SORT_STEP, operatorUuid));
		}
		return entities;
	}

	private void recordMediaChanges(Program program, Set<String> before, Set<String> after, UUID operatorUuid) {
		List<String> attached = after.stream().filter(uuid -> !before.contains(uuid)).toList();
		List<String> detached = before.stream().filter(uuid -> !after.contains(uuid)).toList();
		if (!attached.isEmpty()) {
			eventRecorder.recordMediaAttached(program, attached, operatorUuid);
		}
		if (!detached.isEmpty()) {
			eventRecorder.recordMediaDetached(program, detached, operatorUuid);
		}
	}

	private static Set<String> mediaUuidsOf(List<ProgramMedia> media) {
		return media.stream().map(ProgramMedia::getMediaUuid).collect(Collectors.toSet());
	}
}
