package com.nirvana.programtemple.program.service;

import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.program.config.ProgramTransactional;
import com.nirvana.programtemple.program.dto.request.SuspendProgramRequest;
import com.nirvana.programtemple.program.dto.response.ProgramManagementResponse;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramSchedule;
import com.nirvana.programtemple.program.entity.ScheduleSale;
import com.nirvana.programtemple.program.repository.ProgramRepository;

import lombok.RequiredArgsConstructor;

// 플랫폼 관리자: 프로그램 운영 중지·재개 (와이어프레임 관리자 5. 프로그램 관리, PRG-M)
// 중지·재개하면 ProgramStatusChanged 와, 판매 가능 여부가 바뀐 회차마다 ScheduleSaleStatusChanged 를 남긴다 (#23, #55)
@Service
@RequiredArgsConstructor
public class AdminProgramCommandService {

	private final ProgramRepository programRepository;
	private final ProgramReader programReader;
	private final ScheduleSaleTracker saleTracker;
	private final ProgramEventRecorder eventRecorder;

	@ProgramTransactional
	public ProgramManagementResponse suspend(UUID programUuid, SuspendProgramRequest request, UUID adminUuid) {
		Program program = programReader.getProgram(programUuid);
		Map<ProgramSchedule, ScheduleSale> before = saleTracker.captureProgram(program);
		program.suspendByAdmin(request.reason().strip(), adminUuid.toString());
		recordStatusChanged(program, before);
		eventRecorder.recordProgramAdminSuspended(program);
		return ProgramManagementResponse.from(program, programReader.getTimetables(program),
			programReader.getImages(program));
	}

	@ProgramTransactional
	public ProgramManagementResponse resume(UUID programUuid) {
		Program program = programReader.getProgram(programUuid);
		Map<ProgramSchedule, ScheduleSale> before = saleTracker.captureProgram(program);
		program.resumeByAdmin();
		recordStatusChanged(program, before);
		return ProgramManagementResponse.from(program, programReader.getTimetables(program),
			programReader.getImages(program));
	}

	// version 이 올라간 뒤 기록하려고 먼저 내보낸다
	private void recordStatusChanged(Program program, Map<ProgramSchedule, ScheduleSale> before) {
		programRepository.flush();
		saleTracker.publishChanges(before);
		eventRecorder.recordProgramStatusChanged(program);
	}
}
