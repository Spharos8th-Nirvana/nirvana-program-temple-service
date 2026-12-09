package com.nirvana.programtemple.temple.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.dto.response.CancellationPolicyResponse;
import com.nirvana.programtemple.temple.entity.CancellationPolicyRule;
import com.nirvana.programtemple.temple.entity.CancellationPolicySet;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;
import com.nirvana.programtemple.temple.repository.CancellationPolicyRuleRepository;
import com.nirvana.programtemple.temple.repository.CancellationPolicySetRepository;

@ExtendWith(MockitoExtension.class)
class CancellationPolicyQueryServiceTest {

	private static final long TEMPLE_ID = 7L;
	private static final long SET_ID = 70L;
	private static final UUID OPERATOR_UUID = UUID.randomUUID();

	@Mock
	private TempleReader templeReader;

	@Mock
	private CancellationPolicySetRepository setRepository;

	@Mock
	private CancellationPolicyRuleRepository ruleRepository;

	@Mock
	private OperatorPermissionChecker permissionChecker;

	@InjectMocks
	private CancellationPolicyQueryService queryService;

	@Test
	void getActivePolicy_returnsActiveSetWithRules() {
		Temple temple = temple();
		UUID templeUuid = UUID.fromString(temple.getUuid());
		CancellationPolicySet set = CancellationPolicySet.builder().templeId(TEMPLE_ID).versionNo(2)
			.createdBy(OPERATOR_UUID.toString()).build();
		ReflectionTestUtils.setField(set, "id", SET_ID);
		given(templeReader.getTemple(templeUuid)).willReturn(temple);
		given(setRepository.findByTempleIdAndActiveTrue(TEMPLE_ID)).willReturn(Optional.of(set));
		given(ruleRepository.findAllByPolicySetIdOrderByDeadlineDaysBeforeDesc(SET_ID)).willReturn(List.of(
			CancellationPolicyRule.builder().policySetId(SET_ID).deadlineDaysBefore(7).refundRate(100).build(),
			CancellationPolicyRule.builder().policySetId(SET_ID).deadlineDaysBefore(0).refundRate(0).build()));

		CancellationPolicyResponse response = queryService.getActivePolicy(templeUuid, OPERATOR_UUID);

		verify(permissionChecker).check(OPERATOR_UUID, templeUuid, OperatorAction.TEMPLE_READ);
		assertThat(response.versionNo()).isEqualTo(2);
		assertThat(response.rules()).extracting("deadlineDaysBefore", "refundRate")
			.containsExactly(tuple(7, 100), tuple(0, 0));
	}

	@Test
	void getActivePolicy_withoutPolicy_throwsNotFound() {
		Temple temple = temple();
		UUID templeUuid = UUID.fromString(temple.getUuid());
		given(templeReader.getTemple(templeUuid)).willReturn(temple);
		given(setRepository.findByTempleIdAndActiveTrue(TEMPLE_ID)).willReturn(Optional.empty());

		assertThatThrownBy(() -> queryService.getActivePolicy(templeUuid, OPERATOR_UUID))
			.isInstanceOfSatisfying(BusinessException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(TempleErrorCode.CANCELLATION_POLICY_NOT_FOUND));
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
