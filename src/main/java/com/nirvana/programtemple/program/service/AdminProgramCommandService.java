package com.nirvana.programtemple.program.service;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.program.config.ProgramTransactional;
import com.nirvana.programtemple.program.dto.request.SuspendProgramRequest;
import com.nirvana.programtemple.program.dto.response.ProgramManagementResponse;
import com.nirvana.programtemple.program.entity.Program;

import lombok.RequiredArgsConstructor;

// 플랫폼 관리자: 프로그램 운영 중지·재개 (와이어프레임 관리자 5. 프로그램 관리, PRG-M)
// [미구현] 판매 상태가 바뀌면 회차별 판매 상태 이벤트(saleVersion)를 보내야 한다. Kafka 이벤트 작업(#kafka) 때 같이 붙인다
@Service
@RequiredArgsConstructor
public class AdminProgramCommandService {

	private final ProgramReader programReader;

	@ProgramTransactional
	public ProgramManagementResponse suspend(UUID programUuid, SuspendProgramRequest request, UUID adminUuid) {
		Program program = programReader.getProgram(programUuid);
		program.suspendByAdmin(request.reason().strip(), adminUuid.toString());
		return ProgramManagementResponse.from(program, programReader.getTimetables(program));
	}

	@ProgramTransactional
	public ProgramManagementResponse resume(UUID programUuid) {
		Program program = programReader.getProgram(programUuid);
		program.resumeByAdmin();
		return ProgramManagementResponse.from(program, programReader.getTimetables(program));
	}
}
