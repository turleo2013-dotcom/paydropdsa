package dev.paydrop;

import java.util.*;

/** Animation state and drawing. */
public final class Show {
    private static final String[] TITLES = {"CHA-CHING!", "BIG PAY!", "HUGE PAY!!", "JACKPOT PAYMENT!!!"};
    private static final int[] COLORS = {0x55FF77, 0x55DDFF, 0xDD77FF, 0xFFCC22};
    private static final class Bit { float x, y, vx, vy; int color, size; boolean coin; }

    private final Store store;
    private final Random rnd = new Random();
    private final List<Bit> bits = new ArrayList<>();
    private final Deque<Payments.Payment> queue = new ArrayDeque<>();
    private Payments.Payment current;
    private long start, lastFrame, lastPay, boardUntil;
    private int combo, width = 480, height = 270;
    private boolean burst;

    public Show(Store store) { this.store = store; }

    /** Returns the combo count for this payment. */
    public int pay(Payments.Payment p) {
        long now = System.currentTimeMillis();
        combo = now - lastPay < 15000 ? combo + 1 : 1;
        lastPay = now;
        if (queue.size() < 20) queue.add(p);
        return combo;
    }

    public void board() { boardUntil = System.currentTimeMillis() + 12000; }

    public void draw(Gfx g) {
        long now = System.currentTimeMillis();
        float dt = Math.min(0.05f, (now - lastFrame) / 1000f);
        lastFrame = now;
        width = g.width(); height = g.height();
        if (current == null && !queue.isEmpty()) { current = queue.poll(); start = now; burst = true; }
        if (current != null) card(g, now);
        particles(g, dt);
        if (store.data.goal > 0) goal(g);
        if (now < boardUntil) leaderboard(g);
    }

    private void card(Gfx g, long now) {
        float t = (now - start) / 1000f;
        float length = queue.isEmpty() ? 4.5f : 2.2f;
        int tier = Payments.tier(current.amount()), color = COLORS[tier];
        if (burst) { spawn(60 + tier * 70, tier); burst = false; }
        if (t > length) { current = null; return; }
        if (t < 0.25f) g.fill(0, 0, width, height, argb((int) ((0.25f - t) * 4 * (60 + tier * 30)), color));
        // overshoot "pop" in, shrink out
        float in = Math.min(1, t / 0.45f) - 1;
        float scale = 1 + 2.7f * in * in * in + 1.7f * in * in;
        if (t > length - 0.3f) scale *= Math.max(0, (length - t) / 0.3f);
        float shake = t < 0.6f ? (0.6f - t) * tier * 8 : 0;
        float x = width / 2f + (rnd.nextFloat() - .5f) * shake, y = height * 0.28f + (rnd.nextFloat() - .5f) * shake;
        g.push(x, y, scale);
        g.fill(-112, -34, 112, 38, argb(255, color));
        g.fill(-110, -32, 110, 36, 0xE8101018);
        centered(g, TITLES[tier], 0, -26, 1f, color);
        float k = 1 - Math.min(1, t / 1.2f);
        double shown = current.amount() * (1 - k * k * k); // counting-up number
        centered(g, "+" + Payments.money(shown), 0, -12, 2.5f, 0xFFFFFF);
        centered(g, "from " + current.name(), 0, 14, 1f, 0xCCCCDD);
        centered(g, "session " + Payments.money(store.session), 0, 25, 0.75f, 0x8888AA);
        g.pop();
        if (combo > 1) {
            g.push(x, y + 52, 1 + 0.12f * (float) Math.abs(Math.sin(t * 8)));
            centered(g, "COMBO x" + combo, 0, 0, 1.5f, 0xFF8833);
            g.pop();
        }
    }

