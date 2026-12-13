package com.apexcode.friend.community;

import com.apexcode.common.security.community.CommunityInput;
import com.apexcode.common.security.exception.ServiceException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

class CommunityInputTest {
    @Test
    void normalizesTagsCaseInsensitivelyAndKeepsDisplayOrder() {
        var tags = CommunityInput.tags(List.of(" Graph ", "graph", "队伍赛后复盘"));
        assertEquals(2, tags.size());
        assertEquals("graph", tags.getFirst().getKey());
        assertEquals("Graph", tags.getFirst().getName());
        assertEquals("队伍赛后复盘", tags.getLast().getName());
    }

    @Test
    void countsUnicodeCodePointsAndBoundsSearchableCollections() {
        String emojiText = "😀".repeat(CommunityInput.MAX_TAG_LENGTH);
        assertEquals(emojiText, CommunityInput.requiredText(emojiText, CommunityInput.MAX_TAG_LENGTH));
        assertThrows(ServiceException.class,
                () -> CommunityInput.requiredText(emojiText + "😀", CommunityInput.MAX_TAG_LENGTH));
        assertEquals(100, CommunityInput.pageSize(Integer.MAX_VALUE));
        assertEquals(1, CommunityInput.pageNumber(Integer.MIN_VALUE));
        assertEquals(0, CommunityInput.pageOffset(Integer.MIN_VALUE, Integer.MAX_VALUE));
    }

    @Test
    void normalizationIsIndependentOfHostLocale() {
        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            assertEquals("i", CommunityInput.tags(List.of("I")).getFirst().getKey());
        } finally {
            Locale.setDefault(original);
        }
    }
}
