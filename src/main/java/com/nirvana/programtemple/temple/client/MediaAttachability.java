package com.nirvana.programtemple.temple.client;

import java.util.List;
import java.util.UUID;

// Media 연결 가능 여부 확인 결과. 파일이 하나라도 안 되면 attachable 은 false 다
public record MediaAttachability(boolean attachable, List<Item> results) {

	// reason: MEDIA_NOT_FOUND, MEDIA_NOT_OWNED, MEDIA_ALREADY_ATTACHED (연결 가능하면 null)
	public record Item(UUID mediaUuid, boolean attachable, String reason) {
	}
}
