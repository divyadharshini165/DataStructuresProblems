import java.util.*;
import java.util.concurrent.*;

public class DNSCacheManager {

    // Max cache size
    private final int MAX_SIZE;

    // Cache Map (LRU enabled)
    private final Map<String, DNSEntry> cache;

    // Metrics
    private long cacheHits = 0;
    private long cacheMisses = 0;
    private long totalLookupTime = 0;
    private long totalRequests = 0;

    // Entry Class
    static class DNSEntry {
        String domain;
        String ipAddress;
        long expiryTime; // epoch millis

        DNSEntry(String domain, String ipAddress, long ttlSeconds) {
            this.domain = domain;
            this.ipAddress = ipAddress;
            this.expiryTime = System.currentTimeMillis() + (ttlSeconds * 1000);
        }

        boolean isExpired() {
            return System.currentTimeMillis() > expiryTime;
        }
    }

    public DNSCacheManager(int maxSize) {
        this.MAX_SIZE = maxSize;

        this.cache = new LinkedHashMap<>(16, 0.75f, true) {
            protected boolean removeEldestEntry(Map.Entry<String, DNSEntry> eldest) {
                return size() > MAX_SIZE; // LRU eviction
            }
        };

        startCleanupTask();
    }

    // Resolve domain
    public synchronized String resolve(String domain) {

        long startTime = System.nanoTime();
        totalRequests++;

        DNSEntry entry = cache.get(domain);

        if (entry != null && !entry.isExpired()) {
            cacheHits++;
            totalLookupTime += (System.nanoTime() - startTime);
            return "Cache HIT → " + entry.ipAddress;
        }

        // Cache Miss or Expired
        cacheMisses++;

        String ip = queryUpstreamDNS(domain);

        cache.put(domain, new DNSEntry(domain, ip, 5)); // 5 sec TTL for demo

        totalLookupTime += (System.nanoTime() - startTime);

        return "Cache MISS → Queried upstream → " + ip;
    }

    // Simulate upstream DNS (100ms delay)
    private String queryUpstreamDNS(String domain) {
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        // Generate fake IP
        return "172.217.14." + new Random().nextInt(255);
    }

    // Cleanup expired entries
    private void startCleanupTask() {
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

        scheduler.scheduleAtFixedRate(() -> {
            synchronized (this) {
                Iterator<Map.Entry<String, DNSEntry>> iterator = cache.entrySet().iterator();
                while (iterator.hasNext()) {
                    Map.Entry<String, DNSEntry> entry = iterator.next();
                    if (entry.getValue().isExpired()) {
                        iterator.remove();
                    }
                }
            }
        }, 5, 5, TimeUnit.SECONDS);
    }

    // Stats
    public synchronized String getCacheStats() {
        double hitRate = totalRequests == 0 ? 0 :
                ((double) cacheHits / totalRequests) * 100;

        double avgLookupMs = totalRequests == 0 ? 0 :
                (totalLookupTime / 1_000_000.0) / totalRequests;

        return String.format(
                "Hit Rate: %.2f%% | Avg Lookup Time: %.2f ms | Total Requests: %d",
                hitRate, avgLookupMs, totalRequests
        );
    }

    // Test Main
    public static void main(String[] args) throws InterruptedException {

        DNSCacheManager dnsCache = new DNSCacheManager(3);

        System.out.println(dnsCache.resolve("google.com"));
        System.out.println(dnsCache.resolve("google.com"));
        System.out.println(dnsCache.resolve("openai.com"));
        System.out.println(dnsCache.resolve("github.com"));
        System.out.println(dnsCache.resolve("stackoverflow.com")); // triggers LRU

        Thread.sleep(6000); // wait for TTL expiry

        System.out.println(dnsCache.resolve("google.com")); // expired

        System.out.println(dnsCache.getCacheStats());
    }
}
