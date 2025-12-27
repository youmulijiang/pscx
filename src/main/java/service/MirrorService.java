package service;

import burp.api.montoya.http.message.requests.HttpRequest;
import model.MirrorProfile;
import model.ProxyConfig;
import model.TrafficEntry;
import utils.LogUtil;

import javax.net.ssl.*;
import java.io.*;
import java.net.*;
import java.security.cert.X509Certificate;
import java.util.Base64;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Service for mirroring HTTP traffic to a proxy server.
 * Runs in a separate thread to avoid blocking Burp's main thread.
 */
public class MirrorService {
    private final MirrorProfile profile;
    private final BlockingQueue<MirrorTask> taskQueue = new LinkedBlockingQueue<>();
    private final AtomicBoolean running = new AtomicBoolean(false);
    private Thread workerThread;
    private Consumer<TrafficEntry> onEntryComplete;

    public MirrorService(MirrorProfile profile) {
        this.profile = profile;
    }

    public void setOnEntryComplete(Consumer<TrafficEntry> callback) {
        this.onEntryComplete = callback;
    }

    /**
     * Start the mirror service worker thread.
     */
    public void start() {
        if (running.compareAndSet(false, true)) {
            workerThread = new Thread(this::processQueue, "MirrorService-Worker");
            workerThread.setDaemon(true);
            workerThread.start();
            LogUtil.info("MirrorService started");
        }
    }

    /**
     * Stop the mirror service.
     */
    public void stop() {
        running.set(false);
        if (workerThread != null) {
            workerThread.interrupt();
            workerThread = null;
        }
        LogUtil.info("MirrorService stopped");
    }

    /**
     * Enqueue a request for mirroring.
     */
    public void enqueue(HttpRequest request, int originalStatus, int originalLength) {
        if (!running.get()) return;
        
        ProxyConfig config = profile.getProxyConfig();
        TrafficEntry entry = new TrafficEntry(
                config.getProxyAddress(),
                request.method(),
                request.url(),
                originalStatus,
                originalLength
        );
        taskQueue.offer(new MirrorTask(request, entry));
        LogUtil.debug("Enqueued mirror task: " + request.url());
    }

