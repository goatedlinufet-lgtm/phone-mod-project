package phone;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

public class Phone implements ClientModInitializer {
    static int photoTimer;
    static long alarm;

    @Override
    public void onInitializeClient() {
        KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping("Open Phone",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick())
                if (mc.screen == null && mc.player != null) mc.setScreen(new PhoneScreen());
            if (alarm > 0 && System.currentTimeMillis() >= alarm && mc.player != null) {
                alarm = 0;
                mc.player.displayClientMessage(Component.literal("Timer done!"), false);
                mc.player.playSound(SoundEvents.PLAYER_LEVELUP, 1f, 1f);
            }
            if (photoTimer > 0 && --photoTimer == 0)
                Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg -> mc.execute(() -> {
                    if (mc.player != null) mc.player.displayClientMessage(msg, false);
                }));
        });
    }
}
