package com.nirvana.programtemple.program.repository;

import java.util.Collection;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramCategory;
import com.nirvana.programtemple.program.entity.ProgramStatus;

// 삭제된 프로그램(deletedAt)은 엔티티의 @SQLRestriction 으로 모든 조회에서 빠진다
public interface ProgramRepository extends JpaRepository<Program, Long> {

	Optional<Program> findByUuid(String uuid);

	boolean existsByTempleUuid(String templeUuid);

	@Query("""
		SELECT COUNT(p) > 0 FROM Program p
		WHERE p.templeUuid = :templeUuid
		  AND p.status = com.nirvana.programtemple.program.entity.ProgramStatus.ACTIVE
		  AND p.adminSuspended = false
		""")
	boolean existsOnSaleByTempleUuid(@Param("templeUuid") String templeUuid);

	// 판매 중: 운영자가 켰고(ACTIVE) 관리자가 막지 않은 프로그램
	@Query("""
		SELECT p FROM Program p
		WHERE p.uuid = :uuid
		  AND p.status = com.nirvana.programtemple.program.entity.ProgramStatus.ACTIVE
		  AND p.adminSuspended = false
		""")
	Optional<Program> findOnSaleByUuid(@Param("uuid") String uuid);

	@Query("""
		SELECT p FROM Program p
		WHERE p.status = com.nirvana.programtemple.program.entity.ProgramStatus.ACTIVE
		  AND p.adminSuspended = false
		  AND (:templeUuid IS NULL OR p.templeUuid = :templeUuid)
		  AND (:category IS NULL OR p.category = :category)
		""")
	Page<Program> searchOnSalePrograms(@Param("templeUuid") String templeUuid,
		@Param("category") ProgramCategory category, Pageable pageable);

	@Query("""
		SELECT p FROM Program p
		WHERE p.status IN :statuses
		  AND (:templeUuid IS NULL OR p.templeUuid = :templeUuid)
		""")
	Page<Program> searchPrograms(@Param("templeUuid") String templeUuid,
		@Param("statuses") Collection<ProgramStatus> statuses, Pageable pageable);
}
