package com.nirvana.programtemple.program.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;

class ProgramTest {

	private static final String OPERATOR_UUID = UUID.randomUUID().toString();
	private static final LocalDate START = LocalDate.of(2027, 1, 10);

	@Test
	void newProgram_startsSuspendedWithDdlDefaults() {
		Program program = program(START, null);

		assertThat(program.getStatus()).isEqualTo(ProgramStatus.SUSPENDED);
		assertThat(program.getAdminSuspended()).isFalse();
		assertThat(program.getNights()).isZero();
		assertThat(program.getLanguageSupport()).isFalse();
		assertThat(program.getUpdatedBy()).isEqualTo(OPERATOR_UUID);
	}

	@Test
	void changeStatus_recordsOpenedAtOnlyOnFirstActivation() {
		Program program = program(START, null);
		assertThat(program.getOpenedAt()).isNull();

		program.changeStatus(ProgramStatus.ACTIVE, OPERATOR_UUID);
		LocalDateTime firstOpenedAt = program.getOpenedAt();
		program.changeStatus(ProgramStatus.SUSPENDED, OPERATOR_UUID);
		program.changeStatus(ProgramStatus.ACTIVE, OPERATOR_UUID);

		assertThat(firstOpenedAt).isNotNull();
		assertThat(program.getOpenedAt()).isEqualTo(firstOpenedAt);
	}

	@Test
	void newProgram_rejectsEndDateBeforeStartDate() {
		assertThatThrownBy(() -> program(START, START.minusDays(1)))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.INVALID_PROGRAM_PERIOD);
	}

	@Test
	void suspendByAdmin_recordsReasonAndResumeClearsIt() {
		Program program = program(START, null);
		String adminUuid = UUID.randomUUID().toString();

		program.suspendByAdmin("허위 정보 신고 확인", adminUuid);

		assertThat(program.getAdminSuspended()).isTrue();
		assertThat(program.getAdminSuspendReason()).isEqualTo("허위 정보 신고 확인");
		assertThat(program.getAdminSuspendedBy()).isEqualTo(adminUuid);
		assertThat(program.getAdminSuspendedAt()).isNotNull();

		program.resumeByAdmin();

		assertThat(program.getAdminSuspended()).isFalse();
		assertThat(program.getAdminSuspendReason()).isNull();
		assertThat(program.getAdminSuspendedAt()).isNull();
	}

	@Test
	void changeStatus_blockedWhenAdminSuspended() {
		Program program = program(START, null);
		ReflectionTestUtils.setField(program, "adminSuspended", true);

		assertThatThrownBy(() -> program.changeStatus(ProgramStatus.ACTIVE, OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.PROGRAM_ADMIN_SUSPENDED);
	}

	@Test
	void updateInfo_keepsFieldsNotGiven() {
		Program program = program(START, null);
		ProgramInfoChange change = new ProgramInfoChange(null, null, null, 50000, null, null, null, null, null,
			null, null, false, null, "한 줄 소개", null, null);

		program.updateInfo(change, OPERATOR_UUID);

		assertThat(program.getAdultPrice()).isEqualTo(50000);
		assertThat(program.getName()).isEqualTo("템플스테이");
		assertThat(program.getSummary()).isEqualTo("한 줄 소개");
		assertThat(program.getContactEmail()).isNull();
	}

	@Test
	void updateInfo_clearEndDateMakesProgramPermanent() {
		Program program = program(START, START.plusMonths(1));
		ProgramInfoChange change = new ProgramInfoChange(null, null, null, null, null, null, null, null, null,
			null, null, true, null, null, null, null);

		program.updateInfo(change, OPERATOR_UUID);

		assertThat(program.getEndDate()).isNull();
	}

	private static Program program(LocalDate startDate, LocalDate endDate) {
		return Program.builder()
			.templeUuid(UUID.randomUUID().toString())
			.name("템플스테이")
			.category(ProgramCategory.TEMPLE_STAY)
			.adultPrice(70000)
			.youthPrice(50000)
			.startDate(startDate)
			.endDate(endDate)
			.rules("이용규칙")
			.createdBy(OPERATOR_UUID)
			.build();
	}
}
