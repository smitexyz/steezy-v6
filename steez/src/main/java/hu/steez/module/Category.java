package hu.steez.module;

public enum Category {
    HUD("HUD"), STATS("Stats"), UTILITY("Utility"), VISUAL("Visual"), CHAT("Chat");
    public final String label;
    Category(String label) { this.label = label; }
}
