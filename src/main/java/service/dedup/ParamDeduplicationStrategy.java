package service.dedup;

import burp.api.montoya.http.message.params.ParsedHttpParameter;
import burp.api.montoya.http.message.requests.HttpRequest;

import java.util.List;

/**
 * PARAM deduplication strategy - ignores requests without parameters.
 * Only processes requests that have URL parameters or body parameters.
 * Deduplicates based on URL path (without query) + method.
 *
 * Based on passive-scan-client-plus PARAM strategy:
 * 【PARAM】按钮 实现 (URL及参数)支持忽略无参数请求(由burp内置sdk解析实现)
 */
public class ParamDeduplicationStrategy extends AbstractDeduplicationStrategy {

    public static final String ID = "PARAM";
    public static final String DISPLAY_NAME = "忽略无参(PARAM)";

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
        // Check if request has any parameters
        List<ParsedHttpParameter> params = request.parameters();

        // If no parameters, skip this request (treat as duplicate to filter out)
        if (params == null || params.isEmpty()) {
            // Also check if there's a query string in URL
            String queryString = getQueryString(url);
            if (queryString.isEmpty()) {
                // Check if body has content (might be form data or JSON)
                if (request.body() == null || request.body().length() == 0) {
                    return true; // No parameters, skip this request
                }
            }
        }

        // Build key: method + url path (without query) + sorted parameter names
        StringBuilder keyBuilder = new StringBuilder();
        keyBuilder.append(method).append("|");
        keyBuilder.append(getUrlWithoutQuery(url)).append("|");

        // Add sorted parameter names
        if (params != null && !params.isEmpty()) {
            params.stream()
                .map(ParsedHttpParameter::name)
                .sorted()
                .forEach(name -> keyBuilder.append(name).append(","));
        }

        // Add body hash if present
        if (bodyHash != null && !bodyHash.isEmpty()) {
            keyBuilder.append("|").append(bodyHash);
        }

        String key = keyBuilder.toString();
        return addToCache(key);
    }
}

