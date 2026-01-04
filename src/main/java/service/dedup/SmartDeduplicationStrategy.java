package service.dedup;

import burp.api.montoya.http.message.params.ParsedHttpParameter;
import burp.api.montoya.http.message.requests.HttpRequest;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import utils.LogUtil;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * SMART deduplication strategy - intelligent parameter-based deduplication.
 * Deduplicates requests with the same parameter structure, regardless of values.
 * Supports JSON nested request body parsing and URL-encoded JSON values.
 *
 * Based on passive-scan-client-plus SMART strategy:
 * 【SMART】按钮 实现 (URL及参数)去重相同参数的请求(由burp内置sdk解析实现)
 * 支持Json嵌套请求体自动解码(json递归处理)
 * 支持Json格式参数值的自动解码(由burp内置sdk解析实现)
 */
public class SmartDeduplicationStrategy extends AbstractDeduplicationStrategy {

    public static final String ID = "SMART";
    public static final String DISPLAY_NAME = "智能去重(SMART)";

    private static final int MAX_DECODE_TIMES = 3;

    @Override
    public String getDisplayName() {
        return DISPLAY_NAME;
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public boolean isDuplicate(HttpRequest request, String method, String url, String bodyHash) {
        // Build key based on method + URL path + parameter structure
        StringBuilder keyBuilder = new StringBuilder();
        keyBuilder.append(method).append("|");
        keyBuilder.append(getUrlWithoutQuery(url)).append("|");

        // Extract and sort all parameter names (including nested JSON keys)
        Set<String> allParamNames = new TreeSet<>();

        // 1. Extract URL parameters using Burp's parsed parameters
        List<ParsedHttpParameter> params = request.parameters();
        if (params != null) {
            for (ParsedHttpParameter param : params) {
                String name = param.name();
                String value = param.value();
                allParamNames.add(name);

                // Check if value is JSON and extract nested keys
                String decodedValue = urlDecode(value);
                if (isJson(decodedValue)) {
                    extractJsonKeys(name, decodedValue, allParamNames);
                }
            }
        }

        // 2. Parse request body if it's JSON
        if (request.body() != null && request.body().length() > 0) {
            String bodyStr = request.body().toString();
            if (isJson(bodyStr)) {
                extractJsonKeys("body", bodyStr, allParamNames);
            }
        }

        // Build key from sorted parameter names
        for (String paramName : allParamNames) {
            keyBuilder.append(paramName).append(",");
        }

        String key = keyBuilder.toString();
        return addToCache(key);
    }

    /**
     * Check if a string is valid JSON.
     */
    private boolean isJson(String str) {
        if (str == null || str.isEmpty()) return false;
        str = str.trim();
        if (!str.startsWith("{") && !str.startsWith("[")) return false;
        try {
            if (str.startsWith("{")) {
                new JSONObject(str);
            } else {
                new JSONArray(str);
            }
            return true;
        } catch (JSONException e) {
            return false;
        }
    }

    /**
     * Extract all keys from JSON string recursively using org.json.
     */
    private void extractJsonKeys(String prefix, String jsonStr, Set<String> keys) {
        try {
            jsonStr = jsonStr.trim();
            if (jsonStr.startsWith("{")) {
                JSONObject jsonObject = new JSONObject(jsonStr);
                extractJsonObjectKeys(prefix, jsonObject, keys);
            } else if (jsonStr.startsWith("[")) {
                keys.add(prefix + "[]");
                // Optionally parse array elements
                JSONArray jsonArray = new JSONArray(jsonStr);
                if (jsonArray.length() > 0) {
                    Object first = jsonArray.get(0);
                    if (first instanceof JSONObject) {
                        extractJsonObjectKeys(prefix + "[]", (JSONObject) first, keys);
                    }
                }
            }
        } catch (JSONException e) {
            LogUtil.debug("Failed to parse JSON: " + e.getMessage());
        }
    }

    /**
     * Recursively extract all keys from a JSONObject.
     */
    private void extractJsonObjectKeys(String prefix, JSONObject jsonObject, Set<String> keys) {
        for (String key : jsonObject.keySet()) {
            String fullKey = prefix + "." + key;
            keys.add(fullKey);

            try {
                Object value = jsonObject.get(key);

                if (value instanceof JSONObject) {
                    // Recursively extract nested object keys
                    extractJsonObjectKeys(fullKey, (JSONObject) value, keys);
                } else if (value instanceof JSONArray) {
                    // Mark as array and check first element
                    keys.add(fullKey + "[]");
                    JSONArray arr = (JSONArray) value;
                    if (arr.length() > 0) {
                        Object first = arr.get(0);
                        if (first instanceof JSONObject) {
                            extractJsonObjectKeys(fullKey + "[]", (JSONObject) first, keys);
                        }
                    }
                } else if (value instanceof String) {
                    // Check if string value contains nested JSON
                    String strValue = urlDecode((String) value);
                    if (isJson(strValue)) {
                        extractJsonKeys(fullKey, strValue, keys);
                    }
                }
            } catch (JSONException e) {
                // Ignore individual key errors
            }
        }
    }

    /**
     * URL decode a string multiple times if needed.
     */
    private String urlDecode(String str) {
        if (str == null || str.isEmpty()) return str;
        try {
            for (int i = 0; i < MAX_DECODE_TIMES; i++) {
                if (!str.contains("%")) break;
                str = URLDecoder.decode(str, StandardCharsets.UTF_8.name());
            }
        } catch (Exception e) {
            // Ignore decode errors
        }
        return str;
    }
}

