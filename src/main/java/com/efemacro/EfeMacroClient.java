package com.efemacro;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.Window;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class EfeMacroClient implements ClientModInitializer {
    private static KeyBinding trigger;
    private static boolean openSettingsPending = false;

    private static final ScheduledExecutorService TIMER = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "efemacro-timer");
        t.setDaemon(true);
        return t;
    });

    private static volatile boolean active = false;
    private static KeyBinding[] keys;
    private static boolean[] saved;

    @Override
    public void onInitializeClient() {
        SwapConfig.load();
        trigger = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.efemacro.trigger", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "category.efemacro"));

        // .swap — окно настроек, .swap 80 — сразу поставить задержку
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String m = message.trim();
            if (m.equalsIgnoreCase(".swap")) {
                openSettingsPending = true;
                return false;
            }
            if (m.toLowerCase().startsWith(".swap ")) {
                try {
                    SwapConfig.delayMs = SwapConfig.clamp(Integer.parseInt(m.substring(6).trim()));
                    SwapConfig.save();
                    MinecraftClient c = MinecraftClient.getInstance();
                    if (c.player != null)
                        c.player.sendMessage(Text.literal("[EFE] Задержка: " + SwapConfig.delayMs + " мс"), false);
                } catch (NumberFormatException e) {
                    openSettingsPending = true;
                }
                return false;
            }
            return true;
        });

        // возвращаем зажатые клавиши в начале тика, чтобы бег не сбрасывался
        ClientTickEvents.START_CLIENT_TICK.register(c -> {
            if (active && keys != null) applySaved();
        });

        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            if (openSettingsPending) {
                openSettingsPending = false;
                c.setScreen(new SwapSettingsScreen());
                return;
            }
            if (active && (c.player == null || !(c.currentScreen instanceof InventoryScreen))) {
                abort(c);
            }
            while (trigger.wasPressed()) {
                if (!active) start(c);
            }
        });
    }

    private static void start(MinecraftClient c) {
        if (c.player == null || c.currentScreen != null) return;
        keys = c.options.allKeys;
        saved = new boolean[keys.length];
        for (int i = 0; i < keys.length; i++) saved[i] = keys[i].isPressed();

        active = true;
        c.setScreen(new InventoryScreen(c.player)); // E
        applySaved();
        long d = SwapConfig.delayMs;
        TIMER.schedule(() -> c.execute(() -> swap(c)), d, TimeUnit.MILLISECONDS);
    }

    private static void swap(MinecraftClient c) {
        if (!active) return;
        if (c.player == null || !(c.currentScreen instanceof HandledScreen<?> hs)) { abort(c); return; }
        Window w = c.getWindow();
        double mx = c.mouse.getX() * w.getScaledWidth() / (double) w.getWidth();
        double my = c.mouse.getY() * w.getScaledHeight() / (double) w.getHeight();
        Slot slot = hs.getSlotAt(mx, my);
        hs.focusedSlot = slot;
        int code = KeyBindingHelper.getBoundKeyOf(c.options.swapHandsKey).getCode();
        hs.keyPressed(code, 0, 0); // F
        applySaved();
        long d = SwapConfig.delayMs;
        TIMER.schedule(() -> c.execute(() -> close(c)), d, TimeUnit.MILLISECONDS);
    }

    private static void close(MinecraftClient c) {
        if (!active) return;
        if (c.player != null && c.currentScreen instanceof InventoryScreen) {
            c.player.closeHandledScreen(); // E
        }
        applySaved();
        active = false;
        keys = null;
    }

    private static void abort(MinecraftClient c) {
        if (c.player != null && c.currentScreen instanceof InventoryScreen) c.player.closeHandledScreen();
        applySaved();
        active = false;
        keys = null;
    }

    private static void applySaved() {
        if (keys == null || saved == null) return;
        for (int i = 0; i < keys.length; i++) keys[i].setPressed(saved[i]);
    }
}
