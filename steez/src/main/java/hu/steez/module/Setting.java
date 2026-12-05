package hu.steez.module;

import java.util.Locale;

public final class Setting {
    public final String name;
    public final boolean isBool;
    public boolean b;
    public double v, min, max, step;

    private Setting(String name, boolean isBool) { this.name = name; this.isBool = isBool; }

    public static Setting ofBool(String name, boolean def) {
        Setting s = new Setting(name, true);
        s.b = def;
        return s;
    }

    public static Setting ofNum(String name, double def, double min, double max, double step) {
        Setting s = new Setting(name, false);
        s.v = def; s.min = min; s.max = max; s.step = step;
        return s;
    }

    public void setFromFraction(double f) {
        f = Math.max(0, Math.min(1, f));
        double raw = min + f * (max - min);
        double snapped = min + Math.round((raw - min) / step) * step;
        v = Math.max(min, Math.min(max, snapped));
    }

    public double fraction() { return max == min ? 0 : (v - min) / (max - min); }

    public String display() {
        if (isBool) return b ? "ON" : "OFF";
        if (step >= 1) return String.valueOf((int) Math.round(v));
        return String.format(Locale.ROOT, "%.1f", v);
    }
}
