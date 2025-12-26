package service;

import burp.api.montoya.http.message.requests.HttpRequest;
import model.MirrorProfile;
import model.ProxyConfig;
import model.TrafficEntry;
import utils.LogUtil;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;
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
        
        try {
            HttpClient client = buildHttpClient(config);
            java.net.http.HttpRequest javaRequest = buildJavaRequest(task.request, config);
            
            HttpResponse<byte[]> response = client.send(javaRequest, HttpResponse.BodyHandlers.ofByteArray());
            
            long elapsed = System.currentTimeMillis() - startTime;
            task.entry.setMirrorResult(response.statusCode(), response.body().length, elapsed);
            profile.incrementSuccess();
            LogUtil.debug("Mirror success: " + task.request.url() + " -> " + response.statusCode());
            
        } catch (Exception e) {
            long elapsed = System.currentTimeMillis() - startTime;
            task.entry.setError(e.getMessage(), elapsed);
            profile.incrementFailure();
            LogUtil.error("Mirror failed: " + task.request.url(), e);
        }
        
        if (onEntryComplete != null) {
            onEntryComplete.accept(task.entry);
        }
    }

    private HttpClient buildHttpClient(ProxyConfig config) {
        return HttpClient.newBuilder()
                .proxy(ProxySelector.of(new InetSocketAddress(config.getHost(), config.getPort())))
                .connectTimeout(Duration.ofMillis(config.getTimeout()))
                .build();
    }

    private java.net.http.HttpRequest buildJavaRequest(HttpRequest burpRequest, ProxyConfig config) {
        java.net.http.HttpRequest.Builder builder = java.net.http.HttpRequest.newBuilder()
                .uri(URI.create(burpRequest.url()))
                .timeout(Duration.ofMillis(config.getTimeout()));

        // Add proxy authentication if configured
        if (config.hasAuth()) {
            String auth = config.getUsername() + ":" + config.getPassword();
            String encoded = Base64.getEncoder().encodeToString(auth.getBytes());
            builder.header("Proxy-Authorization", "Basic " + encoded);
        }

        // Copy headers from Burp request
        burpRequest.headers().forEach(header -> {
            String name = header.name();
            // Skip hop-by-hop headers
            if (!name.equalsIgnoreCase("Connection") && 
                !name.equalsIgnoreCase("Proxy-Connection") &&
                !name.equalsIgnoreCase("Transfer-Encoding")) {
                builder.header(name, header.value());
            }
        });

        // Set method and body
        String method = burpRequest.method();
        byte[] body = burpRequest.body().getBytes();
        
        if (body.length > 0) {
            builder.method(method, java.net.http.HttpRequest.BodyPublishers.ofByteArray(body));
        } else {
            builder.method(method, java.net.http.HttpRequest.BodyPublishers.noBody());
        }

        return builder.build();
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

