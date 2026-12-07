package com.nirvana.programtemple.program.repository;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramSchedule;
import com.nirvana.programtemple.program.entity.ProgramScheduleStatus;

// 삭제된 회차(deletedAt)는 엔티티의 @SQLRestriction 으로 모든 조회에서 빠진다
public interface ProgramScheduleRepository extends JpaRepository<ProgramSchedule, Long> {

	Optional<ProgramSchedule> findByUuidAndProgram(String uuid, Program program);

	boolean existsByProgram(Program program);

	boolean existsByProgramAndSlotLock(Program program, String slotLock);

	// 입실일이 from~to(양끝 포함)인 회차. null 이면 그쪽 끝은 제한 없음 (운영자 월 캘린더)
	@Query("""
		SELECT s FROM ProgramSchedule s
		WHERE s.program = :program
		  AND (:from IS NULL OR s.slot.operationStartDate >= :from)
		  AND (:to IS NULL OR s.slot.operationStartDate <= :to)
		""")
	Page<ProgramSchedule> searchByProgram(@Param("program") Program program, @Param("from") LocalDate from,
		@Param("to") LocalDate to, Pageable pageable);

	// 상태가 status 이고 입실일이 from~to(양끝 포함)인 회차. to 가 null 이면 끝 제한 없음
	@Query("""
		SELECT s FROM ProgramSchedule s
		WHERE s.program = :program
		  AND s.status = :status
		  AND s.slot.operationStartDate >= :from
		  AND (:to IS NULL OR s.slot.operationStartDate <= :to)
		""")
	Page<ProgramSchedule> searchByProgramAndStatus(@Param("program") Program program,
		@Param("status") ProgramScheduleStatus status, @Param("from") LocalDate from, @Param("to") LocalDate to,
		Pageable pageable);
}
