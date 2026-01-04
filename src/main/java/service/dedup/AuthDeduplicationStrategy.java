package service.dedup;

import burp.api.montoya.http.message.HttpHeader;
import burp.api.montoya.http.message.params.ParsedHttpParameter;
import burp.api.montoya.http.message.params.HttpParameterType;
import burp.api.montoya.http.message.requests.HttpRequest;

import java.util.*;
import java.util.regex.Pattern;

/**
 * AUTH deduplication strategy - considers authentication info for deduplication.
 * Treats requests with different authentication credentials as different requests.
 * Useful when testing with multiple user sessions.
 *
 * Based on passive-scan-client-plus AUTH strategy:
 * 【AUTH】按钮 实现 支持根据不同的认证信息作为转发凭证(Cookie、token不同时，会作为不同请求)
 */
public class AuthDeduplicationStrategy extends AbstractDeduplicationStrategy {

    public static final String ID = "AUTH";
    public static final String DISPLAY_NAME = "认证去重(AUTH)";

    // Regex pattern for common auth-related parameter/header names
    private static final Pattern AUTH_PATTERN = Pattern.compile(
        "(?i)(session|token|auth|jwt|bearer|api[_-]?key|access[_-]?token|" +
        "refresh[_-]?token|id[_-]?token|csrf|xsrf|user[_-]?id|uid|" +
        "jsessionid|phpsessid|asp\\.net_sessionid|sid|ssid)",
        Pattern.CASE_INSENSITIVE
    );

    // Headers that typically contain auth info
    private static final Set<String> AUTH_HEADERS = new HashSet<>(Arrays.asList(
        "authorization", "x-auth-token", "x-access-token", "x-api-key",
        "x-csrf-token", "x-xsrf-token", "cookie"
    ));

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
        // Build key: method + URL path + auth info hash
        StringBuilder keyBuilder = new StringBuilder();
        keyBuilder.append(method).append("|");
        keyBuilder.append(getUrlWithoutQuery(url)).append("|");

        // Extract auth info from headers and parameters
        Map<String, String> authInfo = new TreeMap<>();

        // 1. Extract auth info from headers
        List<HttpHeader> headers = request.headers();
        if (headers != null) {
            for (HttpHeader header : headers) {
                String headerName = header.name().toLowerCase();
                if (AUTH_HEADERS.contains(headerName) || AUTH_PATTERN.matcher(headerName).find()) {
                    authInfo.put("H:" + headerName, header.value());
                }
            }
        }

        // 2. Extract auth info from cookies and parameters
        List<ParsedHttpParameter> params = request.parameters();
        if (params != null) {
            for (ParsedHttpParameter param : params) {
                String paramName = param.name();
                // Check cookies
                if (param.type() == HttpParameterType.COOKIE) {
                    if (AUTH_PATTERN.matcher(paramName).find()) {
                        authInfo.put("C:" + paramName, param.value());
                    }
                }
                // Check URL and body parameters
                else if (AUTH_PATTERN.matcher(paramName).find()) {
                    authInfo.put("P:" + paramName, param.value());
                }
            }
        }

        // 3. Add sorted parameter names (for URL structure)
        Set<String> paramNames = new TreeSet<>();
        if (params != null) {
            for (ParsedHttpParameter param : params) {
                if (param.type() != HttpParameterType.COOKIE) {
                    paramNames.add(param.name());
                }
            }
        }

        // Build auth hash
        if (!authInfo.isEmpty()) {
            StringBuilder authBuilder = new StringBuilder();
            for (Map.Entry<String, String> entry : authInfo.entrySet()) {
                authBuilder.append(entry.getKey()).append("=").append(entry.getValue()).append("&");
            }
            keyBuilder.append(md5(authBuilder.toString())).append("|");
        }

        // Add parameter names
        for (String paramName : paramNames) {
            keyBuilder.append(paramName).append(",");
        }

        String key = keyBuilder.toString();
        return addToCache(key);
    }
}

