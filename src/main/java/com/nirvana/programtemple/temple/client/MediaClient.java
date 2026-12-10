package com.nirvana.programtemple.temple.client;

import java.util.List;
import java.util.UUID;

// 사찰 도메인이 미디어 서비스(media-service)에 묻는 것
public interface MediaClient {

	// 파일들이 userUuid 가 올린, 아직 어디에도 연결되지 않은 파일인지 확인한다
	// Media 가 응답하지 않으면 TempleErrorCode.MEDIA_SERVICE_UNAVAILABLE 을 던진다 (MED-INT-01)
	MediaAttachability checkAttachable(UUID userUuid, List<UUID> mediaUuids);
}
