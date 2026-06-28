package com.monokle.tyr.ui.home;

public class TestItem {
    private final String name;
    private final String description;
    private final int iconRes;
    private final boolean enabled;

    public TestItem(String name, String description, int iconRes, boolean enabled) {
        this.name = name;
        this.description = description;
        this.iconRes = iconRes;
        this.enabled = enabled;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public int getIconRes() { return iconRes; }
    public boolean isEnabled() { return enabled; }
}
