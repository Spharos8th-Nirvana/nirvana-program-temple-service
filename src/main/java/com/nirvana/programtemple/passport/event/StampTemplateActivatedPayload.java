package com.nirvana.programtemple.passport.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nirvana.programtemple.common.event.EventPayload;
import com.nirvana.programtemple.common.event.InvalidEventException;

// StampTemplateActivated (temple → passport). 사찰이 도안을 활성화할 때마다 오고, 현재 활성 도안을 담는다
// [임의] 통합본에 없는 이벤트라 temple 의 StampDesignEventRecorder 와 맞춰 정했다
@JsonIgnoreProperties(ignoreUnknown = true)
public record StampTemplateActivatedPayload(String templeUuid, String templateUuid, Integer versionNo, String name,
	String mediaUuid, Long sourceVersion) implements EventPayload {

	public static final String EVENT_TYPE = "StampTemplateActivated";

	@Override
	public void validate() {
		EventPayload.requireUuid(templeUuid, "templeUuid");
		EventPayload.requireUuid(templateUuid, "templateUuid");
		EventPayload.requireUuid(mediaUuid, "mediaUuid");
		EventPayload.requireText(name, "name");
		if (sourceVersion == null) {
			throw new InvalidEventException("Payload is missing sourceVersion");
		}
	}
}
