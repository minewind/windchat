package com.windfire.windchat.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import com.windfire.windchat.core.Tab;
import com.windfire.windchat.core.Tabs;
import com.windfire.windchat.mc.Game;
import com.windfire.windchat.ui.ChatBox;
import com.windfire.windchat.ui.LinkScreen;
import java.net.URI;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {
    @Shadow protected EditBox input;

    @Shadow public abstract String normalizeChatMessage(String message);

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void windchat$placeInput(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
        if (this.input != null) ChatBox.placeInput(this.input);
    }

    @Redirect(method = "extractRenderState",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
    private void windchat$noInputBar(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int color) {
    }

    @ModifyArg(method = "init", index = 9,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/CommandSuggestions;<init>(Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/gui/screens/Screen;Lnet/minecraft/client/gui/components/EditBox;Lnet/minecraft/client/gui/Font;ZZIIZI)V"))
    private int windchat$solidSuggestions(int fillColor) {
        return 0xF6080A0E;
    }

    @Inject(method = "mouseClicked",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/input/MouseButtonEvent;button()I"),
            cancellable = true)
    private void windchat$click(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        boolean left = event.button() == InputConstants.MOUSE_BUTTON_LEFT;
        boolean right = event.button() == InputConstants.MOUSE_BUTTON_RIGHT;
        if (ChatBox.mouseClicked(event.x(), event.y(), left, right)) cir.setReturnValue(true);
    }

    @Inject(method = "handleComponentClicked", at = @At("HEAD"), cancellable = true)
    private void windchat$link(Style clicked, boolean allowInsertions, CallbackInfoReturnable<Boolean> cir) {
        if (allowInsertions) return;
        if (clicked.getClickEvent() instanceof ClickEvent.OpenUrl(URI uri)
                && Game.mc().options.chatLinks().get()) {
            LinkScreen.open((ChatScreen) (Object) this, uri);
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "handleChatInput", at = @At("HEAD"), cancellable = true)
    private void windchat$autoPrefix(String msg, boolean addToRecent, CallbackInfo ci) {
        String text = this.normalizeChatMessage(msg);
        if (text.isEmpty() || text.startsWith("/")) return;
        Tab tab = Tabs.active();
        String command;
        if (tab.kind == Tab.Kind.DM) {
            command = "/msg " + tab.label + " " + text;
        } else if (tab.kind == Tab.Kind.CLAN) {
            command = "/c " + text;
        } else {
            return;
        }
        if (addToRecent) Game.rememberSent(text);
        Game.send(command);
        ci.cancel();
    }
}
