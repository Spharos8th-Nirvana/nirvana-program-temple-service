package com.nirvana.programtemple.program.repository;

import java.time.LocalDate;
import java.util.Collection;

import org.springframework.data.jpa.domain.Specification;

import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramCategory;
import com.nirvana.programtemple.program.entity.ProgramSchedule;
import com.nirvana.programtemple.program.entity.ProgramScheduleStatus;
import com.nirvana.programtemple.program.entity.ProgramStatus;

import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;

// 프로그램 목록 검색 조건 조각. 값이 null 이면 조건을 걸지 않는다(Specification.unrestricted())
// 와이어프레임 프로그램 메인 필터: 지역·종류·키워드·날짜·외국어·가격 (PRG-Q-003·004·006·009)
public final class ProgramSpecifications {

	// LIKE 패턴 이스케이프 문자. SearchKeywords 와 같은 값
	private static final char LIKE_ESCAPE = '!';

	private ProgramSpecifications() {
	}

	// 판매 중: 운영자가 켰고(ACTIVE) 관리자가 막지 않은 프로그램
	public static Specification<Program> onSale() {
		return (root, query, cb) -> cb.and(
			cb.equal(root.get("status"), ProgramStatus.ACTIVE),
			cb.isFalse(root.get("adminSuspended")));
	}

	public static Specification<Program> statusIn(Collection<ProgramStatus> statuses) {
		return (root, query, cb) -> root.get("status").in(statuses);
	}

	// 커서 다음: id 가 이 값보다 작은 프로그램 (최신 등록 순 목록, #144). null 이면 처음부터
	public static Specification<Program> idLessThan(Long id) {
		return id == null ? Specification.unrestricted()
			: (root, query, cb) -> cb.lessThan(root.get("id"), id);
	}

	public static Specification<Program> templeUuidEquals(String templeUuid) {
		return templeUuid == null ? Specification.unrestricted()
			: (root, query, cb) -> cb.equal(root.get("templeUuid"), templeUuid);
	}

	// 사찰 UUID 목록 안. 목록이 비면 아무것도 맞지 않는다
	public static Specification<Program> templeUuidIn(Collection<String> templeUuids) {
		if (templeUuids == null) {
			return Specification.unrestricted();
		}
		return (root, query, cb) -> templeUuids.isEmpty() ? cb.disjunction() : root.get("templeUuid").in(templeUuids);
	}

	public static Specification<Program> categoryEquals(ProgramCategory category) {
		return category == null ? Specification.unrestricted()
			: (root, query, cb) -> cb.equal(root.get("category"), category);
	}

	public static Specification<Program> adminSuspendedEquals(Boolean adminSuspended) {
		return adminSuspended == null ? Specification.unrestricted()
			: (root, query, cb) -> cb.equal(root.get("adminSuspended"), adminSuspended);
	}

	public static Specification<Program> languageSupportEquals(Boolean languageSupport) {
		return languageSupport == null ? Specification.unrestricted()
			: (root, query, cb) -> cb.equal(root.get("languageSupport"), languageSupport);
	}

	// 가격 범위는 성인 참가비 기준 (카드에 보이는 가격)
	public static Specification<Program> adultPriceBetween(Integer minPrice, Integer maxPrice) {
		if (minPrice == null && maxPrice == null) {
			return Specification.unrestricted();
		}
		if (minPrice == null) {
			return (root, query, cb) -> cb.le(root.get("adultPrice"), maxPrice);
		}
		if (maxPrice == null) {
			return (root, query, cb) -> cb.ge(root.get("adultPrice"), minPrice);
		}
		return (root, query, cb) -> cb.between(root.get("adultPrice"), minPrice, maxPrice);
	}

	// 키워드: 프로그램명 부분 일치 또는 사찰명이 맞는 사찰의 프로그램 (PRG-Q-009)
	// keywordTempleUuids 는 사찰명이 맞는 사찰 UUID (사찰 도메인에서 받아 온다)
	public static Specification<Program> keywordMatches(String keywordPattern, Collection<String> keywordTempleUuids) {
		if (keywordPattern == null) {
			return Specification.unrestricted();
		}
		return (root, query, cb) -> {
			var nameMatches = cb.like(root.get("name"), keywordPattern, LIKE_ESCAPE);
			if (keywordTempleUuids == null || keywordTempleUuids.isEmpty()) {
				return nameMatches;
			}
			return cb.or(nameMatches, root.get("templeUuid").in(keywordTempleUuids));
		};
	}

	// 날짜: 그날 입실하는 판매 중 회차가 있는 프로그램 (PRG-Q-006 입실일 기준)
	public static Specification<Program> hasActiveScheduleOn(LocalDate date) {
		if (date == null) {
			return Specification.unrestricted();
		}
		return (root, query, cb) -> {
			Subquery<Long> sub = query.subquery(Long.class);
			Root<ProgramSchedule> schedule = sub.from(ProgramSchedule.class);
			sub.select(schedule.get("id")).where(
				cb.equal(schedule.get("program"), root),
				cb.equal(schedule.get("status"), ProgramScheduleStatus.ACTIVE),
				cb.equal(schedule.get("slot").get("operationStartDate"), date));
			return cb.exists(sub);
		};
	}
}
