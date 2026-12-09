package com.nirvana.programtemple.temple.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.nirvana.programtemple.temple.entity.CancellationPolicySet;

public interface CancellationPolicySetRepository extends JpaRepository<CancellationPolicySet, Long> {

	Optional<CancellationPolicySet> findByTempleIdAndActiveTrue(Long templeId);

	// 다음 버전 번호용. 정책이 없으면 0
	@Query("SELECT COALESCE(MAX(s.versionNo), 0) FROM CancellationPolicySet s WHERE s.templeId = :templeId")
	int findMaxVersionNo(@Param("templeId") Long templeId);

	// 활성 정책은 사찰당 하나뿐이라 (DDL UK activeTempleId) 새 버전을 넣기 전에 먼저 끈다
	@Modifying(flushAutomatically = true)
	@Query("UPDATE CancellationPolicySet s SET s.active = false WHERE s.templeId = :templeId AND s.active = true")
	int deactivateAllByTempleId(@Param("templeId") Long templeId);
}
