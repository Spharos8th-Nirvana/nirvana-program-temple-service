package com.nirvana.programtemple.temple.repository;

import java.util.Collection;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.entity.TempleStatus;

import jakarta.persistence.LockModeType;

// 삭제된 사찰(deletedAt)은 엔티티의 @SQLRestriction 으로 모든 조회에서 빠진다
public interface TempleRepository extends JpaRepository<Temple, Long> {

	Optional<Temple> findByUuid(String uuid);

	// 같은 사찰의 자식 행(도안 버전 등)을 동시에 바꾸지 못하도록 사찰 행을 잠그고 읽는다
	// 💡 비관적 락 (SELECT FOR UPDATE)
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT t FROM Temple t WHERE t.uuid = :uuid")
	Optional<Temple> findForUpdateByUuid(@Param("uuid") String uuid);

	@Query("""
		SELECT t FROM Temple t
		WHERE (:region IS NULL OR t.region = :region)
		  AND t.status IN :statuses
		""")
	Page<Temple> searchTemples(@Param("region") String region,
		@Param("statuses") Collection<TempleStatus> statuses, Pageable pageable);

	// 유니크 키는 삭제된 행까지 막는다. 삭제 행을 거르는 엔티티 조건을 피하려고 네이티브로 센다
	@Query(value = """
		SELECT COUNT(*) FROM nirvana_temple.temples
		WHERE businessVerificationUuid = :uuid OR businessApprovalRequestUuid = :uuid
		""", nativeQuery = true)
	long countByBusinessSourceUuid(@Param("uuid") String uuid);
}
