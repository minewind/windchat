package com.windfire.windchat.mixin;

import com.windfire.windchat.WindChatClient;
import com.windfire.windchat.core.Pipeline;
import com.windfire.windchat.core.Tabs;
import com.windfire.windchat.ui.ChatBox;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
    @Inject(method = "addMessage", at = @At("HEAD"), cancellable = true)
    private void windchat$capture(Component contents, MessageSignature signature, GuiMessageSource source,
                                  GuiMessageTag tag, CallbackInfo ci) {
        if (Pipeline.onMessage(contents)) ci.cancel();
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V",
            at = @At("HEAD"), cancellable = true)
    private void windchat$render(GuiGraphicsExtractor graphics, Font font, int ticks, int mouseX, int mouseY,
                                 ChatComponent.DisplayMode displayMode, boolean changeCursorOnInsertions, CallbackInfo ci) {
        ChatBox.render(graphics, mouseX, mouseY, displayMode.foreground);
        ci.cancel();
    }

    @Inject(method = "captureClickableText", at = @At("HEAD"), cancellable = true)
    private void windchat$clickableText(ActiveTextCollector collector, int screenHeight, int ticks,
                                        ChatComponent.DisplayMode displayMode, CallbackInfo ci) {
        ChatBox.collectClickableText(collector);
        ci.cancel();
    }

    @Inject(method = "scrollChat", at = @At("HEAD"), cancellable = true)
    private void windchat$scroll(int amount, CallbackInfo ci) {
        ChatBox.scrollLines(amount);
        ci.cancel();
    }

    @Inject(method = "clearMessages", at = @At("HEAD"))
    private void windchat$clear(boolean history, CallbackInfo ci) {
        if (!WindChatClient.config.keepChatHistory) Tabs.clear();
    }
}
