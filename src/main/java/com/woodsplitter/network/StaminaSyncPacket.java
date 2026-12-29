package com.woodsplitter.network;

import com.woodsplitter.stamina.StaminaManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/* Client-side handler lives in ClientStamina and is only loaded on the client. */
public class StaminaSyncPacket {
    private final float stamina;
    private final boolean locked;

    public StaminaSyncPacket(float stamina, boolean locked) {
        this.stamina = stamina;
        this.locked = locked;
    }

    public static StaminaSyncPacket decode(FriendlyByteBuf buf) {
        return new StaminaSyncPacket(buf.readFloat(), buf.readBoolean());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeFloat(stamina);
        buf.writeBoolean(locked);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        float stamina = this.stamina;
        boolean locked = this.locked;
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.woodsplitter.client.ClientStamina.set(stamina, locked)));
        context.setPacketHandled(true);
    }

    public static float maxStamina() {
        return StaminaManager.MAX;
    }
}
