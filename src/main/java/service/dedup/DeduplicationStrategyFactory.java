package service.dedup;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Factory class for creating and managing deduplication strategies.
 * Provides access to all available strategies and their instances.
 */
public class DeduplicationStrategyFactory {
    
    private static final Map<String, DeduplicationStrategy> strategies = new LinkedHashMap<>();
    
    static {
        // Register all strategies in display order
        registerStrategy(new NoneDeduplicationStrategy());
        registerStrategy(new HashDeduplicationStrategy());
        registerStrategy(new ParamDeduplicationStrategy());
        registerStrategy(new SmartDeduplicationStrategy());
        registerStrategy(new AuthDeduplicationStrategy());
    }
    
    private static void registerStrategy(DeduplicationStrategy strategy) {
        strategies.put(strategy.getId(), strategy);
    }
    
    /**
     * Get a strategy by its ID.
     * @param id Strategy ID (e.g., "NONE", "HASH", "PARAM", "SMART", "AUTH")
     * @return The strategy instance, or NoneDeduplicationStrategy if not found
     */
    public static DeduplicationStrategy getStrategy(String id) {
        DeduplicationStrategy strategy = strategies.get(id);
        return strategy != null ? strategy : strategies.get(NoneDeduplicationStrategy.ID);
    }
    
    /**
     * Get all available strategies.
     * @return List of all strategy instances in display order
     */
    public static List<DeduplicationStrategy> getAllStrategies() {
        return new ArrayList<>(strategies.values());
    }
    
    /**
     * Get all strategy IDs.
     * @return Array of strategy IDs
     */
    public static String[] getAllStrategyIds() {
        return strategies.keySet().toArray(new String[0]);
    }
    
    /**
     * Get the default strategy (NONE).
     * @return The default strategy instance
     */
    public static DeduplicationStrategy getDefaultStrategy() {
        return strategies.get(NoneDeduplicationStrategy.ID);
    }
    
    /**
     * Create a new instance of a strategy by ID.
     * This is useful when each tab needs its own strategy instance with separate cache.
     * @param id Strategy ID
     * @return A new strategy instance
     */
    public static DeduplicationStrategy createStrategy(String id) {
        switch (id) {
            case NoneDeduplicationStrategy.ID:
                return new NoneDeduplicationStrategy();
            case HashDeduplicationStrategy.ID:
                return new HashDeduplicationStrategy();
            case ParamDeduplicationStrategy.ID:
                return new ParamDeduplicationStrategy();
            case SmartDeduplicationStrategy.ID:
                return new SmartDeduplicationStrategy();
            case AuthDeduplicationStrategy.ID:
                return new AuthDeduplicationStrategy();
            default:
                return new NoneDeduplicationStrategy();
        }
    }
}

