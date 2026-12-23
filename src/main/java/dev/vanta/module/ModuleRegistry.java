package dev.vanta.module;

import java.util.ArrayList;
import java.util.List;

public final class ModuleRegistry {
    private static final List<Module> MODULES = new ArrayList<>();
    public static void register(Module m) { MODULES.add(m); }
    public static List<Module> in(Category c) { return MODULES.stream().filter(m -> m.category == c).toList(); }
    public static long enabledCount() { return MODULES.stream().filter(Module::isEnabled).count(); }
}
