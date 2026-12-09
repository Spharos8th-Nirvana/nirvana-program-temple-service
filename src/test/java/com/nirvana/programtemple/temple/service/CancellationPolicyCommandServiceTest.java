package com.nirvana.programtemple.temple.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.CommonErrorCode;
import com.nirvana.programtemple.temple.dto.request.CancellationPolicyRuleRequest;
import com.nirvana.programtemple.temple.dto.request.ReplaceCancellationPolicyRequest;
import com.nirvana.programtemple.temple.dto.response.CancellationPolicyResponse;
import com.nirvana.programtemple.temple.entity.CancellationPolicyRule;
import com.nirvana.programtemple.temple.entity.CancellationPolicySet;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;
import com.nirvana.programtemple.temple.repository.CancellationPolicyRuleRepository;
import com.nirvana.programtemple.temple.repository.CancellationPolicySetRepository;
import com.nirvana.programtemple.temple.repository.TempleRepository;

@ExtendWith(MockitoExtension.class)
class CancellationPolicyCommandServiceTest {

	private static final long TEMPLE_ID = 7L;
	private static final long SET_ID = 70L;
	private static final UUID OPERATOR_UUID = UUID.randomUUID();

	@Mock
	private TempleRepository templeRepository;

	@Mock
	private CancellationPolicySetRepository setRepository;

	@Mock
	private CancellationPolicyRuleRepository ruleRepository;

	@Mock
	private CancellationPolicyValidator validator;

	@Mock
	private OperatorPermissionChecker permissionChecker;

	@Mock
	private CancellationPolicyEventRecorder eventRecorder;

	@InjectMocks
	private CancellationPolicyCommandService commandService;

	@Test
	void replacePolicy_createsNextVersionDeactivatesOldAndRecordsEvent() {
		Temple temple = temple();
		given(templeRepository.findByUuidForVersionIncrement(temple.getUuid())).willReturn(Optional.of(temple));
		given(setRepository.findMaxVersionNo(TEMPLE_ID)).willReturn(2);
		given(setRepository.save(any(CancellationPolicySet.class))).willAnswer(invocation -> {
			CancellationPolicySet set = invocation.getArgument(0);
			ReflectionTestUtils.setField(set, "id", SET_ID);
			return set;
		});
		given(ruleRepository.saveAll(anyIterable())).willAnswer(invocation -> invocation.getArgument(0));
		ReplaceCancellationPolicyRequest request = new ReplaceCancellationPolicyRequest(List.of(
			new CancellationPolicyRuleRequest(3, 50), new CancellationPolicyRuleRequest(7, 100)));

		CancellationPolicyResponse response = commandService.replacePolicy(UUID.fromString(temple.getUuid()), request,
			OPERATOR_UUID);

		verify(permissionChecker).check(OPERATOR_UUID, UUID.fromString(temple.getUuid()),
			OperatorAction.TEMPLE_UPDATE);
		InOrder order = inOrder(setRepository);
		order.verify(setRepository).deactivateAllByTempleId(TEMPLE_ID);
		order.verify(setRepository).save(any(CancellationPolicySet.class));
		assertThat(response.versionNo()).isEqualTo(3);
		assertThat(response.rules()).extracting("deadlineDaysBefore", "refundRate")
			.containsExactly(tuple(7, 100), tuple(3, 50));
		assertThat(temple.getActivePolicySetUuid()).isEqualTo(response.policySetUuid());
		verify(eventRecorder).recordActivated(any(Temple.class), any(CancellationPolicySet.class), anyList());
	}

	@Test
	void replacePolicy_firstTime_startsAtVersionOne() {
		Temple temple = temple();
		given(templeRepository.findByUuidForVersionIncrement(temple.getUuid())).willReturn(Optional.of(temple));
		given(setRepository.findMaxVersionNo(TEMPLE_ID)).willReturn(0);
		given(setRepository.save(any(CancellationPolicySet.class))).willAnswer(invocation -> invocation.getArgument(0));
		given(ruleRepository.saveAll(anyIterable())).willAnswer(invocation -> invocation.getArgument(0));

		CancellationPolicyResponse response = commandService.replacePolicy(UUID.fromString(temple.getUuid()),
			new ReplaceCancellationPolicyRequest(List.of(new CancellationPolicyRuleRequest(0, 0))), OPERATOR_UUID);

		assertThat(response.versionNo()).isEqualTo(1);
	}

	@Test
	void replacePolicy_withoutPermission_changesNothing() {
		UUID templeUuid = UUID.randomUUID();
		willThrow(new BusinessException(CommonErrorCode.FORBIDDEN)).given(permissionChecker)
			.check(OPERATOR_UUID, templeUuid, OperatorAction.TEMPLE_UPDATE);

		assertThatThrownBy(() -> commandService.replacePolicy(templeUuid,
			new ReplaceCancellationPolicyRequest(List.of(new CancellationPolicyRuleRequest(1, 10))), OPERATOR_UUID))
			.isInstanceOf(BusinessException.class);

		verifyNoInteractions(setRepository, ruleRepository, eventRecorder);
	}

	@Test
	void replacePolicy_withUnknownTemple_throwsTempleNotFound() {
		UUID templeUuid = UUID.randomUUID();
		given(templeRepository.findByUuidForVersionIncrement(templeUuid.toString())).willReturn(Optional.empty());

		assertThatThrownBy(() -> commandService.replacePolicy(templeUuid,
			new ReplaceCancellationPolicyRequest(List.of(new CancellationPolicyRuleRequest(1, 10))), OPERATOR_UUID))
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(TempleErrorCode.TEMPLE_NOT_FOUND));

		verifyNoInteractions(ruleRepository, eventRecorder);
	}

	private static List<CancellationPolicyRule> anyList() {
		return org.mockito.ArgumentMatchers.anyList();
	}

	private static Temple temple() {
		Temple temple = Temple.builder()
			.name("테스트 사찰")
			.region("11")
			.postalCode("00000")
			.address("테스트 주소")
			.contactNumber("000-0000-0000")
			.createdBy(OPERATOR_UUID.toString())
			.build();
		ReflectionTestUtils.setField(temple, "id", TEMPLE_ID);
		return temple;
	}
}
