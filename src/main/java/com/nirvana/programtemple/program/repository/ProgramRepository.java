package com.nirvana.programtemple.program.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.nirvana.programtemple.program.entity.Program;

// 삭제된 프로그램(deletedAt)은 엔티티의 @SQLRestriction 으로 모든 조회에서 빠진다
public interface ProgramRepository extends JpaRepository<Program, Long>, JpaSpecificationExecutor<Program> {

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

	// 목록 검색은 ProgramSpecifications 로 조건을 조합한다 (JpaSpecificationExecutor.findAll)
}
