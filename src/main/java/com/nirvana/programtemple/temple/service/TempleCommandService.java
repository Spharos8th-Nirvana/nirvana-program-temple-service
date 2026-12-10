package com.nirvana.programtemple.temple.service;

import java.util.List;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.config.TempleTransactional;
import com.nirvana.programtemple.temple.dto.request.AdminChangeTempleStatusRequest;
import com.nirvana.programtemple.temple.dto.request.ChangeTempleStatusRequest;
import com.nirvana.programtemple.temple.dto.request.CreateTempleRequest;
import com.nirvana.programtemple.temple.dto.request.UpdateTempleRequest;
import com.nirvana.programtemple.temple.dto.response.TempleDetailResponse;
import com.nirvana.programtemple.temple.entity.StatusChangerType;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.entity.TempleStatus;
import com.nirvana.programtemple.temple.entity.TempleStatusHistory;
import com.nirvana.programtemple.temple.event.TempleChanged;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;
import com.nirvana.programtemple.temple.repository.TempleRepository;
import com.nirvana.programtemple.temple.repository.TempleStatusHistoryRepository;

import lombok.RequiredArgsConstructor;

// 사찰 등록·수정·상태 변경·삭제
// [권한] 수정·상태 변경·삭제는 OperatorPermissionChecker 로 확인한다. 지금은 사찰 등록자(OWNER)만 통과 (#24)
// 등록·수정은 TempleUpserted, 상태 변경은 TempleStatusChanged 를 같은 트랜잭션의 outboxEvents 에 저장한다 (#37, #55)
// [미구현] Kafka 발행기가 없어 outbox 에 쌓이기만 한다. 그 전까지 프로그램 쪽 templeGates 사본은 앱 안 이벤트(TempleChanged)로 맞춘다 (#22)
@Service
@RequiredArgsConstructor
public class TempleCommandService {

	private final TempleRepository templeRepository;
	private final TempleStatusHistoryRepository statusHistoryRepository;
	private final TempleReader templeReader;
	private final RegionValidator regionValidator;
	private final TempleUsageValidator usageValidator;
	private final BusinessApprovalReader approvalReader;
	private final OperatorPermissionChecker permissionChecker;
	private final ApplicationEventPublisher eventPublisher;
	private final TempleEventRecorder eventRecorder;
	private final TempleImageReader imageReader;

	@TempleTransactional
	public TempleDetailResponse createTemple(CreateTempleRequest request, UUID operatorUuid) {
		regionValidator.validateUsable(request.region());
		// 사업자 승인을 받은 운영자만 등록한다. 승인 신청 1건당 사찰 1곳
		String approvalRequestUuid = approvalReader.getApprovedOf(operatorUuid).getUuid();
		validateBusinessSourceUnused(approvalRequestUuid);

		Temple temple = templeRepository.save(request.toEntity(operatorUuid.toString(), approvalRequestUuid));
		statusHistoryRepository.save(
			TempleStatusHistory.byOwner(temple.getId(), null, temple.getStatus(), operatorUuid.toString()));
		eventRecorder.recordUpserted(temple);
		eventPublisher.publishEvent(TempleChanged.from(temple));
		// 방금 만든 사찰은 이미지가 없다
		return TempleDetailResponse.from(temple, List.of());
	}

	@TempleTransactional
	public TempleDetailResponse updateTemple(UUID templeUuid, UpdateTempleRequest request, UUID operatorUuid) {
		permissionChecker.check(operatorUuid, templeUuid, OperatorAction.TEMPLE_UPDATE);
		Temple temple = templeReader.getTemple(templeUuid);
		if (request.region() != null) {
			regionValidator.validateUsable(request.region());
		}
		temple.updateInfo(request.toChange(), operatorUuid.toString());
		// 응답에 새 updatedAt 을 담으려고 변경을 바로 내보낸다
		templeRepository.flush();
		eventRecorder.recordUpserted(temple);
		eventPublisher.publishEvent(TempleChanged.from(temple));
		return toDetail(temple);
	}

	// 같은 상태로 바꾸는 요청은 아무것도 하지 않는다 (이력도 남기지 않는다)
	@TempleTransactional
	public TempleDetailResponse changeTempleStatus(UUID templeUuid, ChangeTempleStatusRequest request,
		UUID operatorUuid) {
		permissionChecker.check(operatorUuid, templeUuid, OperatorAction.TEMPLE_STATUS_UPDATE);
		Temple temple = templeReader.getTemple(templeUuid);
		TempleStatus previousStatus = temple.getStatus();
		TempleStatus newStatus = request.status();
		if (previousStatus == newStatus) {
			return toDetail(temple);
		}
		// 전이 규칙은 엔티티가, 다른 도메인 조건은 usageValidator 가 확인한다
		temple.changeStatus(newStatus, operatorUuid.toString());
		usageValidator.validateStatusChange(templeUuid, previousStatus, newStatus);

		statusHistoryRepository.save(
			TempleStatusHistory.byOwner(temple.getId(), previousStatus, newStatus, operatorUuid.toString()));
		templeRepository.flush();
		// 통합본 7·19번: 상태가 바뀌면 현재 상태 전체(7번)와 변경 알림(19번)을 같은 sourceVersion 으로 저장한다
		eventRecorder.recordUpserted(temple);
		eventRecorder.recordStatusChanged(temple, previousStatus, StatusChangerType.OWNER, request.reason());
		eventPublisher.publishEvent(TempleChanged.from(temple));
		return toDetail(temple);
	}

	// 플랫폼 관리자가 사찰을 일시 중지(INACTIVE)한다. 어떤 경우에 바꿀지는 운영 정책(사람)이 정한다 (MEM-22)
	// 진행 중 예약·판매 중 프로그램은 확인하지 않고 기존 예약도 취소하지 않는다
	// [권한] 요청자가 ADMIN 계정 유형인지는 컨트롤러에서 확인한다. SUPER_ADMIN 세부 역할은 확인하지 않는다
	@TempleTransactional
	public TempleDetailResponse changeTempleStatusByAdmin(UUID templeUuid, AdminChangeTempleStatusRequest request,
		UUID adminUuid) {
		if (request.status() != TempleStatus.INACTIVE) {
			throw new BusinessException(TempleErrorCode.ADMIN_STATUS_NOT_ALLOWED);
		}
		Temple temple = templeReader.getTemple(templeUuid);
		TempleStatus previousStatus = temple.getStatus();
		if (previousStatus == request.status()) {
			return toDetail(temple);
		}
		temple.changeStatus(request.status(), adminUuid.toString());

		statusHistoryRepository.save(
			TempleStatusHistory.byAdmin(temple.getId(), previousStatus, request.status(), adminUuid.toString()));
		templeRepository.flush();
		eventRecorder.recordUpserted(temple);
		eventRecorder.recordStatusChanged(temple, previousStatus, StatusChangerType.ADMIN, request.reason());
		eventPublisher.publishEvent(TempleChanged.from(temple));
		return toDetail(temple);
	}

	private TempleDetailResponse toDetail(Temple temple) {
		return TempleDetailResponse.from(temple, imageReader.listOf(temple));
	}

	private void validateBusinessSourceUnused(String businessSourceUuid) {
		if (templeRepository.countByBusinessSourceUuid(businessSourceUuid) > 0) {
			throw new BusinessException(TempleErrorCode.TEMPLE_ALREADY_REGISTERED);
		}
	}
}