    private void processQueue() {
        while (running.get()) {
            try {
                MirrorTask task = taskQueue.take();
                processMirrorTask(task);
                
                // Apply interval time
                int interval = profile.getProxyConfig().getIntervalTime();
                if (interval > 0) {
                    Thread.sleep(interval);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                LogUtil.error("Error processing mirror task", e);
            }
        }
    }

    private void processMirrorTask(MirrorTask task) {
        long startTime = System.currentTimeMillis();
        ProxyConfig config = profile.getProxyConfig();
        String url = task.request.url();

        try {
            int statusCode;
            int responseLength;

            // Determine if HTTPS or HTTP
            if (url.toLowerCase().startsWith("https://")) {
                int[] result = sendHttpsRequest(task.request, config);
                statusCode = result[0];
                responseLength = result[1];
            } else {
                int[] result = sendHttpRequest(task.request, config);
                statusCode = result[0];
                responseLength = result[1];
            }

            long elapsed = System.currentTimeMillis() - startTime;
            task.entry.setMirrorResult(statusCode, responseLength, elapsed);
            profile.incrementSuccess();
            LogUtil.debug("Mirror success: " + url + " -> " + statusCode);

        } catch (Exception e) {
            long elapsed = System.currentTimeMillis() - startTime;
            task.entry.setError(e.getMessage(), elapsed);
            profile.incrementFailure();
            LogUtil.error("Mirror failed: " + url, e);
        }

        if (onEntryComplete != null) {
            onEntryComplete.accept(task.entry);
        }
    }

    /**
     * Send HTTPS request through proxy.
     * @return int array: [statusCode, responseLength]
     */
    private int[] sendHttpsRequest(HttpRequest burpRequest, ProxyConfig config) throws Exception {
        HttpsURLConnection conn = null;
        OutputStream out = null;
        InputStream in = null;

        try {
            URL url = new URL(burpRequest.url());

            // Setup SSL context to trust all certificates
            SSLContext sc = SSLContext.getInstance("TLS");
            sc.init(null, new TrustManager[]{new TrustAllManager()}, new java.security.SecureRandom());

            // Create proxy
            Proxy proxy = new Proxy(Proxy.Type.HTTP, new InetSocketAddress(config.getHost(), config.getPort()));

            // Open connection through proxy
            conn = (HttpsURLConnection) url.openConnection(proxy);
            conn.setSSLSocketFactory(sc.getSocketFactory());
            conn.setHostnameVerifier(new TrustAllHostnameVerifier());

            // Set timeouts
            conn.setConnectTimeout(config.getTimeout());
            conn.setReadTimeout(config.getTimeout());

            // Set proxy authentication if configured
            if (config.hasAuth()) {
                String auth = config.getUsername() + ":" + config.getPassword();
                String encoded = Base64.getEncoder().encodeToString(auth.getBytes());
                conn.setRequestProperty("Proxy-Authorization", "Basic " + encoded);
            }

            // Copy headers from Burp request
            setRequestHeaders(conn, burpRequest);

            // Set request method and body
            String method = burpRequest.method();
            byte[] body = burpRequest.body().getBytes();

            if ("POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method) || body.length > 0) {
                conn.setDoOutput(true);
                conn.setDoInput(true);
                conn.setRequestMethod(method);

                if (body.length > 0) {
                    out = conn.getOutputStream();
                    out.write(body);
                    out.flush();
                }
            } else {
                conn.setDoOutput(false);
                conn.setDoInput(true);
                conn.setRequestMethod(method);
                conn.connect();
            }

            // Read response
            int statusCode = conn.getResponseCode();
            int responseLength = 0;

            try {
                in = conn.getInputStream();
            } catch (IOException e) {
                in = conn.getErrorStream();
            }

            if (in != null) {
                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = in.read(buffer)) != -1) {
                    responseLength += bytesRead;
                }
            }

            return new int[]{statusCode, responseLength};

        } finally {
            closeQuietly(out);
            closeQuietly(in);
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /**
     * Send HTTP request through proxy.
     * @return int array: [statusCode, responseLength]
     */
    private int[] sendHttpRequest(HttpRequest burpRequest, ProxyConfig config) throws Exception {
        HttpURLConnection conn = null;
        OutputStream out = null;
        InputStream in = null;

        try {
            URL url = new URL(burpRequest.url());

            // Create proxy
            Proxy proxy = new Proxy(Proxy.Type.HTTP, new InetSocketAddress(config.getHost(), config.getPort()));

            // Open connection through proxy
            conn = (HttpURLConnection) url.openConnection(proxy);

            // Set timeouts
            conn.setConnectTimeout(config.getTimeout());
            conn.setReadTimeout(config.getTimeout());

            // Set proxy authentication if configured
            if (config.hasAuth()) {
                String auth = config.getUsername() + ":" + config.getPassword();
                String encoded = Base64.getEncoder().encodeToString(auth.getBytes());
                conn.setRequestProperty("Proxy-Authorization", "Basic " + encoded);
            }

            // Copy headers from Burp request
            setRequestHeaders(conn, burpRequest);

            // Set request method and body
            String method = burpRequest.method();
            byte[] body = burpRequest.body().getBytes();

            if ("POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method) || body.length > 0) {
                conn.setDoOutput(true);
                conn.setDoInput(true);
                conn.setRequestMethod(method);

                if (body.length > 0) {
                    out = conn.getOutputStream();
                    out.write(body);
                    out.flush();
                }
            } else {
                conn.setDoOutput(false);
                conn.setDoInput(true);
                conn.setRequestMethod(method);
                conn.connect();
            }

            // Read response
            int statusCode = conn.getResponseCode();
            int responseLength = 0;

            try {
                in = conn.getInputStream();
            } catch (IOException e) {
                in = conn.getErrorStream();
            }

            if (in != null) {
                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = in.read(buffer)) != -1) {
                    responseLength += bytesRead;
                }
            }

            return new int[]{statusCode, responseLength};

        } finally {
            closeQuietly(out);
            closeQuietly(in);
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /**
     * Set request headers from Burp request to HttpURLConnection.
     */
    private void setRequestHeaders(HttpURLConnection conn, HttpRequest burpRequest) {
        // Headers to skip (hop-by-hop headers)
        Set<String> skipHeaders = new HashSet<>();
        skipHeaders.add("connection");
        skipHeaders.add("proxy-connection");
        skipHeaders.add("transfer-encoding");
        skipHeaders.add("content-length"); // Will be set automatically
        skipHeaders.add("host"); // Will be set automatically

        burpRequest.headers().forEach(header -> {
            String name = header.name();
            if (!skipHeaders.contains(name.toLowerCase())) {
                conn.setRequestProperty(name, header.value());
            }
        });
    }

    private void closeQuietly(Closeable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (IOException ignored) {
            }
        }
    }

    /**
     * Trust manager that accepts all certificates.
     */
    private static class TrustAllManager implements X509TrustManager {
        @Override
        public void checkClientTrusted(X509Certificate[] chain, String authType) {
        }

        @Override
        public void checkServerTrusted(X509Certificate[] chain, String authType) {
        }

        @Override
        public X509Certificate[] getAcceptedIssuers() {
            return new X509Certificate[0];
        }
    }

    /**
     * Hostname verifier that accepts all hostnames.
     */
    private static class TrustAllHostnameVerifier implements HostnameVerifier {
        @Override
        public boolean verify(String hostname, SSLSession session) {
            return true;
        }
    }

    public void clearQueue() {
        taskQueue.clear();
    }

    public int getQueueSize() {
        return taskQueue.size();
    }

    /**
     * Internal task wrapper.
     */
    private static class MirrorTask {
        private final HttpRequest request;
        private final TrafficEntry entry;

        MirrorTask(HttpRequest request, TrafficEntry entry) {
            this.request = request;
            this.entry = entry;
        }

        HttpRequest request() {
            return request;
        }

        TrafficEntry entry() {
            return entry;
        }
    }
}

