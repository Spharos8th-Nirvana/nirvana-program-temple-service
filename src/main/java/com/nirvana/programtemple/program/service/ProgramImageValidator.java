package com.nirvana.programtemple.program.service;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.program.dto.request.ReplaceProgramImagesRequest.Item;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;

// 교체할 이미지 목록 검사 (PRG-I-002·003). 빈 목록은 통과시키고, 판매 중인지는 서비스가 본다
@Component
public class ProgramImageValidator {

	static final int MAX_IMAGES = 10;

	// [임의] Media 가 만드는 파일 주소는 media/{mediaUuid}.확장자 로 끝난다 (12/08 결정: 형식만 확인)
	private static final Pattern EXTENSION = Pattern.compile("\\.(jpg|png|webp)$");

	public void validate(List<Item> items) {
		if (items.isEmpty()) {
			return;
		}
		if (items.size() > MAX_IMAGES || countThumbnails(items) != 1 || hasDuplicate(items)
			|| !items.stream().allMatch(ProgramImageValidator::pointsToOwnFile)) {
			throw new BusinessException(ProgramErrorCode.INVALID_PROGRAM_IMAGES);
		}
	}

	private static long countThumbnails(List<Item> items) {
		return items.stream().filter(Item::thumbnailed).count();
	}

	private static boolean hasDuplicate(List<Item> items) {
		return items.stream().map(Item::mediaUuid).distinct().count() != items.size();
	}

	// 주소가 같은 줄의 mediaUuid 파일을 가리키는지 본다
	private static boolean pointsToOwnFile(Item item) {
		String url = item.mediaUrl().toLowerCase(Locale.ROOT);
		return EXTENSION.matcher(url).find()
			&& url.substring(0, url.lastIndexOf('.')).endsWith("media/" + item.mediaUuid());
	}
}
