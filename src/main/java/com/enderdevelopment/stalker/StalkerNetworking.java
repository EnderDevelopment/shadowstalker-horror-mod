package com.enderdevelopment.stalker;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

/** Networking: server -> client glitch packet. */
public final class StalkerNetworking {
    public record GlitchPayload(int intensity, int durationTicks) implements CustomPacketPayload {
        public static final Type<GlitchPayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(StalkerMod.MOD_ID, "glitch"));

        public static final StreamCodec<RegistryFriendlyByteBuf, GlitchPayload> STREAM_CODEC =
                StreamCodec.ofMember(GlitchPayload::write, GlitchPayload::read);

        private static GlitchPayload read(RegistryFriendlyByteBuf buf) {
            return new GlitchPayload(buf.readVarInt(), buf.readVarInt());
        }

        private void write(RegistryFriendlyByteBuf buf) {
            buf.writeVarInt(intensity);
            buf.writeVarInt(durationTicks);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private StalkerNetworking() {}

    public static void init() {
        PayloadTypeRegistry.playS2C().register(GlitchPayload.TYPE, GlitchPayload.STREAM_CODEC);
    }

    public static void sendGlitch(ServerPlayer player, int intensity, int durationTicks) {
        ServerPlayNetworking.send(player, new GlitchPayload(intensity, durationTicks));
    }
}
