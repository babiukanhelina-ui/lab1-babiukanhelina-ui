package ua.restaurant.model;

/** Restaurant areas in which a table can be located. */
public enum TableZone {
    MAIN_HALL("Головна зала"),
    TERRACE("Тераса"),
    VIP("VIP-зона"),
    BAR("Бар");

    private final String displayName;

    TableZone(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
