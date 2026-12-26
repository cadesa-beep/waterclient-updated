package dev.waterclient.network;

import dev.waterclient.config.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import io.netty.channel.ChannelFutureListener;
import net.minecraft.network.protocol.Packet;

import java.util.ArrayDeque;
import java.util.Queue;

/** Outgoing packet pause for integrated-server testing only. */
public final class PacketPause {
    private record Pending(Packet<?> packet, ChannelFutureListener listener) {}
    private static final Queue<Pending> QUEUE = new ArrayDeque<>();
    private static Connection connection;
    private static boolean flushing;
    private static final int MAX_QUEUED = 256;

    private PacketPause() {}

    public static boolean shouldHold(Minecraft mc) {
        return !flushing && Config.on("pausepackets") && mc.hasSingleplayerServer()
                && mc.getSingleplayerServer() != null && !mc.getSingleplayerServer().isPublished()
                && mc.getConnection() != null;
    }

    public static boolean hold(Minecraft mc, Connection source, Packet<?> packet, ChannelFutureListener listener) {
        if (!shouldHold(mc)) return false;
        synchronized (QUEUE) {
            if (QUEUE.size() >= MAX_QUEUED) return false;
            connection = source;
            QUEUE.add(new Pending(packet, listener));
            return true;
        }
    }

    public static void tick(Minecraft mc) {
        if (!mc.hasSingleplayerServer() || mc.getSingleplayerServer() == null
                || mc.getSingleplayerServer().isPublished() || mc.getConnection() == null) {
            clear();
            return;
        }
        if (!Config.on("pausepackets")) flush();
    }

    private static void flush() {
        Queue<Pending> pending = new ArrayDeque<>();
        Connection target;
        synchronized (QUEUE) {
            if (QUEUE.isEmpty()) return;
            pending.addAll(QUEUE);
            QUEUE.clear();
            target = connection;
            connection = null;
        }
        if (target == null) return;
        flushing = true;
        try {
            Pending item;
            while ((item = pending.poll()) != null) target.send(item.packet(), item.listener());
        } finally {
            flushing = false;
        }
    }

    private static void clear() {
        synchronized (QUEUE) { QUEUE.clear(); connection = null; }
    }
}
