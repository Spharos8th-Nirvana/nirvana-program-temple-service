package com.nirvana.programtemple.program.repository;

import java.time.LocalDate;
import java.util.List;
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

	Optional<ProgramSchedule> findByUuid(String uuid);

	Optional<ProgramSchedule> findByUuidAndProgram(String uuid, Program program);

	boolean existsByProgram(Program program);

	// 예전 방식(deletedAt)으로 지운 회차까지 센다. 남아 있으면 프로그램 행을 지울 수 없다 (FK)
	@Query(value = "SELECT COUNT(*) FROM nirvana_program.programSchedules WHERE programId = :programId", nativeQuery = true)
	long countAllRowsOfProgram(@Param("programId") Long programId);

	boolean existsByProgramAndSlotLock(Program program, String slotLock);

	// 폐지(INACTIVE)가 아니고 퇴실일이 from 이후인 회차가 있는지. 판매 중지(SUSPENDED)도 다시 열 수 있어 포함한다. 프로그램 종류 변경 제한용 (PRG-P-009)
	@Query("""
		SELECT COUNT(s) > 0 FROM ProgramSchedule s
		WHERE s.program = :program
		  AND s.status <> com.nirvana.programtemple.program.entity.ProgramScheduleStatus.INACTIVE
		  AND s.slot.operationEndDate >= :from
		""")
	boolean existsLiveNotEndedOfProgram(@Param("program") Program program, @Param("from") LocalDate from);

	// 사찰의 판매 중(ACTIVE) 회차 중 날짜가 from~to 와 겹칠 수 있는 것. 시각까지 겹치는지는 호출한 쪽이 본다
	// 같은 사찰 정원 합산용 (D-01 B). 삭제된 프로그램·회차는 빠진다
	@Query("""
		SELECT s FROM ProgramSchedule s JOIN s.program p
		WHERE p.templeUuid = :templeUuid
		  AND s.status = com.nirvana.programtemple.program.entity.ProgramScheduleStatus.ACTIVE
		  AND s.slot.operationStartDate <= :to
		  AND s.slot.operationEndDate >= :from
		""")
	List<ProgramSchedule> findActiveOfTempleBetween(@Param("templeUuid") String templeUuid,
		@Param("from") LocalDate from, @Param("to") LocalDate to);

	// 아직 끝나지 않은(퇴실일이 from 이후) 프로그램 회차. 판매 가능 여부를 다시 계산할 대상 (D-16 A)
	@Query("""
		SELECT s FROM ProgramSchedule s
		WHERE s.program = :program
		  AND s.slot.operationEndDate >= :from
		""")
	List<ProgramSchedule> findNotEndedOfProgram(@Param("program") Program program, @Param("from") LocalDate from);

	// 아직 끝나지 않은 사찰 회차. 사찰 상태가 바뀌면 판매 가능 여부를 다시 계산한다 (D-16 A)
	@Query("""
		SELECT s FROM ProgramSchedule s JOIN FETCH s.program p
		WHERE p.templeUuid = :templeUuid
		  AND s.slot.operationEndDate >= :from
		""")
	List<ProgramSchedule> findNotEndedOfTemple(@Param("templeUuid") String templeUuid, @Param("from") LocalDate from);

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
