package dev.paydrop;

/** The only drawing calls the mod needs; implemented once per Minecraft family. */
public interface Gfx {
    int width();
    int height();
    void fill(int x1, int y1, int x2, int y2, int argb);
    int textWidth(String s);
    void text(String s, int x, int y, int argb);
    void push(float x, float y, float scale);
    void pop();
}
