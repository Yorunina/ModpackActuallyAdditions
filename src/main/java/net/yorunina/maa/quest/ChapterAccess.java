package net.yorunina.maa.quest;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public record ChapterAccess(boolean restricted, Set<Long> chapters) {
    public static final ChapterAccess ALL = new ChapterAccess(false, Set.of());
    private static final Map<String, ChapterAccess> BY_BODY = new HashMap<>();

    public ChapterAccess {
        chapters = Set.copyOf(chapters);
    }

    public static void restrict(String body, String... ids) {
        var chapters = Arrays.stream(ids).map(id -> Long.parseUnsignedLong(id, 16)).collect(Collectors.toSet());
        BY_BODY.put(body, new ChapterAccess(true, chapters));
    }

    public static ChapterAccess forBody(String body) {
        return BY_BODY.getOrDefault(body, ALL);
    }

    public boolean allows(long chapter) {
        return !restricted || chapters.contains(chapter);
    }
}
