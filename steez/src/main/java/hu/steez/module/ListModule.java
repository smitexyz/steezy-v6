package hu.steez.module;

import hu.steez.util.R;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

/** Többsoros HUD panel. */
public class ListModule extends SteezModule {
    public interface Fn { List<String> get(MinecraftClient mc, SteezModule self); }
    private final Fn fn;

    public ListModule(String name, String desc, Category cat, Fn fn) {
        super(name, desc, cat);
        this.fn = fn;
        this.draggable = true;
    }

    @Override
    public void render(DrawContext ctx, MinecraftClient mc) {
        List<String> lines = fn.get(mc, this);
        if (lines == null || lines.isEmpty()) return;
        R.panel(this, ctx, lines);
    }
}
