package hu.steez.module;

import hu.steez.util.Notifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

public abstract class SteezModule {
    public final String name, desc;
    public final Category cat;
    public boolean enabled;
    public float anim; // GUI kapcsoló animáció (0..1)
    public final List<Setting> settings = new ArrayList<>();

    /** HUD elemek: a pozíció a HUD Editorban húzható. */
    public boolean draggable = false;
    public int x = -1, y = -1, w = 0, h = 0;

    protected SteezModule(String name, String desc, Category cat) {
        this.name = name; this.desc = desc; this.cat = cat;
    }

    public SteezModule on() { this.enabled = true; return this; }
    public SteezModule drag() { this.draggable = true; return this; }
    public SteezModule at(int x, int y) { this.x = x; this.y = y; return this; }

    public Setting bool(String n, boolean def) { Setting s = Setting.ofBool(n, def); settings.add(s); return s; }
    public Setting num(String n, double def, double min, double max, double step) {
        Setting s = Setting.ofNum(n, def, min, max, step); settings.add(s); return s;
    }
    public boolean getBool(String n) { for (Setting s : settings) if (s.name.equals(n)) return s.b; return false; }
    public double getNum(String n) { for (Setting s : settings) if (s.name.equals(n)) return s.v; return 0; }

    public void toggle() { setEnabled(!enabled, true); }

    public void setEnabled(boolean e, boolean notify) {
        if (e == enabled) return;
        enabled = e;
        if (e) onEnable(); else onDisable();
        if (notify) Notifier.push(name, e);
    }

    public void onEnable() {}
    public void onDisable() {}
    public void onTick(MinecraftClient mc) {}
    public void render(DrawContext ctx, MinecraftClient mc) {}
}
