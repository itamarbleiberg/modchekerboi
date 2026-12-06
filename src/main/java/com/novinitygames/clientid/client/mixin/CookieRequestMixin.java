package com.novinitygames.clientid.client.mixin;

import com.novinitygames.clientid.client.util.ClientReport;
import net.minecraft.client.network.ClientCommonNetworkHandler;
import net.minecraft.client.network.ClientConfigurationNetworkHandler;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.packet.c2s.common.CustomPayloadC2SPacket;
import net.minecraft.network.packet.s2c.common.CookieRequestS2CPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Answers a Paper server's ClientID check. The report is sent just before Minecraft sends its normal
 * answer to the cookie request, so it always reaches the server first. A server that gets the cookie
 * answer without a report knows the player doesn't have this mod.
 */
@Mixin(ClientCommonNetworkHandler.class)
public abstract class CookieRequestMixin {
    @Shadow
    @Final
    protected ClientConnection connection;

    // After forceMainThread: that call re-queues the packet from the network thread and throws, so
    // this only runs once, on the client thread, where it is safe to read the resource pack list.
    @Inject(
            method = "onCookieRequest",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/NetworkThreadUtils;forceMainThread(Lnet/minecraft/network/packet/Packet;Lnet/minecraft/network/listener/PacketListener;Lnet/minecraft/network/PacketApplyBatcher;)V",
                    shift = At.Shift.AFTER
            )
    )
    private void clientid$sendReport(CookieRequestS2CPacket packet, CallbackInfo ci) {
        if ((Object) this instanceof ClientConfigurationNetworkHandler && ClientReport.REQUEST_KEY.equals(packet.key())) {
            this.connection.send(new CustomPayloadC2SPacket(ClientReport.create()));
        }
    }
}
