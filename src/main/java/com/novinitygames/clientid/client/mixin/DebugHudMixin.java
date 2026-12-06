package com.novinitygames.clientid.client.mixin;

import com.novinitygames.clientid.client.ClientIDClient;
import net.minecraft.client.gui.hud.DebugHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DebugHud.class)
public class DebugHudMixin {
    // Cancels the method that toggles the rendering/tick charts (Shift+F3 combos)
    @Inject(method = "toggleRenderingAndTickCharts", at = @At("HEAD"), cancellable = true)
    private void onToggleRenderingAndTickCharts(CallbackInfo ci) {
        if (ClientIDClient.pieChartDisabled)
            ci.cancel();
    }

    // Cancels packet-size / ping chart toggling (the other debug-chart group)
    @Inject(method = "togglePacketSizeAndPingCharts", at = @At("HEAD"), cancellable = true)
    private void onTogglePacketSizeAndPingCharts(CallbackInfo ci) {
        if (ClientIDClient.pieChartDisabled)
            ci.cancel();
    }

    // prevent small rendering chart
    @Inject(method = "toggleRenderingChart", at = @At("HEAD"), cancellable = true)
    private void onToggleRenderingChart(CallbackInfo ci) {
        if (ClientIDClient.pieChartDisabled)
            ci.cancel();
    }

    // The toggles above only stop a chart from being switched on. A chart that was already open
    // (for example opened in singleplayer before joining) stayed open and kept working. These make
    // every chart report as hidden. shouldShowRenderingChart also decides whether the profiler
    // feeds the pie chart, so the pie chart gets no data either.
    @Inject(method = "shouldShowRenderingChart", at = @At("HEAD"), cancellable = true)
    private void hideRenderingChart(CallbackInfoReturnable<Boolean> cir) {
        if (ClientIDClient.pieChartDisabled)
            cir.setReturnValue(false);
    }

    @Inject(method = "shouldRenderTickCharts", at = @At("HEAD"), cancellable = true)
    private void hideTickCharts(CallbackInfoReturnable<Boolean> cir) {
        if (ClientIDClient.pieChartDisabled)
            cir.setReturnValue(false);
    }

    @Inject(method = "shouldShowPacketSizeAndPingCharts", at = @At("HEAD"), cancellable = true)
    private void hidePacketSizeAndPingCharts(CallbackInfoReturnable<Boolean> cir) {
        if (ClientIDClient.pieChartDisabled)
            cir.setReturnValue(false);
    }
}
