package model;

/**
 * Deduplication strategy enum for traffic filtering.
 */
public enum DedupStrategy {
    NONE("No Deduplication"),
    URL("URL Only"),
    URL_AND_METHOD("URL + Method"),
    URL_METHOD_PARAMS("URL + Method + Params");

    private final String displayName;

    DedupStrategy(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}

