package de.chatgpt.ranks;

public enum Rank {
    OWNER("§4§lOWNER", 1),
    ADMIN("§c§lADMIN", 2),
    VIP("§6§lVIP", 3),
    ELITE("§b§lElite", 4),
    PRO("§a§lPro", 5),
    PLAYER("§7Player", 6);

    private final String display;
    private final int weight;

    Rank(String display, int weight) {
        this.display = display;
        this.weight = weight;
    }

    public String getDisplay() {
        return display;
    }

    public int getWeight() {
        return weight;
    }

    public static Rank fromInput(String input) {
        for (Rank rank : values()) {
            if (rank.name().equalsIgnoreCase(input)) {
                return rank;
            }
        }
        return null;
    }
}
