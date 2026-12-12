package com.nirvana.programtemple.temple.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.CommonErrorCode;
import com.nirvana.programtemple.common.request.CursorQuery;
import com.nirvana.programtemple.common.response.CursorResponse;
import com.nirvana.programtemple.temple.dto.request.TempleCursor;
import com.nirvana.programtemple.temple.dto.request.TempleSearchRequest;
import com.nirvana.programtemple.temple.dto.request.TempleSort;
import com.nirvana.programtemple.temple.dto.response.MyTempleResponse;
import com.nirvana.programtemple.temple.dto.response.TempleDetailResponse;
import com.nirvana.programtemple.temple.dto.response.TempleSummaryResponse;
import com.nirvana.programtemple.temple.entity.BusinessApprovalRequest;
import com.nirvana.programtemple.temple.entity.RegistrationType;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.entity.TempleStatus;
import com.nirvana.programtemple.temple.repository.BusinessApprovalRequestRepository;
import com.nirvana.programtemple.temple.repository.TempleRepository;

@ExtendWith(MockitoExtension.class)
class TempleQueryServiceTest {

	private static final UUID OPERATOR_UUID = UUID.randomUUID();

	@Mock
	private TempleRepository templeRepository;

	@Mock
	private TempleReader templeReader;

	@Mock
	private TempleInternalService templeInternalService;

	@Mock
	private OperatorPermissionChecker permissionChecker;

	@Mock
	private TempleImageReader imageReader;

	@Mock
	private BusinessApprovalRequestRepository approvalRequestRepository;

	@InjectMocks
	private TempleQueryService queryService;

	@Test
	void getMyTemple_withApprovedBusiness_includesReadOnlyBusinessInfo() {
		BusinessApprovalRequest approval = BusinessApprovalRequest.builder()
			.operatorUuid(OPERATOR_UUID.toString())
			.registrationType(RegistrationType.BUSINESS)
			.registrationNumber("123-45-67890")
			.businessName("테스트 사찰")
			.representativeName("대표")
			.certificateMediaUuid("11111111-1111-1111-1111-111111111111")
			.build();
		Temple temple = temple(approval.getUuid());
		UUID templeUuid = UUID.fromString(temple.getUuid());
		given(templeInternalService.getMyTempleUuid(OPERATOR_UUID)).willReturn(templeUuid);
		given(templeReader.getTemple(templeUuid)).willReturn(temple);
		given(imageReader.listOf(temple)).willReturn(List.of());
		given(approvalRequestRepository.findByUuid(approval.getUuid())).willReturn(Optional.of(approval));

		MyTempleResponse response = queryService.getMyTemple(OPERATOR_UUID);

		verify(permissionChecker).check(OPERATOR_UUID, templeUuid, OperatorAction.TEMPLE_READ);
		assertThat(response.templeUuid()).isEqualTo(temple.getUuid());
		assertThat(response.business().registrationType()).isEqualTo(RegistrationType.BUSINESS);
		assertThat(response.business().registrationNumber()).isEqualTo("123-45-67890");
		assertThat(response.business().certificateMediaUuid()).isEqualTo("11111111-1111-1111-1111-111111111111");
	}

	@Test
	void getMyTemple_withoutLinkedApproval_returnsNullBusiness() {
		Temple temple = temple(null);
		UUID templeUuid = UUID.fromString(temple.getUuid());
		given(templeInternalService.getMyTempleUuid(OPERATOR_UUID)).willReturn(templeUuid);
		given(templeReader.getTemple(templeUuid)).willReturn(temple);
		given(imageReader.listOf(temple)).willReturn(List.of());

		MyTempleResponse response = queryService.getMyTemple(OPERATOR_UUID);

		assertThat(response.business()).isNull();
	}

