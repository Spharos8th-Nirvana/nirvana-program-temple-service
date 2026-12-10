package com.nirvana.programtemple.temple.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.CommonErrorCode;
import com.nirvana.programtemple.common.exception.ErrorCode;
import com.nirvana.programtemple.temple.dto.request.AdminChangeTempleStatusRequest;
import com.nirvana.programtemple.temple.dto.request.ChangeTempleStatusRequest;
import com.nirvana.programtemple.temple.dto.request.CreateTempleRequest;
import com.nirvana.programtemple.temple.dto.request.UpdateTempleRequest;
import com.nirvana.programtemple.temple.dto.response.TempleDetailResponse;
import com.nirvana.programtemple.temple.entity.BusinessApprovalRequest;
import com.nirvana.programtemple.temple.entity.RegistrationType;
import com.nirvana.programtemple.temple.entity.StatusChangerType;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.entity.TempleStatus;
import com.nirvana.programtemple.temple.entity.TempleStatusHistory;
import com.nirvana.programtemple.temple.event.TempleChanged;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;
import com.nirvana.programtemple.temple.repository.TempleRepository;
import com.nirvana.programtemple.temple.repository.TempleStatusHistoryRepository;

@ExtendWith(MockitoExtension.class)
class TempleCommandServiceTest {

	private static final UUID OPERATOR_UUID = UUID.randomUUID();
	private static final UUID ADMIN_UUID = UUID.randomUUID();
	private static final String REGION_SEOUL = "11";

	@Mock
	private TempleRepository templeRepository;

	@Mock
	private TempleStatusHistoryRepository statusHistoryRepository;

	@Mock
	private TempleReader templeReader;

	@Mock
	private RegionValidator regionValidator;

	@Mock
	private TempleUsageValidator usageValidator;

	@Mock
	private BusinessApprovalReader approvalReader;

	@Mock
	private OperatorPermissionChecker permissionChecker;

	@Mock
	private ApplicationEventPublisher eventPublisher;

	@Mock
	private TempleEventRecorder eventRecorder;

	@Mock
	private TempleImageReader imageReader;

	@InjectMocks
	private TempleCommandService templeCommandService;

	@Test
	void createTemple_startsAsPreparingAndRecordsHistory() {
		given(approvalReader.getApprovedOf(OPERATOR_UUID)).willReturn(approvedRequest());
		given(templeRepository.countByBusinessSourceUuid(anyString())).willReturn(0L);
		given(templeRepository.save(any(Temple.class))).willAnswer(invocation -> persisted(invocation.getArgument(0)));

		TempleDetailResponse response = templeCommandService.createTemple(createRequest(), OPERATOR_UUID);

		assertThat(response.status()).isEqualTo(TempleStatus.PREPARING);
		assertThat(response.createdAt()).isNotNull();
		verify(statusHistoryRepository).save(any(TempleStatusHistory.class));
		// Member 가 OWNER 소속을 만들 TempleUpserted 를 같은 트랜잭션의 outbox 에 남긴다 (#37)
		verify(eventRecorder).recordUpserted(any(Temple.class));
	}

	@Test
	void createTemple_rejectsUnusableRegion() {
		willThrow(new BusinessException(TempleErrorCode.INVALID_REGION))
			.given(regionValidator).validateUsable(REGION_SEOUL);

		assertErrorCode(() -> templeCommandService.createTemple(createRequest(), OPERATOR_UUID),
			TempleErrorCode.INVALID_REGION);
		verify(templeRepository, never()).save(any());
	}

	@Test
	void createTemple_rejectsAlreadyUsedBusinessSource() {
		given(approvalReader.getApprovedOf(OPERATOR_UUID)).willReturn(approvedRequest());
		given(templeRepository.countByBusinessSourceUuid(anyString())).willReturn(1L);

		assertErrorCode(() -> templeCommandService.createTemple(createRequest(), OPERATOR_UUID),
			TempleErrorCode.TEMPLE_ALREADY_REGISTERED);
		verify(templeRepository, never()).save(any());
	}

	@Test
	void updateTemple_changesOnlyGivenFields() {
		Temple temple = existingTemple();
		given(templeReader.getTemple(any())).willReturn(temple);
		UpdateTempleRequest request = new UpdateTempleRequest("새 이름", null, null, null, null, null, null,
			null, null, null, 30);

		TempleDetailResponse response = templeCommandService.updateTemple(UUID.randomUUID(), request, OPERATOR_UUID);

		assertThat(response.name()).isEqualTo("새 이름");
		assertThat(response.address()).isEqualTo(temple.getAddress());
		assertThat(response.maxConcurrentCapacity()).isEqualTo(30);
		assertThat(temple.getUpdatedBy()).isEqualTo(OPERATOR_UUID.toString());
		// 바뀐 한도를 프로그램 쪽 templeGates 사본이 받을 수 있게 알린다 (#22)
		verify(eventPublisher).publishEvent(
			new TempleChanged(temple.getUuid(), "새 이름", "PREPARING", false, 30, 0));
	}

