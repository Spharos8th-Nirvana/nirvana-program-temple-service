package com.nirvana.programtemple.temple.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.temple.dto.response.StampDesignResponse;
import com.nirvana.programtemple.temple.entity.StampDesign;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.repository.StampDesignRepository;

@ExtendWith(MockitoExtension.class)
class StampDesignQueryServiceTest {

	private static final UUID TEMPLE_UUID = UUID.randomUUID();
	private static final UUID OPERATOR_UUID = UUID.randomUUID();
	private static final Long TEMPLE_ID = 1L;

	@Mock
	private StampDesignRepository stampDesignRepository;

	@Mock
	private TempleReader templeReader;

	@Mock
	private OperatorPermissionChecker permissionChecker;

	@InjectMocks
	private StampDesignQueryService queryService;

	@Test
	void listDesigns_returnsVersionsInRepositoryOrder() {
		Temple temple = Temple.builder().name("청연사").createdBy(OPERATOR_UUID.toString()).build();
		ReflectionTestUtils.setField(temple, "id", TEMPLE_ID);
		given(templeReader.getTemple(TEMPLE_UUID)).willReturn(temple);
		given(stampDesignRepository.findByTempleIdOrderByVersionNoDesc(TEMPLE_ID))
			.willReturn(List.of(design(3), design(2), design(1)));

		List<StampDesignResponse> responses = queryService.listDesigns(TEMPLE_UUID, OPERATOR_UUID);

		assertThat(responses).extracting(StampDesignResponse::versionNo).containsExactly(3, 2, 1);
		verify(permissionChecker).check(OPERATOR_UUID, TEMPLE_UUID, OperatorAction.TEMPLE_UPDATE);
	}

	private static StampDesign design(int versionNo) {
		return StampDesign.builder().templeId(TEMPLE_ID).versionNo(versionNo).mediaUuid(UUID.randomUUID().toString())
			.name("도안 " + versionNo).createdBy(OPERATOR_UUID.toString()).build();
	}
}
