package net.yorunina.maa.networks;

import dev.architectury.networking.NetworkManager;
import dev.architectury.networking.simple.BaseS2CMessage;
import dev.architectury.networking.simple.MessageType;
import net.minecraft.network.FriendlyByteBuf;
import net.yorunina.maa.client.ClientQuestChapters;
import net.yorunina.maa.quest.ChapterAccess;

import java.util.HashSet;

public final class SyncChapterAccessMessage extends BaseS2CMessage {
    private final ChapterAccess access;

    public SyncChapterAccessMessage(ChapterAccess access) {
        this.access = access;
    }

    public SyncChapterAccessMessage(FriendlyByteBuf buffer) {
        this(buffer.readBoolean() ? new ChapterAccess(true, buffer.readCollection(HashSet::new, FriendlyByteBuf::readLong))
                : ChapterAccess.ALL);
    }

    public MessageType getType() {
        return MAAQuestNetHandler.SYNC_CHAPTER_ACCESS;
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeBoolean(access.restricted());
        if (access.restricted()) buffer.writeCollection(access.chapters(), FriendlyByteBuf::writeLong);
    }

    public void handle(NetworkManager.PacketContext context) {
        ClientQuestChapters.update(access);
    }
}