    private void spawn(int n, int tier) {
        int[] confetti = {0xFF5566, 0x55FF77, 0x55AAFF, 0xFFDD33, 0xDD77FF};
        for (int i = 0; i < n; i++) {
            Bit b = new Bit();
            b.coin = i % 3 == 0;
            if (i % 2 == 0) { // burst from the card
                double a = rnd.nextDouble() * Math.PI * 2, s = 40 + rnd.nextDouble() * 200;
                b.x = width / 2f; b.y = height * 0.28f;
                b.vx = (float) (Math.cos(a) * s); b.vy = (float) (Math.sin(a) * s) - 80;
            } else { // rain from the top
                b.x = rnd.nextFloat() * width; b.y = -rnd.nextFloat() * (80 + tier * 80);
                b.vx = rnd.nextFloat() * 30 - 15; b.vy = 30 + rnd.nextFloat() * 60;
            }
            b.color = b.coin ? 0xFFCC22 : confetti[rnd.nextInt(confetti.length)];
            b.size = b.coin ? 5 : 2 + rnd.nextInt(2);
            if (bits.size() < 700) bits.add(b);
        }
    }

    private void particles(Gfx g, float dt) {
        for (Iterator<Bit> it = bits.iterator(); it.hasNext();) {
            Bit b = it.next();
            b.vy += 160 * dt; b.x += b.vx * dt; b.y += b.vy * dt;
            if (b.y > height + 10) { it.remove(); continue; }
            int x = (int) b.x, y = (int) b.y;
            if (b.coin) {
                int w = 1 + (int) (Math.abs(Math.sin(b.y / 12)) * b.size); // spinning coin
                g.fill(x - w / 2, y, x - w / 2 + w, y + b.size + 1, argb(255, b.color));
                if (w > 3) g.fill(x, y + 1, x + 1, y + b.size, 0xFFFFF3A0);
            } else g.fill(x, y, x + b.size, y + b.size, argb(255, b.color));
        }
    }

    private void goal(Gfx g) {
        double f = Math.min(1, store.data.goalProgress / store.data.goal);
        g.fill(8, 8, 132, 32, 0xB0101018);
        g.text("Goal " + Payments.money(store.data.goalProgress) + " / " + Payments.money(store.data.goal), 12, 12, 0xFFFFFFFF);
        g.fill(12, 24, 128, 28, 0xFF333344);
        g.fill(12, 24, 12 + (int) (116 * f), 28, f >= 1 ? 0xFFFFCC22 : 0xFF55FF77);
    }

    private void leaderboard(Gfx g) {
        var top = store.top();
        int w = 190, x = width - w - 8, y = 40, h = 44 + Math.max(1, top.size()) * 12;
        g.fill(x, y, x + w, y + h, 0xD0101018);
        g.fill(x, y, x + w, y + 2, 0xFFFFCC22);
        g.text("TOP PAYERS", x + 8, y + 8, 0xFFFFCC22);
        if (top.isEmpty()) g.text("No payments yet", x + 8, y + 22, 0xFFAAAAAA);
        int[] medal = {0xFFFFCC22, 0xFFDDDDEE, 0xFFDD8844};
        for (int i = 0; i < top.size(); i++) {
            var e = top.get(i);
            int c = i < 3 ? medal[i] : 0xFFFFFFFF, row = y + 22 + i * 12;
            g.text((i + 1) + ". " + e.getKey(), x + 8, row, c);
            String m = Payments.money(e.getValue());
            g.text(m, x + w - 8 - g.textWidth(m), row, c);
        }
        g.text("Biggest: " + Payments.money(store.data.biggest) + " " + store.data.biggestBy, x + 8, y + h - 13, 0xFF8888AA);
    }

    private static void centered(Gfx g, String s, int x, int y, float scale, int rgb) {
        g.push(x, y, scale);
        g.text(s, -g.textWidth(s) / 2, 0, argb(255, rgb));
        g.pop();
    }

    private static int argb(int a, int rgb) { return (Math.max(0, Math.min(255, a)) << 24) | rgb; }
}
