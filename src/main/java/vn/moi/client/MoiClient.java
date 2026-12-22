package vn.moi.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import vn.moi.client.xay.AutoXay;
import vn.moi.client.xay.VongTron;
import vn.moi.client.xay.XayHud;

public final class MoiClient implements ClientModInitializer {
    private static KeyBinding openMenuKey;
    private static KeyBinding pauseKey;

    @Override
    public void onInitializeClient() {
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("moi", "controls"));
        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.moi.open_menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_V,
                category
        ));

        pauseKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.moi.pause_build",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_B,
                category
        ));

        HudElementRegistry.addLast(Identifier.of("moi", "thong_tin_xay"),
                (context, tickCounter) -> XayHud.ve(context));
        UseBlockCallback.EVENT.register(VongTron::kiemTra); // chặn đặt khối ngoài vòng đỏ
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (clientHitIsBlock()) {
                var hit = (net.minecraft.util.hit.BlockHitResult) MinecraftClient.getInstance().crosshairTarget;
                return VongTron.kiemTra(player, world, hand, hit);
            }
            return net.minecraft.util.ActionResult.PASS;
        });
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(VongTron::ve);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            AutoXay.datLai();
            VongTron.datLai();
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (pauseKey.wasPressed()) AutoXay.doiTamDung();
            AutoXay.tick(client);
            while (openMenuKey.wasPressed()) {
                if (client.currentScreen instanceof MoiScreen) {
                    client.setScreen(null);
                } else if (client.currentScreen == null) {
                    client.setScreen(new MoiScreen());
                }
            }
        });
    }

    private static boolean clientHitIsBlock() {
        return MinecraftClient.getInstance().crosshairTarget instanceof net.minecraft.util.hit.BlockHitResult;
    }
}
