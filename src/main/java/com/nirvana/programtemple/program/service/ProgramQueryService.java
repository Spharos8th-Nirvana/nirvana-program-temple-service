package com.nirvana.programtemple.program.service;

import static com.nirvana.programtemple.program.repository.ProgramSpecifications.adultPriceBetween;
import static com.nirvana.programtemple.program.repository.ProgramSpecifications.adminSuspendedEquals;
import static com.nirvana.programtemple.program.repository.ProgramSpecifications.categoryEquals;
import static com.nirvana.programtemple.program.repository.ProgramSpecifications.hasActiveScheduleOn;
import static com.nirvana.programtemple.program.repository.ProgramSpecifications.keywordMatches;
import static com.nirvana.programtemple.program.repository.ProgramSpecifications.languageSupportEquals;
import static com.nirvana.programtemple.program.repository.ProgramSpecifications.onSale;
import static com.nirvana.programtemple.program.repository.ProgramSpecifications.statusIn;
import static com.nirvana.programtemple.program.repository.ProgramSpecifications.templeUuidEquals;
import static com.nirvana.programtemple.program.repository.ProgramSpecifications.templeUuidIn;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.request.PageQuery;
import com.nirvana.programtemple.common.response.PageResponse;
import com.nirvana.programtemple.program.client.TempleBrief;
import com.nirvana.programtemple.program.client.ActiveCancellationPolicy;
import com.nirvana.programtemple.program.client.TempleClient;
import com.nirvana.programtemple.program.config.ProgramTransactional;
import com.nirvana.programtemple.program.dto.request.AdminProgramSearchRequest;
import com.nirvana.programtemple.program.dto.request.MyProgramSearchRequest;
import com.nirvana.programtemple.program.dto.request.ProgramSearchRequest;
import com.nirvana.programtemple.program.dto.response.ProgramDetailResponse;
import com.nirvana.programtemple.program.dto.response.ProgramManagementResponse;
import com.nirvana.programtemple.program.dto.response.ProgramSummaryResponse;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.repository.ProgramRepository;

import lombok.RequiredArgsConstructor;

// 프로그램 조회. 일반 사용자는 판매 중인 것만, 관리자는 모두 본다
// 목록·상세에는 사찰명·지역(상세는 주소·전화까지)을 사찰 도메인에서 받아 붙인다 (와이어프레임 프로그램 카드·상세)
@Service
@RequiredArgsConstructor
@ProgramTransactional(readOnly = true)
public class ProgramQueryService {

	// [임의] 목록은 최근 등록 순
	private static final Sort LIST_SORT = Sort.by(Sort.Direction.DESC, "id");

	private final ProgramRepository programRepository;
	private final ProgramReader programReader;
	private final MyTempleResolver myTempleResolver;
	private final TempleClient templeClient;

	public ProgramDetailResponse getOnSaleProgram(UUID programUuid) {
		Program program = programReader.getOnSaleProgram(programUuid);
		TempleBrief temple = templeClient.getTempleBriefs(Set.of(program.getTempleUuid()))
			.get(program.getTempleUuid());
		ActiveCancellationPolicy cancellationPolicy = templeClient
			.getActiveCancellationPolicy(UUID.fromString(program.getTempleUuid()))
			.orElse(null);
		return ProgramDetailResponse.from(program, temple, programReader.getTimetables(program),
			programReader.getImages(program), cancellationPolicy);
	}