	@Test
	void changeTempleStatus_recordsHistoryOnlyWhenChanged() {
		Temple temple = existingTemple();
		given(templeReader.getTemple(any())).willReturn(temple);

		templeCommandService.changeTempleStatus(UUID.randomUUID(),
			new ChangeTempleStatusRequest(TempleStatus.PREPARING, null), OPERATOR_UUID);
		verify(statusHistoryRepository, never()).save(any());
		verify(eventPublisher, never()).publishEvent(any(Object.class));

		templeCommandService.changeTempleStatus(UUID.randomUUID(),
			new ChangeTempleStatusRequest(TempleStatus.ACTIVE, "사유"), OPERATOR_UUID);
		assertThat(temple.getStatus()).isEqualTo(TempleStatus.ACTIVE);
		verify(statusHistoryRepository).save(any(TempleStatusHistory.class));
		verify(eventPublisher).publishEvent(any(TempleChanged.class));
		verify(eventRecorder).recordUpserted(temple);
		verify(eventRecorder).recordStatusChanged(temple, TempleStatus.PREPARING, StatusChangerType.OWNER, "사유");
	}

	@Test
	void changeTempleStatusByAdmin_deactivatesWithAdminHistoryAndEvents() {
		Temple temple = activeTemple();
		given(templeReader.getTemple(any())).willReturn(temple);

		templeCommandService.changeTempleStatusByAdmin(UUID.randomUUID(),
			new AdminChangeTempleStatusRequest(TempleStatus.INACTIVE, "운영 정책 위반"), ADMIN_UUID);

		assertThat(temple.getStatus()).isEqualTo(TempleStatus.INACTIVE);
		assertThat(temple.getUpdatedBy()).isEqualTo(ADMIN_UUID.toString());
		ArgumentCaptor<TempleStatusHistory> history = ArgumentCaptor.forClass(TempleStatusHistory.class);
		verify(statusHistoryRepository).save(history.capture());
		assertThat(ReflectionTestUtils.getField(history.getValue(), "changedByType")).isEqualTo(StatusChangerType.ADMIN);
		assertThat(ReflectionTestUtils.getField(history.getValue(), "changedBy")).isEqualTo(ADMIN_UUID.toString());
		verify(eventRecorder).recordUpserted(temple);
		verify(eventRecorder).recordStatusChanged(temple, TempleStatus.ACTIVE, StatusChangerType.ADMIN, "운영 정책 위반");
		verify(eventPublisher).publishEvent(any(TempleChanged.class));
	}

	// 관리자는 진행 중 예약이나 판매 중 프로그램이 있어도 일시 중지할 수 있다
	@Test
	void changeTempleStatusByAdmin_skipsUsageValidation() {
		given(templeReader.getTemple(any())).willReturn(activeTemple());

		templeCommandService.changeTempleStatusByAdmin(UUID.randomUUID(),
			new AdminChangeTempleStatusRequest(TempleStatus.INACTIVE, "사유"), ADMIN_UUID);

		verifyNoInteractions(usageValidator);
	}

	@ParameterizedTest
	@EnumSource(value = TempleStatus.class, names = {"ACTIVE", "CLOSED", "PREPARING"})
	void changeTempleStatusByAdmin_allowsOnlyInactive(TempleStatus target) {
		assertErrorCode(() -> templeCommandService.changeTempleStatusByAdmin(UUID.randomUUID(),
			new AdminChangeTempleStatusRequest(target, "사유"), ADMIN_UUID), TempleErrorCode.ADMIN_STATUS_NOT_ALLOWED);
		verify(statusHistoryRepository, never()).save(any());
	}

	@Test
	void changeTempleStatusByAdmin_whenAlreadyInactive_doesNothing() {
		Temple temple = activeTemple();
		temple.changeStatus(TempleStatus.INACTIVE, ADMIN_UUID.toString());
		given(templeReader.getTemple(any())).willReturn(temple);

		templeCommandService.changeTempleStatusByAdmin(UUID.randomUUID(),
			new AdminChangeTempleStatusRequest(TempleStatus.INACTIVE, "사유"), ADMIN_UUID);

		verify(statusHistoryRepository, never()).save(any());
		verify(eventRecorder, never()).recordStatusChanged(any(), any(), any(), any());
	}

