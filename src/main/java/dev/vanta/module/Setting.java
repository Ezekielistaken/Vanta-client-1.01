package dev.vanta.module;

public abstract class Setting {
    public final String name;
    protected Setting(String name) { this.name = name; }

    public static final class Toggle extends Setting {
        public boolean value;
        public Toggle(String name, boolean value) { super(name); this.value = value; }
    }
    public static final class Slider extends Setting {
        public double value;
        public final double min, max;
        public Slider(String name, double value, double min, double max) {
            super(name); this.value = value; this.min = min; this.max = max;
        }
    }
    public static final class Mode extends Setting {
        public final String[] options;
        public int index;
        public Mode(String name, String... options) { super(name); this.options = options; }
        public String value() { return options[index]; }
    }
}