	public PageResponse<ProgramSummaryResponse> listOnSalePrograms(ProgramSearchRequest condition,
		PageQuery pageQuery) {
		// 지역은 사찰 데이터라 먼저 사찰 UUID 로 바꾼다. 맞는 사찰이 없으면 결과도 없다
		List<String> regionTempleUuids = condition.regionCode() == null ? null
			: templeClient.findTempleUuids(condition.regionCode(), null);
		String keywordPattern = condition.keywordPattern();
		List<String> keywordTempleUuids = keywordPattern == null ? null
			: templeClient.findTempleUuids(null, keywordPattern);

		// 노출 조건: 판매 중, 사찰 ACTIVE. 종료일이 지난 프로그램도 보여 준다 (#21, 12/07 결정)
		List<String> sellingTempleUuids = templeClient.findProgramSellingTempleUuids();

		Specification<Program> spec = Specification.allOf(
			onSale(),
			templeUuidIn(sellingTempleUuids),
			templeUuidEquals(condition.templeUuidText()),
			categoryEquals(condition.category()),
			languageSupportEquals(condition.languageSupport()),
			adultPriceBetween(condition.minPrice(), condition.maxPrice()),
			templeUuidIn(regionTempleUuids),
			keywordMatches(keywordPattern, keywordTempleUuids),
			hasActiveScheduleOn(condition.date()));
		return toSummaryPage(programRepository.findAll(spec, pageQuery.toPageable(LIST_SORT)));
	}

	public ProgramManagementResponse getProgram(UUID programUuid) {
		Program program = programReader.getProgram(programUuid);
		return ProgramManagementResponse.from(program, programReader.getTimetables(program),
			programReader.getImages(program));
	}

	public PageResponse<ProgramSummaryResponse> listPrograms(AdminProgramSearchRequest condition,
		PageQuery pageQuery) {
		String keywordPattern = condition.keywordPattern();
		List<String> keywordTempleUuids = keywordPattern == null ? null
			: templeClient.findTempleUuids(null, keywordPattern);

		Specification<Program> spec = Specification.allOf(
			statusIn(condition.statuses()),
			templeUuidEquals(condition.templeUuidText()),
			categoryEquals(condition.category()),
			adminSuspendedEquals(condition.adminSuspended()),
			keywordMatches(keywordPattern, keywordTempleUuids));
		return toSummaryPage(programRepository.findAll(spec, pageQuery.toPageable(LIST_SORT)));
	}

	// 운영자: 내 사찰 프로그램 목록. 판매 상태와 상관없이 본다 (#42)
	public PageResponse<ProgramSummaryResponse> listMyPrograms(UUID operatorUuid, MyProgramSearchRequest condition,
		PageQuery pageQuery) {
		UUID templeUuid = myTempleResolver.resolve(operatorUuid, OperatorAction.PROGRAM_READ);
		Specification<Program> spec = Specification.allOf(
			statusIn(condition.statuses()),
			templeUuidEquals(templeUuid.toString()),
			keywordMatches(condition.keywordPattern(), null));
		return toSummaryPage(programRepository.findAll(spec, pageQuery.toPageable(LIST_SORT)));
	}

	// 운영자: 내 사찰 프로그램 관리 상세 (일정표 포함)
	public ProgramManagementResponse getMyProgram(UUID operatorUuid, UUID programUuid) {
		UUID templeUuid = myTempleResolver.resolve(operatorUuid, OperatorAction.PROGRAM_READ);
		Program program = programReader.getProgramOfTemple(programUuid, templeUuid);
		return ProgramManagementResponse.from(program, programReader.getTimetables(program),
			programReader.getImages(program));
	}

	// 한 페이지의 사찰을 한 번에 조회해 붙인다 (프로그램마다 묻지 않는다)
	private PageResponse<ProgramSummaryResponse> toSummaryPage(Page<Program> page) {
		Set<String> templeUuids = page.getContent().stream()
			.map(Program::getTempleUuid)
			.collect(Collectors.toSet());
		Map<String, TempleBrief> temples = templeClient.getTempleBriefs(templeUuids);
		Map<Long, String> thumbnails = programReader.getThumbnailUrls(page.getContent());
		return PageResponse.of(page, program -> ProgramSummaryResponse.from(program,
			temples.get(program.getTempleUuid()), thumbnails.get(program.getId())));
	}
}
