package com.nirvana.programtemple.temple.service;

import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.request.PageQuery;
import com.nirvana.programtemple.common.response.PageResponse;
import com.nirvana.programtemple.temple.config.TempleTransactional;
import com.nirvana.programtemple.temple.dto.request.AdminTempleSearchRequest;
import com.nirvana.programtemple.temple.dto.request.TempleSearchRequest;
import com.nirvana.programtemple.temple.dto.response.TempleDetailResponse;
import com.nirvana.programtemple.temple.dto.response.TempleSummaryResponse;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.entity.TempleStatus;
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

	public TempleDetailResponse getPublicTemple(UUID templeUuid) {
		return toDetail(templeReader.getPublicTemple(templeUuid));
	}

	public PageResponse<TempleSummaryResponse> listPublicTemples(TempleSearchRequest condition, PageQuery pageQuery) {
		return toSummaryPage(
			templeRepository.searchTemples(condition.region(), condition.keywordPattern(), TempleStatus.PUBLIC_STATUSES,
				pageQuery.toPageable(condition.sort().getSort())));
	}

	public TempleDetailResponse getTemple(UUID templeUuid) {
		return toDetail(templeReader.getTemple(templeUuid));
	}

	public PageResponse<TempleSummaryResponse> listTemples(AdminTempleSearchRequest condition, PageQuery pageQuery) {
		return toSummaryPage(
			templeRepository.searchTemples(condition.region(), condition.keywordPattern(), condition.statuses(),
				pageQuery.toPageable(ADMIN_LIST_SORT)));
	}

	// 운영자용 내 사찰 (TEM-Q-008). 상태와 상관없이 본다
	public TempleDetailResponse getMyTemple(UUID operatorUuid) {
		UUID templeUuid = templeInternalService.getMyTempleUuid(operatorUuid);
		permissionChecker.check(operatorUuid, templeUuid, OperatorAction.TEMPLE_READ);
		return toDetail(templeReader.getTemple(templeUuid));
	}

	private TempleDetailResponse toDetail(Temple temple) {
		return TempleDetailResponse.from(temple, imageReader.listOf(temple));
	}

	// 목록 카드의 대표 이미지는 페이지 전체를 한 번에 읽는다 (사찰마다 따로 읽지 않는다)
	private PageResponse<TempleSummaryResponse> toSummaryPage(Page<Temple> temples) {
		Map<Long, String> thumbnailUrls = imageReader.thumbnailUrlsOf(temples.getContent());
		return PageResponse.of(temples, temple -> TempleSummaryResponse.from(temple, thumbnailUrls.get(temple.getId())));
	}
}
