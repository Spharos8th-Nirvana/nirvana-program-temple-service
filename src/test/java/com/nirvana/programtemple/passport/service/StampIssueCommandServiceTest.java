package com.nirvana.programtemple.passport.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nirvana.programtemple.passport.entity.StampTemplateReference;
import com.nirvana.programtemple.passport.entity.UserPassport;
import com.nirvana.programtemple.passport.event.BookingCompletedPayload;
import com.nirvana.programtemple.passport.repository.StampTemplateReferenceRepository;

@ExtendWith(MockitoExtension.class)
class StampIssueCommandServiceTest {

	private static final UUID USER_UUID = UUID.randomUUID();
	private static final String TEMPLE_UUID = UUID.randomUUID().toString();
	private static final String BOOKING_UUID = UUID.randomUUID().toString();

	@Mock
	private StampTemplateReferenceRepository referenceRepository;

	@Mock
	private PassportCommandService passportCommandService;

	@Mock
	private StampIssuer stampIssuer;

	@InjectMocks
	private StampIssueCommandService stampIssueCommandService;

	@Test
	void issue_createsPassportThenIssuesStampWhenTempleHasTemplate() {
		StampTemplateReference template = template();
		UserPassport passport = UserPassport.of(USER_UUID);
		given(referenceRepository.findById(TEMPLE_UUID)).willReturn(Optional.of(template));
		given(passportCommandService.getOrCreate(USER_UUID)).willReturn(passport);

		stampIssueCommandService.issue("e-1", "BookingCompleted", payload());

		then(stampIssuer).should().issue("e-1", "BookingCompleted", passport, template, BOOKING_UUID);
	}

	@Test
	void issue_skipsWhenTempleHasNoTemplate() {
		given(referenceRepository.findById(TEMPLE_UUID)).willReturn(Optional.empty());

		stampIssueCommandService.issue("e-1", "BookingCompleted", payload());

		then(passportCommandService).should(never()).getOrCreate(any());
		then(stampIssuer).should(never()).issue(any(), any(), any(), any(), any());
	}

	private static BookingCompletedPayload payload() {
		return new BookingCompletedPayload(BOOKING_UUID, USER_UUID.toString(), TEMPLE_UUID);
	}

	private static StampTemplateReference template() {
		return StampTemplateReference.of(TEMPLE_UUID, UUID.randomUUID().toString(), "연꽃 도장",
			UUID.randomUUID().toString(), 1L);
	}
}
