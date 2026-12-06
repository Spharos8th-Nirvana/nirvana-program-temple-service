package com.nirvana.programtemple.program.repository;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramSchedule;
import com.nirvana.programtemple.program.entity.ProgramScheduleStatus;

// 삭제된 회차(deletedAt)는 엔티티의 @SQLRestriction 으로 모든 조회에서 빠진다
public interface ProgramScheduleRepository extends JpaRepository<ProgramSchedule, Long> {

	Optional<ProgramSchedule> findByUuidAndProgram(String uuid, Program program);

	boolean existsByProgram(Program program);

	boolean existsByProgramAndSlotLock(Program program, String slotLock);

	Page<ProgramSchedule> findByProgram(Program program, Pageable pageable);

	// 시작일이 fromDate 이후인 회차 (slot.operationStartDate >= fromDate)
	Page<ProgramSchedule> findByProgramAndStatusAndSlot_OperationStartDateGreaterThanEqual(Program program,
		ProgramScheduleStatus status, LocalDate fromDate, Pageable pageable);
}
