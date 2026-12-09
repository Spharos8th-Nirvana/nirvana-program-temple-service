package com.nirvana.programtemple.program.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramMedia;
import com.nirvana.programtemple.program.entity.ProgramMediaId;

public interface ProgramMediaRepository extends JpaRepository<ProgramMedia, ProgramMediaId> {

	List<ProgramMedia> findByProgramOrderBySortOrderAsc(Program program);

	Optional<ProgramMedia> findByProgramAndThumbnailedTrue(Program program);

	// 목록 카드용. 한 페이지의 대표 이미지를 한 번에 읽는다
	List<ProgramMedia> findByProgramInAndThumbnailedTrue(Collection<Program> programs);

	boolean existsByProgram(Program program);
}