	@Test
	void updateTemple_rejectsOperatorOfAnotherTemple() {
		UUID templeUuid = UUID.randomUUID();
		willThrow(new BusinessException(CommonErrorCode.FORBIDDEN))
			.given(permissionChecker).check(OPERATOR_UUID, templeUuid, OperatorAction.TEMPLE_UPDATE);
		UpdateTempleRequest request = new UpdateTempleRequest("새 이름", null, null, null, null, null, null,
			null, null, null, null);

		assertErrorCode(() -> templeCommandService.updateTemple(templeUuid, request, OPERATOR_UUID),
			CommonErrorCode.FORBIDDEN);
		verify(templeReader, never()).getTemple(any());
	}

	@Test
	void changeTempleStatus_rejectsOperatorOfAnotherTemple() {
		UUID templeUuid = UUID.randomUUID();
		willThrow(new BusinessException(CommonErrorCode.FORBIDDEN))
			.given(permissionChecker).check(OPERATOR_UUID, templeUuid, OperatorAction.TEMPLE_STATUS_UPDATE);

		assertErrorCode(() -> templeCommandService.changeTempleStatus(templeUuid,
			new ChangeTempleStatusRequest(TempleStatus.CLOSED, null), OPERATOR_UUID), CommonErrorCode.FORBIDDEN);
		verify(statusHistoryRepository, never()).save(any());
	}

	@Test
	void changeTempleStatus_rejectsReopeningClosedTemple() {
		Temple temple = existingTemple();
		given(templeReader.getTemple(any())).willReturn(temple);
		templeCommandService.changeTempleStatus(UUID.randomUUID(),
			new ChangeTempleStatusRequest(TempleStatus.CLOSED, null), OPERATOR_UUID);

		assertErrorCode(() -> templeCommandService.changeTempleStatus(UUID.randomUUID(),
			new ChangeTempleStatusRequest(TempleStatus.ACTIVE, "사유"), OPERATOR_UUID),
			TempleErrorCode.INVALID_TEMPLE_STATUS_TRANSITION);
	}

	@Test
	void changeTempleStatus_keepsStatusWhenUsageCheckFails() {
		Temple temple = existingTemple();
		given(templeReader.getTemple(any())).willReturn(temple);
		willThrow(new BusinessException(TempleErrorCode.TEMPLE_HAS_ACTIVE_BOOKINGS))
			.given(usageValidator).validateStatusChange(any(), any(), any());

		assertErrorCode(() -> templeCommandService.changeTempleStatus(UUID.randomUUID(),
			new ChangeTempleStatusRequest(TempleStatus.CLOSED, null), OPERATOR_UUID),
			TempleErrorCode.TEMPLE_HAS_ACTIVE_BOOKINGS);
		verify(statusHistoryRepository, never()).save(any());
	}

	@Test
	void createTemple_rejectsOperatorWithoutApproval() {
		willThrow(new BusinessException(TempleErrorCode.BUSINESS_NOT_APPROVED))
			.given(approvalReader).getApprovedOf(OPERATOR_UUID);

		assertErrorCode(() -> templeCommandService.createTemple(createRequest(), OPERATOR_UUID),
			TempleErrorCode.BUSINESS_NOT_APPROVED);
		verify(templeRepository, never()).save(any());
	}

	private static BusinessApprovalRequest approvedRequest() {
		BusinessApprovalRequest request = BusinessApprovalRequest.builder()
			.operatorUuid(OPERATOR_UUID.toString())
			.registrationType(RegistrationType.BUSINESS)
			.registrationNumber("1234567890")
			.businessName("테스트 사찰")
			.representativeName("홍길동")
			.openingDate(LocalDate.of(2020, 1, 1))
			.build();
		request.approve(UUID.randomUUID().toString());
		return request;
	}

	private static CreateTempleRequest createRequest() {
		return new CreateTempleRequest("테스트 사찰", REGION_SEOUL, "00000", "테스트 주소", null, null, null,
			"000-0000-0000", null, null, null);
	}

	private static Temple existingTemple() {
		return persisted(createRequest().toEntity(OPERATOR_UUID.toString(), UUID.randomUUID().toString()));
	}

	private static Temple activeTemple() {
		Temple temple = existingTemple();
		temple.changeStatus(TempleStatus.ACTIVE, OPERATOR_UUID.toString());
		return temple;
	}

	private static Temple persisted(Temple temple) {
		ReflectionTestUtils.invokeMethod(temple, "onCreate");
		return temple;
	}

	private static void assertErrorCode(Runnable action, ErrorCode expected) {
		assertThatThrownBy(action::run)
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(expected);
	}
}
