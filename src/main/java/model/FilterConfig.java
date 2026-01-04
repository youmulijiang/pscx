package model;

import java.util.HashSet;
import java.util.Set;

/**
 * Domain and suffix filter configuration (blacklist only).
 */
public class FilterConfig {
    private Set<String> domainBlacklist = new HashSet<>();
    private Set<String> suffixBlacklist = new HashSet<>();

    // Getters and Setters
    public Set<String> getDomainBlacklist() { return domainBlacklist; }
    public void setDomainBlacklist(Set<String> domainBlacklist) { this.domainBlacklist = domainBlacklist; }

    public Set<String> getSuffixBlacklist() { return suffixBlacklist; }
    public void setSuffixBlacklist(Set<String> suffixBlacklist) { this.suffixBlacklist = suffixBlacklist; }

    /**
     * Parse text area content to set (one item per line).
     */
    public static Set<String> parseTextToSet(String text) {
        Set<String> result = new HashSet<>();
        if (text == null || text.trim().isEmpty()) {
            return result;
        }
        for (String line : text.split("\n")) {
            String trimmed = line.trim().toLowerCase();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }
}

