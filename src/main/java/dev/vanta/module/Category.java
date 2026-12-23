package dev.vanta.module;

public enum Category {
    COMBAT("Combat"), MOVEMENT("Movement"), VISUALS("Visuals"), PLAYER("Player"), WORLD("World"), MISC("Misc");
    public final String label;
    Category(String label) { this.label = label; }
}
