package dev.vanta.module;

import java.util.ArrayList;
import java.util.List;

public class Module {
    public final String name, description;
    public final Category category;
    public final List<Setting> settings = new ArrayList<>();
    private boolean enabled;

    public Module(String name, String description, Category category) {
        this.name = name; this.description = description; this.category = category;
    }
    public Module add(Setting s) { settings.add(s); return this; }
    public boolean isEnabled() { return enabled; }
    public void toggle() {
        enabled = !enabled;
        if (enabled) onEnable(); else onDisable();
    }
    protected void onEnable() {}
    protected void onDisable() {}
}
