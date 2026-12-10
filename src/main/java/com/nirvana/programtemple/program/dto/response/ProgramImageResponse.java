package com.nirvana.programtemple.program.dto.response;

import java.util.List;

import com.nirvana.programtemple.program.entity.ProgramMedia;

// 프로그램 이미지 한 장. 목록 순서가 노출 순서다
public record ProgramImageResponse(
	String mediaUuid,
	String mediaUrl,
	Boolean thumbnailed
) {

	public static ProgramImageResponse from(ProgramMedia media) {
		return new ProgramImageResponse(media.getMediaUuid(), media.getMediaUrl(), media.getThumbnailed());
	}

	public static List<ProgramImageResponse> listOf(List<ProgramMedia> media) {
		return media.stream().map(ProgramImageResponse::from).toList();
	}
}
