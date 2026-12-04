package dev.paydrop;

import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.regex.Pattern;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public class PayDrop implements ClientModInitializer {
    private Store store;
    private Show show;
    private Pattern pattern;
    private boolean debug;

    @Override
    public void onInitializeClient() {
        store = new Store(FabricLoader.getInstance().getConfigDir().resolve("paydrop.json"));
        show = new Show(store);
        try { pattern = Pattern.compile(store.data.regex); }
        catch (Exception e) { pattern = Pattern.compile(Payments.DEFAULT_REGEX); }

        // GAME = server messages only
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) return;
            String line = message.getString();
            var p = Payments.parse(pattern, line);
            if (p != null) { if (p.amount() >= store.data.min) celebrate(p, true); }
            else if (debug && line.contains("paid")) System.out.println("[PayDrop] unmatched: " + line);
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("paydrop", "overlay"),
            (graphics, delta) -> show.draw(wrap(graphics)));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
            ClientCommandManager.literal("paydrop")
                .executes(c -> say(c.getSource(), "/paydrop top | test <amount> | goal <amount> | min <amount> | mute | debug | reset confirm"))
                .then(ClientCommandManager.literal("top").executes(c -> { show.board(); return 1; }))
                .then(ClientCommandManager.literal("mute").executes(c -> {
                    store.data.muted = !store.data.muted; store.save();
                    return say(c.getSource(), store.data.muted ? "Sounds off" : "Sounds on");
                }))
                .then(ClientCommandManager.literal("debug").executes(c -> { debug = !debug; return say(c.getSource(), "Debug " + debug); }))
                .then(ClientCommandManager.literal("reset").then(ClientCommandManager.literal("confirm").executes(c -> {
                    store.data.totals.clear(); store.data.biggest = 0; store.data.biggestBy = "-";
                    store.data.goalProgress = 0; store.session = 0; store.save();
                    return say(c.getSource(), "Leaderboard reset");
                })))
                .then(amount("test", (s, v) -> { celebrate(new Payments.Payment("TestPlayer", v), false); return 1; }))
                .then(amount("goal", (s, v) -> { store.data.goal = v; store.data.goalProgress = 0; store.save(); return say(s, "Goal set (0 hides it)"); }))
                .then(amount("min", (s, v) -> { store.data.min = v; store.save(); return say(s, "Minimum set to " + Payments.money(v)); }))
        ));
    }

    private interface Action { int run(FabricClientCommandSource source, double value); }

    private com.mojang.brigadier.builder.LiteralArgumentBuilder<FabricClientCommandSource> amount(String name, Action action) {
        return ClientCommandManager.literal(name).then(ClientCommandManager.argument("amount", StringArgumentType.word()).executes(c -> {
            String raw = StringArgumentType.getString(c, "amount");
            var p = Payments.parse(Pattern.compile(Payments.DEFAULT_REGEX), "xx paid you $" + raw);
            if (p == null) return say(c.getSource(), "Use a number like 500K, 25M or 1B");
            return action.run(c.getSource(), p.amount());
        }));
    }

    private static int say(FabricClientCommandSource source, String text) {
        source.sendFeedback(Component.literal("[PayDrop] " + text));
        return 1;
    }

    private void celebrate(Payments.Payment p, boolean record) {
        boolean goalWasOpen = store.data.goal > 0 && store.data.goalProgress < store.data.goal;
        if (record) store.add(p);
        int combo = show.pay(p);
        float pitch = Math.min(1.6f, 1f + (combo - 1) * 0.08f); // combos climb in pitch
        sound("tier" + Payments.tier(p.amount()), pitch);
        if (goalWasOpen && store.data.goalProgress >= store.data.goal) sound("tier3", 1f);
    }

    private void sound(String name, float pitch) {
        if (store.data.muted) return;
        var event = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("paydrop", name));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, 0.8f));
    }

    private static Gfx wrap(GuiGraphics g) {
        var font = Minecraft.getInstance().font;
        return new Gfx() {
            public int width() { return g.guiWidth(); }
            public int height() { return g.guiHeight(); }
            public void fill(int a, int b, int c, int d, int color) { g.fill(a, b, c, d, color); }
            public int textWidth(String s) { return font.width(s); }
            public void text(String s, int x, int y, int color) { g.drawString(font, s, x, y, color, true); }
            public void push(float x, float y, float s) { g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(s, s); }
            public void pop() { g.pose().popMatrix(); }
        };
    }
}
