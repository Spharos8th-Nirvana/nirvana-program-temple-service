package com.nirvana.programtemple.program.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.ErrorCode;
import com.nirvana.programtemple.common.exception.CommonErrorCode;
import com.nirvana.programtemple.common.request.CursorQuery;
import com.nirvana.programtemple.common.response.CursorResponse;
import com.nirvana.programtemple.program.client.ActiveCancellationPolicy;
import com.nirvana.programtemple.program.client.TempleBrief;
import com.nirvana.programtemple.program.client.TempleClient;
import com.nirvana.programtemple.program.dto.request.CreateProgramRequest;
import com.nirvana.programtemple.program.dto.request.ProgramCursor;
import com.nirvana.programtemple.program.dto.request.ProgramSearchRequest;
import com.nirvana.programtemple.program.dto.response.ProgramDetailResponse;
import com.nirvana.programtemple.program.dto.response.ProgramManagementResponse;
import com.nirvana.programtemple.program.dto.response.ProgramSummaryResponse;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramCategory;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;
import com.nirvana.programtemple.program.repository.ProgramRepository;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;

@ExtendWith(MockitoExtension.class)
class ProgramQueryServiceTest {

	private static final UUID OPERATOR_UUID = UUID.randomUUID();
	private static final UUID MY_TEMPLE_UUID = UUID.randomUUID();

	@Mock
	private ProgramRepository programRepository;

	@Mock
	private ProgramReader programReader;

	@Mock
	private MyTempleResolver myTempleResolver;

	@Mock
	private TempleClient templeClient;

	@InjectMocks
	private ProgramQueryService programQueryService;

	// 프로그램 카드에 사찰명·지역을 붙인다. 키워드는 사찰명 검색용 사찰 UUID 를 먼저 받아 온다
	@Test
	void listOnSalePrograms_attachesTempleNameAndRegion() {
		Program program = programWithId(10L);
		given(templeClient.findTempleUuids(null, "%봉은%")).willReturn(List.of(MY_TEMPLE_UUID.toString()));
		givenFetched(List.of(program));
		given(templeClient.getTempleBriefs(Set.of(MY_TEMPLE_UUID.toString()))).willReturn(Map.of(
			MY_TEMPLE_UUID.toString(),
			new TempleBrief(MY_TEMPLE_UUID.toString(), "봉은사", "11", "서울 강남구", "02-000-0000")));

		CursorResponse<ProgramSummaryResponse> page = programQueryService.listOnSalePrograms(
			new ProgramSearchRequest(null, null, "봉은", null, null, null, null, null), new CursorQuery(null, 20));

		assertThat(page.content()).singleElement().satisfies(summary -> {
			assertThat(summary.templeName()).isEqualTo("봉은사");
			assertThat(summary.region()).isEqualTo("11");
		});
		assertThat(page.hasNext()).isFalse();
		assertThat(page.nextCursor()).isNull();
	}

	// 지역에 맞는 사찰이 없으면 빈 목록 조건으로 조회한다 (사찰 조회는 한 번만)
	@Test
	void listOnSalePrograms_regionWithoutTemplesStillQueries() {
		given(templeClient.findTempleUuids("99", null)).willReturn(List.of());
		givenFetched(List.of());
		given(templeClient.getTempleBriefs(Set.of())).willReturn(Map.of());

		CursorResponse<ProgramSummaryResponse> page = programQueryService.listOnSalePrograms(
			new ProgramSearchRequest(null, null, null, "99", null, null, null, null), new CursorQuery(null, 20));

		assertThat(page.content()).isEmpty();
		assertThat(page.hasNext()).isFalse();
	}

	// #144: size+1 건이 읽히면 size 건만 주고, 마지막 프로그램 id 와 준 건수를 커서에 담는다
	@Test
	void listOnSalePrograms_moreRows_returnsNextCursor() {
		givenFetched(List.of(programWithId(30L), programWithId(20L), programWithId(10L)));
		given(templeClient.getTempleBriefs(Set.of(MY_TEMPLE_UUID.toString()))).willReturn(Map.of());

		CursorResponse<ProgramSummaryResponse> page = programQueryService.listOnSalePrograms(emptyCondition(),
			new CursorQuery(null, 2));

		assertThat(page.content()).hasSize(2);
		assertThat(page.hasNext()).isTrue();
		assertThat(ProgramCursor.decode(page.nextCursor())).isEqualTo(new ProgramCursor(20L, 2));
	}

	// #144: 1만 건을 다 준 커서면 조회하지 않고 끝을 알린다
	@Test
	void listOnSalePrograms_afterMaxResults_returnsEmptyWithoutQuery() {
		String cursor = new ProgramCursor(1L, CursorQuery.MAX_RESULTS).encode();

		CursorResponse<ProgramSummaryResponse> page = programQueryService.listOnSalePrograms(emptyCondition(),
			new CursorQuery(cursor, 20));

		assertThat(page.content()).isEmpty();
		assertThat(page.hasNext()).isFalse();
		verify(programRepository, never()).findBy(ArgumentMatchers.<Specification<Program>>any(), any());
	}

