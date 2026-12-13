package com.apexcode.common.security.community;

import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.security.exception.ServiceException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/** 两端统一按 Unicode 码点校验正文、标签与审核理由。 */
public final class CommunityInput {
    public static final int MAX_PAGE_SIZE = 100;
    public static final int MAX_POST_TITLE = 120;
    public static final int MAX_POST_CONTENT = 10_000;
    public static final int MAX_COMMENT_CONTENT = 2_000;
    public static final int MAX_QUESTION_CONTENT = 2_000;
    public static final int MAX_TAG_COUNT = 8;
    public static final int MAX_TAG_LENGTH = 24;
    public static final int MAX_REASON_LENGTH = 500;

    private CommunityInput() { }

    public static <T> T enumValue(String value, Function<String, T> parser) {
        if (value == null || value.isBlank()) throw invalid();
        try {
            return parser.apply(value.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw invalid();
        }
    }

    public static String requiredText(String value, int maxCodePoints) {
        if (value == null) throw invalid();
        String normalized = value.strip();
        int count = normalized.codePointCount(0, normalized.length());
        if (normalized.isEmpty() || count > maxCodePoints) throw invalid();
        return normalized;
    }

    public static String optionalText(String value, int maxCodePoints) {
        if (value == null || value.isBlank()) return null;
        return requiredText(value, maxCodePoints);
    }

    public static List<Tag> tags(List<String> values) {
        if (values == null || values.size() > MAX_TAG_COUNT) throw invalid();
        LinkedHashMap<String, Tag> unique = new LinkedHashMap<>();
        for (String value : values) {
            String name = requiredText(value, MAX_TAG_LENGTH);
            String key = name.toLowerCase(Locale.ROOT);
            unique.putIfAbsent(key, new Tag(key, name));
        }
        return new ArrayList<>(unique.values());
    }

    public static int pageNumber(int value) { return Math.max(1, value); }
    public static int pageSize(int value) { return Math.clamp(value, 1, MAX_PAGE_SIZE); }
    public static long pageOffset(int page, int size) { return (pageNumber(page) - 1L) * pageSize(size); }

    public static void requirePositiveId(Long value) {
        if (value == null || value <= 0) throw invalid();
    }

    public static ServiceException invalid() {
        return new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
    }

    public static final class Tag {
        private final String key;
        private final String name;

        public Tag(String key, String name) {
            this.key = key;
            this.name = name;
        }

        public String getKey() { return key; }
        public String getName() { return name; }
    }
}
