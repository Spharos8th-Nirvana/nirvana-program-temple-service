package com.nirvana.programtemple.program.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramTimetable;

// 일정표는 프로그램 공통 행(schedule 이 null)만 다룬다. 회차 전용 일정은 아직 없다
public interface ProgramTimetableRepository extends JpaRepository<ProgramTimetable, Long> {

	List<ProgramTimetable> findByProgramAndScheduleIsNullOrderByDayNoAscStartTimeAsc(Program program);

	// 통째 교체용 벌크 삭제. 앞서 쌓인 변경을 먼저 DB 에 내보낸 뒤 지운다
	// FK 칸으로 직접 지운다. JPQL 로 쓰면 Program·ProgramSchedule 의 @SQLRestriction(deletedAt) 때문에
	// programSchedules 내부 조인이 붙어 공통 일정(scheduleId NULL) 행이 하나도 지워지지 않는다 (#128)
	@Modifying(flushAutomatically = true)
	@Query(value = "DELETE FROM nirvana_program.programTimetables WHERE programId = :programId AND scheduleId IS NULL",
		nativeQuery = true)
	int deleteCommonByProgramId(@Param("programId") Long programId);

	// 프로그램을 행째 지울 때 일정표도 같이 지운다
	// FK 칸으로 직접 지운다. JPQL 로 쓰면 이미 deletedAt 이 찍힌 프로그램은 조인에서 빠져 지워지지 않는다 (#128)
	@Modifying(flushAutomatically = true)
	@Query(value = "DELETE FROM nirvana_program.programTimetables WHERE programId = :programId", nativeQuery = true)
	int deleteAllByProgramId(@Param("programId") Long programId);

	// 박수를 줄일 때 범위를 벗어나는 일차가 있는지 본다. 행이 없으면 null
	@Query("select max(t.dayNo) from ProgramTimetable t where t.program = :program")
	Integer findMaxDayNo(@Param("program") Program program);
}