	// #144: 1만 건째에 닿는 묶음은 남은 건수만 주고 hasNext=false
	@Test
	void listOnSalePrograms_reachingMaxResults_stopsAtMax() {
		String cursor = new ProgramCursor(50L, CursorQuery.MAX_RESULTS - 1).encode();
		givenFetched(List.of(programWithId(40L), programWithId(30L)));
		given(templeClient.getTempleBriefs(Set.of(MY_TEMPLE_UUID.toString()))).willReturn(Map.of());

		CursorResponse<ProgramSummaryResponse> page = programQueryService.listOnSalePrograms(emptyCondition(),
			new CursorQuery(cursor, 20));

		assertThat(page.content()).hasSize(1);
		assertThat(page.hasNext()).isFalse();
	}

	// #144: 읽을 수 없는 커서는 400 INVALID_REQUEST
	@Test
	void listOnSalePrograms_invalidCursor_rejected() {
		assertErrorCode(() -> programQueryService.listOnSalePrograms(emptyCondition(), new CursorQuery("broken", 20)),
			CommonErrorCode.INVALID_REQUEST);
	}

	private void givenFetched(List<Program> programs) {
		given(programRepository.findBy(ArgumentMatchers.<Specification<Program>>any(), any()))
			.willReturn(programs);
	}

	private static ProgramSearchRequest emptyCondition() {
		return new ProgramSearchRequest(null, null, null, null, null, null, null, null);
	}

	private static Program programWithId(long id) {
		Program program = program();
		ReflectionTestUtils.setField(program, "id", id);
		return program;
	}

	// #61: 상세에 사찰의 활성 환불 규정을 같이 내려 준다. 규정이 없으면 null
	@Test
	void getOnSaleProgram_includesActiveCancellationPolicyOfTemple() {
		Program program = program();
		ActiveCancellationPolicy policy = new ActiveCancellationPolicy("policy-1", 2,
			List.of(new ActiveCancellationPolicy.Rule(7, 100), new ActiveCancellationPolicy.Rule(3, 50)));
		given(programReader.getOnSaleProgram(UUID.fromString(program.getUuid()))).willReturn(program);
		given(templeClient.getTempleBriefs(Set.of(program.getTempleUuid()))).willReturn(Map.of());
		given(templeClient.getActiveCancellationPolicy(UUID.fromString(program.getTempleUuid())))
			.willReturn(Optional.of(policy));

		ProgramDetailResponse response = programQueryService.getOnSaleProgram(UUID.fromString(program.getUuid()));

		assertThat(response.cancellationPolicy()).isEqualTo(policy);
	}

	@Test
	void getOnSaleProgram_hasNoCancellationPolicyWhenTempleHasNone() {
		Program program = program();
		given(programReader.getOnSaleProgram(UUID.fromString(program.getUuid()))).willReturn(program);
		given(templeClient.getTempleBriefs(Set.of(program.getTempleUuid()))).willReturn(Map.of());
		given(templeClient.getActiveCancellationPolicy(UUID.fromString(program.getTempleUuid())))
			.willReturn(Optional.empty());

		ProgramDetailResponse response = programQueryService.getOnSaleProgram(UUID.fromString(program.getUuid()));

		assertThat(response.cancellationPolicy()).isNull();
	}

	@Test
	void getMyProgram_returnsProgramOfMyTempleWithTimetables() {
		Program program = program();
		UUID programUuid = UUID.fromString(program.getUuid());
		given(myTempleResolver.resolve(OPERATOR_UUID, OperatorAction.PROGRAM_READ)).willReturn(MY_TEMPLE_UUID);
		given(programReader.getProgramOfTemple(programUuid, MY_TEMPLE_UUID)).willReturn(program);
		given(programReader.getTimetables(program)).willReturn(List.of());

		ProgramManagementResponse response = programQueryService.getMyProgram(OPERATOR_UUID, programUuid);

		assertThat(response.programUuid()).isEqualTo(program.getUuid());
		assertThat(response.timetables()).isEmpty();
	}

	@Test
	void getMyProgram_hidesProgramOfAnotherTemple() {
		given(myTempleResolver.resolve(OPERATOR_UUID, OperatorAction.PROGRAM_READ)).willReturn(MY_TEMPLE_UUID);
		willThrow(new BusinessException(ProgramErrorCode.PROGRAM_NOT_FOUND))
			.given(programReader).getProgramOfTemple(any(), any());

		assertErrorCode(() -> programQueryService.getMyProgram(OPERATOR_UUID, UUID.randomUUID()),
			ProgramErrorCode.PROGRAM_NOT_FOUND);
	}

	@Test
	void getMyProgram_operatorWithoutTempleGets404() {
		willThrow(new BusinessException(TempleErrorCode.TEMPLE_NOT_FOUND))
			.given(myTempleResolver).resolve(OPERATOR_UUID, OperatorAction.PROGRAM_READ);

		assertErrorCode(() -> programQueryService.getMyProgram(OPERATOR_UUID, UUID.randomUUID()),
			TempleErrorCode.TEMPLE_NOT_FOUND);
		verify(programReader, never()).getProgramOfTemple(any(), any());
	}

	private static Program program() {
		return new CreateProgramRequest(MY_TEMPLE_UUID, "템플스테이", ProgramCategory.TEMPLE_STAY, null, 30000, 20000, null,
			null, null, null, null, null, "이용규칙", null, null, null).toEntity(OPERATOR_UUID.toString());
	}

	private static void assertErrorCode(Runnable action, ErrorCode expected) {
		assertThatThrownBy(action::run)
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(expected);
	}
}
