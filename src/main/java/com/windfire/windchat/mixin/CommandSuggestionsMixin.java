package com.windfire.windchat.mixin;

import com.windfire.windchat.ui.ChatBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = {
        "net.minecraft.client.gui.components.CommandSuggestions",
        "net.minecraft.client.gui.components.CommandSuggestions$SuggestionsList"
})
public abstract class CommandSuggestionsMixin {
    @Redirect(method = "*", require = 0,
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/Screen;height:I", opcode = Opcodes.GETFIELD))
    private int windchat$height(Screen screen) {
        return screen instanceof ChatScreen ? ChatBox.fakeScreenHeight() : screen.height;
    }
}
