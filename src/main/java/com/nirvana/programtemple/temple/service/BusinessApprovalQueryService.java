package com.nirvana.programtemple.temple.service;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.request.PageQuery;
import com.nirvana.programtemple.common.response.PageResponse;
import com.nirvana.programtemple.temple.config.TempleTransactional;
import com.nirvana.programtemple.temple.dto.request.AdminBusinessApprovalSearchRequest;
import com.nirvana.programtemple.temple.dto.response.BusinessApprovalResponse;
import com.nirvana.programtemple.temple.entity.BusinessApprovalRequest;
import com.nirvana.programtemple.temple.repository.BusinessApprovalRequestRepository;

import lombok.RequiredArgsConstructor;

// 승인 신청 조회. 운영자는 자기 최근 신청만, 관리자는 전체를 본다
@Service
@RequiredArgsConstructor
@TempleTransactional(readOnly = true)
public class BusinessApprovalQueryService {

	// [임의] 먼저 들어온 신청부터 처리하도록 오래된 순
	private static final Sort ADMIN_LIST_SORT = Sort.by(Sort.Direction.ASC, "id");

	private final BusinessApprovalRequestRepository approvalRequestRepository;
	private final BusinessApprovalReader approvalReader;

	public BusinessApprovalResponse getMyLatest(UUID operatorUuid) {
		return BusinessApprovalResponse.from(approvalReader.getLatestOf(operatorUuid));
	}

	// 관리자 계정인지는 AdminBusinessApprovalController 의 @RequireAccountType(ADMIN) 으로 확인한다
	public PageResponse<BusinessApprovalResponse> list(AdminBusinessApprovalSearchRequest condition,
		PageQuery pageQuery) {
		Pageable pageable = pageQuery.toPageable(ADMIN_LIST_SORT);
		Page<BusinessApprovalRequest> page = approvalRequestRepository.search(condition.status(),
			condition.createdFromUtc(), condition.createdBeforeUtc(), condition.keywordPattern(), pageable);
		return PageResponse.of(page, BusinessApprovalResponse::from);
	}

	public BusinessApprovalResponse get(UUID approvalRequestUuid) {
		return BusinessApprovalResponse.from(approvalReader.getRequest(approvalRequestUuid));
	}
}
