package com.nirvana.programtemple.temple.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.entity.TempleStatus;

// 삭제된 사찰(deletedAt)은 엔티티의 @SQLRestriction 으로 모든 조회에서 빠진다
public interface TempleRepository extends JpaRepository<Temple, Long> {

	Optional<Temple> findByUuid(String uuid);

	// 사찰 등록자(OWNER) 기준 내 사찰. 1인 1사찰이라 하나만 있다 (TEM-R-002)
	Optional<Temple> findFirstByCreatedByOrderByIdAsc(String createdBy);

	// keywordPattern 은 SearchKeywords.containsPattern 값 ('%봉은%'). null 이면 조건 없음
	@Query("""
		SELECT t FROM Temple t
		WHERE (:region IS NULL OR t.region = :region)
		  AND (:keywordPattern IS NULL OR t.name LIKE :keywordPattern ESCAPE '!')
		  AND t.status IN :statuses
		""")
	Page<Temple> searchTemples(@Param("region") String region, @Param("keywordPattern") String keywordPattern,
		@Param("statuses") Collection<TempleStatus> statuses, Pageable pageable);

	// 사용자 무한 스크롤 목록 (#144). 커서(마지막 사찰의 이름·id) 다음부터 pageable 의 건수만 읽는다
	// 정렬은 사찰명(오름·내림) + id 오름차순. 반환이 List 라 전체 건수(count) 쿼리를 하지 않는다
	// cursorName 이 null 이면 처음부터
	@Query("""
		SELECT t FROM Temple t
		WHERE (:region IS NULL OR t.region = :region)
		  AND (:keywordPattern IS NULL OR t.name LIKE :keywordPattern ESCAPE '!')
		  AND t.status IN :statuses
		  AND (:cursorName IS NULL
		    OR (:nameDescending = false AND (t.name > :cursorName OR (t.name = :cursorName AND t.id > :cursorId)))
		    OR (:nameDescending = true AND (t.name < :cursorName OR (t.name = :cursorName AND t.id > :cursorId))))
		""")
	List<Temple> searchTemplesAfter(@Param("region") String region, @Param("keywordPattern") String keywordPattern,
		@Param("statuses") Collection<TempleStatus> statuses, @Param("cursorName") String cursorName,
		@Param("cursorId") Long cursorId, @Param("nameDescending") boolean nameDescending, Pageable pageable);

	List<Temple> findAllByUuidIn(Collection<String> uuids);

	// 프로그램 검색용: 사찰명·지역 조건에 맞는 사찰 UUID (상태 무관. 판매 여부는 프로그램 쪽 조건으로 거른다)
	@Query("""
		SELECT t.uuid FROM Temple t
		WHERE (:region IS NULL OR t.region = :region)
		  AND (:keywordPattern IS NULL OR t.name LIKE :keywordPattern ESCAPE '!')
		""")
	List<String> findUuidsByRegionAndName(@Param("region") String region,
		@Param("keywordPattern") String keywordPattern);

	// 프로그램 노출용: 이 상태인 사찰 UUID (#21)
	@Query("SELECT t.uuid FROM Temple t WHERE t.status = :status")
	List<String> findUuidsByStatus(@Param("status") TempleStatus status);

	// 유니크 키는 삭제된 행까지 막는다. 삭제 행을 거르는 엔티티 조건을 피하려고 네이티브로 센다
	@Query(value = """
		SELECT COUNT(*) FROM nirvana_temple.temples
		WHERE businessVerificationUuid = :uuid OR businessApprovalRequestUuid = :uuid
		""", nativeQuery = true)
	long countByBusinessSourceUuid(@Param("uuid") String uuid);

	// 사찰 행은 안 바뀌어도 version 을 올려야 할 때(이미지 교체, #25). 쓰기 잠금도 함께 잡는다
	@Lock(LockModeType.PESSIMISTIC_FORCE_INCREMENT)
	@Query("SELECT t FROM Temple t WHERE t.uuid = :uuid")
	Optional<Temple> findByUuidForVersionIncrement(@Param("uuid") String uuid);
}
