package hu.steez.module;

import hu.steez.util.R;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

/** Egysoros HUD panel: "Label: érték". */
public class TextModule extends SteezModule {
    public interface Fn { String get(MinecraftClient mc, SteezModule self); }
    private final Fn fn;

    public TextModule(String name, String desc, Category cat, Fn fn) {
        super(name, desc, cat);
        this.fn = fn;
        this.draggable = true;
    }

    @Override
    public void render(DrawContext ctx, MinecraftClient mc) {
        String s = fn.get(mc, this);
        if (s == null) return;
        R.panel(this, ctx, List.of(s));
    }
}
