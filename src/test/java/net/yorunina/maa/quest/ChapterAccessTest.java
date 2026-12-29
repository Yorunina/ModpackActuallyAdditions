package net.yorunina.maa.quest;

public final class ChapterAccessTest {
    public static void main(String[] args) {
        long harbor = 0x355D9D3213C9B000L;
        long other = 0x1A13L;
        ChapterAccess.restrict("rogue_hunt", "355D9D3213C9B000");
        var hunter = ChapterAccess.forBody("rogue_hunt");
        assert hunter.restricted() && hunter.allows(harbor) && !hunter.allows(other);
        assert ChapterAccess.forBody("default").allows(other);
        assert ChapterAccess.forBody("ordinary").allows(harbor);
        ChapterAccess.restrict("empty");
        assert !ChapterAccess.forBody("empty").allows(harbor);
        ChapterAccess.restrict("other", "1A13", "355D9D3213C9B000");
        assert ChapterAccess.forBody("other").allows(other);
        assert !hunter.allows(other);
    }
}