	@Test
	void getMyTemple_whenApprovalRowMissing_returnsNullBusiness() {
		Temple temple = temple(UUID.randomUUID().toString());
		UUID templeUuid = UUID.fromString(temple.getUuid());
		given(templeInternalService.getMyTempleUuid(OPERATOR_UUID)).willReturn(templeUuid);
		given(templeReader.getTemple(templeUuid)).willReturn(temple);
		given(imageReader.listOf(temple)).willReturn(List.of());
		given(approvalRequestRepository.findByUuid(temple.getBusinessApprovalRequestUuid()))
			.willReturn(Optional.empty());

		assertThat(queryService.getMyTemple(OPERATOR_UUID).business()).isNull();
	}

	// TEM-U-005: 공개·관리자가 쓰는 응답에는 사업자 정보 칸 자체가 없어야 한다
	@Test
	void publicResponses_haveNoBusinessField() {
		assertThat(componentNames(TempleDetailResponse.class)).doesNotContain("business");
		assertThat(componentNames(TempleSummaryResponse.class)).doesNotContain("business");
	}

	@Test
	void summaryResponse_includesCoordinates() {
		Temple temple = temple(null);

		TempleSummaryResponse response = TempleSummaryResponse.from(temple, null);

		assertThat(response.latitude()).isEqualByComparingTo("37.5665");
		assertThat(response.longitude()).isEqualByComparingTo("126.9780");
	}

	private static List<String> componentNames(Class<? extends Record> type) {
		return Arrays.stream(type.getRecordComponents()).map(RecordComponent::getName).toList();
	}

	// #144: 커서의 이름·id 다음부터 size+1 건을 읽고, 남으면 마지막 사찰로 다음 커서를 만든다
	@Test
	void listPublicTemples_withCursor_readsAfterCursorAndReturnsNext() {
		String cursor = new TempleCursor(TempleSort.NAME_DESC, "용주사", 3L, 20).encode();
		Temple first = temple(null);
		Temple second = temple(null);
		ReflectionTestUtils.setField(second, "id", 9L);
		given(templeRepository.searchTemplesAfter(eq("11"), isNull(), eq(TempleStatus.PUBLIC_STATUSES),
			eq("용주사"), eq(3L), eq(true), any(Pageable.class))).willReturn(List.of(first, second));
		given(imageReader.thumbnailUrlsOf(List.of(first))).willReturn(Map.of());

		CursorResponse<TempleSummaryResponse> page = queryService.listPublicTemples(
			new TempleSearchRequest("11", null, TempleSort.NAME_DESC), new CursorQuery(cursor, 1));

		assertThat(page.content()).hasSize(1);
		assertThat(page.hasNext()).isTrue();
		assertThat(TempleCursor.decode(page.nextCursor(), TempleSort.NAME_DESC))
			.isEqualTo(new TempleCursor(TempleSort.NAME_DESC, "테스트 사찰", 7L, 21));
	}

	// #144: 다른 정렬로 만든 커서는 위치가 맞지 않아 400
	@Test
	void listPublicTemples_cursorOfOtherSort_rejected() {
		String cursor = new TempleCursor(TempleSort.NAME_ASC, "용주사", 3L, 20).encode();

		assertThatThrownBy(() -> queryService.listPublicTemples(
			new TempleSearchRequest(null, null, TempleSort.NAME_DESC), new CursorQuery(cursor, 20)))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(CommonErrorCode.INVALID_REQUEST);
	}

	private static Temple temple(String approvalRequestUuid) {
		Temple temple = Temple.builder()
			.name("테스트 사찰")
			.region("11")
			.postalCode("00000")
			.address("테스트 주소")
			.latitude(new BigDecimal("37.5665"))
			.longitude(new BigDecimal("126.9780"))
			.contactNumber("000-0000-0000")
			.businessApprovalRequestUuid(approvalRequestUuid)
			.createdBy(OPERATOR_UUID.toString())
			.build();
		ReflectionTestUtils.setField(temple, "id", 7L);
		return temple;
	}
}
