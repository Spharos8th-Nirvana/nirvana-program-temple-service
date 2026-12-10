package com.nirvana.programtemple.temple.service;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.config.TempleTransactional;
import com.nirvana.programtemple.temple.dto.request.SaveStampDesignRequest;
import com.nirvana.programtemple.temple.dto.response.StampDesignResponse;
import com.nirvana.programtemple.temple.entity.StampDesign;
import com.nirvana.programtemple.temple.entity.StampDesignStatus;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;
import com.nirvana.programtemple.temple.repository.StampDesignRepository;
import com.nirvana.programtemple.temple.repository.TempleRepository;

import lombok.RequiredArgsConstructor;

// 스탬프 도안 초안 저장·수정·활성화 (#27)
// 도안은 바꿀 때마다 새 버전이고, 초안(DRAFT)으로 저장했다가 활성화해야 스탬프 발급에 쓰인다
// [권한] 도장 관련은 조회·등록·수정·활성화 모두 OWNER 전용이다 (12/10 결정). 직원에게 열 일이 없어 TEMPLE_UPDATE 로 확인한다
// 활성화할 때마다 StampTemplateActivated 를 outboxEvents 에 저장한다. passport 가 이걸로 도안 사본을 만든다
@Service
@RequiredArgsConstructor
public class StampDesignCommandService {

	private final StampDesignRepository stampDesignRepository;
	private final TempleRepository templeRepository;
	private final OperatorPermissionChecker permissionChecker;
	private final StampDesignEventRecorder eventRecorder;

	// 새 버전을 초안으로 저장한다
	@TempleTransactional
	public StampDesignResponse saveDraft(UUID templeUuid, SaveStampDesignRequest request, UUID operatorUuid) {
		permissionChecker.check(operatorUuid, templeUuid, OperatorAction.TEMPLE_UPDATE);
		Temple temple = getTempleLocked(templeUuid);
		validateMediaUnused(request.mediaUuid());

		int nextVersionNo = stampDesignRepository.findLastVersionNo(temple.getId()) + 1;
		StampDesign saved = stampDesignRepository.save(
			request.toEntity(temple.getId(), nextVersionNo, operatorUuid.toString()));
		return StampDesignResponse.of(saved, temple.getUuid());
	}

	// 초안만 고칠 수 있다. 활성화했거나 지난 버전은 새 초안으로 다시 저장한다
	@TempleTransactional
	public StampDesignResponse updateDraft(UUID templeUuid, UUID stampDesignUuid, SaveStampDesignRequest request,
		UUID operatorUuid) {
		permissionChecker.check(operatorUuid, templeUuid, OperatorAction.TEMPLE_UPDATE);
		Temple temple = getTempleLocked(templeUuid);
		StampDesign design = getDesign(temple, stampDesignUuid);
		validateDraft(design);
		if (!design.getMediaUuid().equalsIgnoreCase(request.mediaUuid().toString())) {
			validateMediaUnused(request.mediaUuid());
		}

		design.updateDraft(request.mediaUuid().toString(), request.name(), request.description(),
			request.changeReason(), operatorUuid.toString());
		return StampDesignResponse.of(design, temple.getUuid());
	}

	// 초안을 활성화하고, 있던 ACTIVE 는 같은 트랜잭션에서 DISABLED 로 바꾼다 (사찰당 ACTIVE 1개)
	// 이미 받은 스탬프는 당시 도안을 그대로 보관하므로 영향이 없다
	@TempleTransactional
	public StampDesignResponse activate(UUID templeUuid, UUID stampDesignUuid, UUID operatorUuid) {
		permissionChecker.check(operatorUuid, templeUuid, OperatorAction.TEMPLE_UPDATE);
		Temple temple = getTempleLocked(templeUuid);
		StampDesign design = getDesign(temple, stampDesignUuid);
		validateDraft(design);

		disableActive(temple.getId(), operatorUuid.toString());
		design.activate(operatorUuid.toString());
		eventRecorder.recordActivated(temple, design);
		return StampDesignResponse.of(design, temple.getUuid());
	}

	// 같은 사찰에 동시에 저장하면 버전 번호·활성 유니크 키가 부딪히므로 사찰 행을 쓰기 잠금으로 잡는다
	private Temple getTempleLocked(UUID templeUuid) {
		return templeRepository.findByUuidForVersionIncrement(templeUuid.toString())
			.orElseThrow(() -> new BusinessException(TempleErrorCode.TEMPLE_NOT_FOUND));
	}

	// 다른 사찰의 도안은 있는지도 알리지 않으려고 STAMP_DESIGN_NOT_FOUND 로 답한다
	private StampDesign getDesign(Temple temple, UUID stampDesignUuid) {
		return stampDesignRepository.findByUuidAndTempleId(stampDesignUuid.toString(), temple.getId())
			.orElseThrow(() -> new BusinessException(TempleErrorCode.STAMP_DESIGN_NOT_FOUND));
	}

	private void validateDraft(StampDesign design) {
		if (design.getStatus() != StampDesignStatus.DRAFT) {
			throw new BusinessException(TempleErrorCode.STAMP_DESIGN_NOT_DRAFT);
		}
	}

	// 한 번 도안에 쓴 이미지는 다른 버전에 다시 쓰지 않는다 (DDL 유니크 키)
	private void validateMediaUnused(UUID mediaUuid) {
		if (stampDesignRepository.existsByMediaUuid(mediaUuid.toString())) {
			throw new BusinessException(TempleErrorCode.STAMP_DESIGN_MEDIA_ALREADY_USED);
		}
	}

	// 새 ACTIVE 로 바꾸기 전에 먼저 반영해야 "사찰당 ACTIVE 1개" 유니크 키에 걸리지 않는다
	// 💡 JPA flush 시점
	private void disableActive(Long templeId, String operatorUuid) {
		stampDesignRepository.findByTempleIdAndStatus(templeId, StampDesignStatus.ACTIVE)
			.ifPresent(active -> {
				active.disable(operatorUuid);
				stampDesignRepository.flush();
			});
	}
}
