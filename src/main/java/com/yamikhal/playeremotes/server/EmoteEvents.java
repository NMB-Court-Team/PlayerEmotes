package com.yamikhal.playeremotes.server;

import com.yamikhal.playeremotes.network.EmoteNetwork;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Server-thread notifications for emotes that start or end.
 *
 * <p>A solo start is reported after that emote is stored and broadcast, and only when it has no partnership.
 * A partnership start is reported once, with the play that is about to be broadcast.
 * A partnership stop is reported from forget before that method looks up the running emote.
 * The notification still happens when no running emote matches that partnership, and a different running emote is left in place.
 * When it matches, the running emote is removed after the notification.
 * A solo stop is reported after {@code EmoteTracker.stop} has removed a running emote and before the stop packet
 * is broadcast. Its partnership id is 0. A partnership end calls forget first, so {@code stop} does not report it again.
 *
 * <p>Listeners run on the server thread. An exception from a listener aborts the rest of that
 * notification and the bookkeeping that follows it in the same call.
 */
public final class EmoteEvents {
    private static final CopyOnWriteArrayList<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    private EmoteEvents() {}

    /**
     * Adds a listener. The same instance can be added more than once and then runs more than once.
     *
     * @param listener the listener to call on the server thread
     */
    public static void register(Listener listener) {
        LISTENERS.add(listener);
    }

    static void soloStarted(ServerPlayer player, ResourceLocation animation, EmoteNetwork.Options options) {
        for (Listener listener : LISTENERS) {
            listener.soloStarted(player, animation, options);
        }
    }

    static void stopped(UUID player, int partnership) {
        for (Listener listener : LISTENERS) {
            listener.stopped(player, partnership);
        }
    }

    static void partnerStarted(EmoteNetwork.PartnerPlay play) {
        for (Listener listener : LISTENERS) {
            listener.partnerStarted(play);
        }
    }

    public interface Listener {
        /**
         * A solo emote is now running.
         *
         * @param player the player who started it
         * @param animation the animation that is running
         * @param options sound, prop and blend options sent with the emote
         */
        default void soloStarted(ServerPlayer player, ResourceLocation animation, EmoteNetwork.Options options) {}

        /**
         * A partnership is forgetting this player, or a solo emote has just been removed.
         *
         * forget always calls this first. A running emote that belongs to another partnership stays.
         * stop calls this only after removing a running emote, and then broadcasts the stop packet.
         *
         * @param player the player being forgotten or stopped
         * @param partnership the partnership id from forget, or 0 when stop removed an emote with no partnership
         */
        default void stopped(UUID player, int partnership) {}

        /**
         * A partnership has been formed.
         *
         * @param play the play about to be broadcast
         */
        default void partnerStarted(EmoteNetwork.PartnerPlay play) {}
    }
}
