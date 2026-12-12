package com.nirvana.programtemple.temple.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.request.CursorQuery;
import com.nirvana.programtemple.common.request.CursorWindow;
import com.nirvana.programtemple.common.request.PageQuery;
import com.nirvana.programtemple.common.response.CursorResponse;
import com.nirvana.programtemple.common.response.PageResponse;
import com.nirvana.programtemple.temple.config.TempleTransactional;
import com.nirvana.programtemple.temple.dto.request.AdminTempleSearchRequest;
import com.nirvana.programtemple.temple.dto.request.TempleCursor;
import com.nirvana.programtemple.temple.dto.request.TempleSearchRequest;
import com.nirvana.programtemple.temple.dto.request.TempleSort;
import com.nirvana.programtemple.temple.dto.response.MyTempleBusinessResponse;
import com.nirvana.programtemple.temple.dto.response.MyTempleResponse;
import com.nirvana.programtemple.temple.dto.response.TempleDetailResponse;
import com.nirvana.programtemple.temple.dto.response.TempleSummaryResponse;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.entity.TempleStatus;
import com.nirvana.programtemple.temple.repository.BusinessApprovalRequestRepository;
import com.nirvana.programtemple.temple.repository.TempleRepository;

import lombok.RequiredArgsConstructor;

// 사찰 조회. 일반 사용자는 공개 상태만, 관리자는 모든 상태, 운영자는 내 사찰을 본다
@Service
@RequiredArgsConstructor
@TempleTransactional(readOnly = true)
public class TempleQueryService {

	// [임의] 관리자 목록은 최근 등록 순
	private static final Sort ADMIN_LIST_SORT = Sort.by(Sort.Direction.DESC, "id");

	private final TempleRepository templeRepository;
	private final TempleReader templeReader;
	private final TempleInternalService templeInternalService;
	private final OperatorPermissionChecker permissionChecker;
	private final TempleImageReader imageReader;
	private final BusinessApprovalRequestRepository approvalRequestRepository;

	public TempleDetailResponse getPublicTemple(UUID templeUuid) {
		return toDetail(templeReader.getPublicTemple(templeUuid));
	}

	// 무한 스크롤 목록 (#144). 마지막으로 준 사찰 다음부터 읽고, 전체 건수는 세지 않는다
	public CursorResponse<TempleSummaryResponse> listPublicTemples(TempleSearchRequest condition,
		CursorQuery cursorQuery) {
		TempleSort sort = condition.sort();
		TempleCursor cursor = TempleCursor.decode(cursorQuery.cursor(), sort);
		CursorWindow window = CursorWindow.of(cursor == null ? 0 : cursor.served(), cursorQuery.size());
		if (window.exhausted()) {
			return CursorResponse.last(List.of());
		}
		// 다음 묶음이 있는지 알려고 한 건 더 읽는다
		List<Temple> fetched = templeRepository.searchTemplesAfter(condition.region(), condition.keywordPattern(),
			TempleStatus.PUBLIC_STATUSES, cursor == null ? null : cursor.lastName(),
			cursor == null ? null : cursor.lastId(), sort.nameDescending(),
			PageRequest.of(0, window.fetchSize(), sort.getSort()));
		List<Temple> temples = window.trim(fetched);
		List<TempleSummaryResponse> content = toSummaries(temples);
		if (!window.hasNext(fetched.size())) {
			return CursorResponse.last(content);
		}
		Temple last = temples.getLast();
		return CursorResponse.next(content,
			new TempleCursor(sort, last.getName(), last.getId(), window.nextServed()).encode());
	}

	public TempleDetailResponse getTemple(UUID templeUuid) {
		return toDetail(templeReader.getTemple(templeUuid));
	}

	public PageResponse<TempleSummaryResponse> listTemples(AdminTempleSearchRequest condition, PageQuery pageQuery) {
		return toSummaryPage(
			templeRepository.searchTemples(condition.region(), condition.keywordPattern(), condition.statuses(),
				pageQuery.toPageable(ADMIN_LIST_SORT)));
	}

	// 운영자용 내 사찰 (TEM-Q-008). 상태와 상관없이 보고, 읽기 전용 사업자 정보를 함께 준다 (#73)
	public MyTempleResponse getMyTemple(UUID operatorUuid) {
		UUID templeUuid = templeInternalService.getMyTempleUuid(operatorUuid);
		permissionChecker.check(operatorUuid, templeUuid, OperatorAction.TEMPLE_READ);
		Temple temple = templeReader.getTemple(templeUuid);
		return MyTempleResponse.of(toDetail(temple), toBusiness(temple));
	}

	// 사찰에 연결된 승인 건. 연결이 없거나 건이 없으면 null
	private MyTempleBusinessResponse toBusiness(Temple temple) {
		if (temple.getBusinessApprovalRequestUuid() == null) {
			return null;
		}
		return approvalRequestRepository.findByUuid(temple.getBusinessApprovalRequestUuid())
			.map(MyTempleBusinessResponse::from)
			.orElse(null);
	}

	private TempleDetailResponse toDetail(Temple temple) {
		return TempleDetailResponse.from(temple, imageReader.listOf(temple));
	}

	// 목록 카드의 대표 이미지는 페이지 전체를 한 번에 읽는다 (사찰마다 따로 읽지 않는다)
	private PageResponse<TempleSummaryResponse> toSummaryPage(Page<Temple> temples) {
		Map<Long, String> thumbnailUrls = imageReader.thumbnailUrlsOf(temples.getContent());
		return PageResponse.of(temples, temple -> TempleSummaryResponse.from(temple, thumbnailUrls.get(temple.getId())));
	}

	private List<TempleSummaryResponse> toSummaries(List<Temple> temples) {
		Map<Long, String> thumbnailUrls = imageReader.thumbnailUrlsOf(temples);
		return temples.stream()
			.map(temple -> TempleSummaryResponse.from(temple, thumbnailUrls.get(temple.getId())))
			.toList();
	}
}
