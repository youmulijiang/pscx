## PSCX - Passive Scan Client X

**Author**: youmulijiang

**Chinese README**: [README.md](README.md)

PSCX is a Burp Suite extension (Montoya API) that mirrors HTTP traffic from Burp to one or more downstream proxy-based scanners.

---

## 1) What it does

- Intercepts HTTP requests processed in Burp (via an HTTP handler).
- Applies filtering and deduplication rules.
- Forwards (mirrors) eligible requests to configured proxy servers in background threads.
- Helps you run passive/assistant scanning pipelines in parallel without manually exporting requests.

---

## 2) Key features

- Multi-tab profiles: configure multiple proxy targets, each with its own rules.
- Start/Stop mirroring per tab.
- Context menu: right-click and "Send to PSCX" for selected requests.
- Filtering (blacklist): domain blacklist and path suffix blacklist.
- Dedup strategies: NONE / HASH / PARAM / SMART / AUTH.

---

## 3) Deduplication strategies

- **NONE**
  - No deduplication; all requests pass through.

- **HASH**
  - Exact match based on `method + full url + body hash`.

- **PARAM**
  - Filters out requests without parameters.
  - Deduplicates mainly by URL path and parameter names.

- **SMART**
  - Structure-based deduplication: requests with the same parameter structure are treated as duplicates regardless of values.
  - Supports nested JSON parsing (request body and URL-encoded JSON values).

- **AUTH**
  - Includes authentication-related headers/parameters (Cookie/Token/etc.) in the dedup key.
  - Useful when testing multiple user sessions.

---

## 4) Installation

### Build from source

1. Make sure your Burp Suite version supports Montoya API (Java 17 runtime is recommended).
2. Build the jar using Maven: `mvn clean package`
3. The jar is typically under `target/` (e.g. `target/PSCX-1.0-SNAPSHOT.jar`).

### Load into Burp

- Burp Suite -> Extensions -> Installed -> Add -> Extension type: Java -> select the built jar.

---

## 5) Usage

1. Open the "PSCX" tab in Burp.
2. Create/configure a tab profile (proxy host/port, timeout, interval, optional auth).
3. Configure filters (domain blacklist, suffix blacklist) if needed.
4. Choose a dedup strategy.
5. Enable mirroring for that tab.
6. Optional: right-click requests anywhere (Proxy/Repeater/etc.) -> "Send to PSCX" -> choose a tab.

---

## 6) Notes

- This extension forwards requests to your configured proxy targets. Review sensitive data handling before enabling.
- If your scanner/proxy cannot handle certain traffic patterns, use filters and dedup to reduce noise.

