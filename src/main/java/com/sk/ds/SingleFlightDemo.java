package com.sk.ds;

import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class SingleFlightDemo {

    private final Map<String, String> cache =
            new ConcurrentHashMap<>();

    private final Map<String, CompletableFuture<String>> inFlight =
            new ConcurrentHashMap<>();

    private final AtomicInteger dbCalls = new AtomicInteger(0);

    public String getProduct(String key) {

        // 1. Check cache
        String product = cache.get(key);

        if (product != null) {
            return product;
        }

        // 2. Create a future
        CompletableFuture<String> future =
                new CompletableFuture<>();

        // 3. Elect one thread
        CompletableFuture<String> existing =
                inFlight.putIfAbsent(key, future);

        // 4. If someone is already fetching, wait
        if (existing != null) {
            return existing.join();
        }

        try {

            // 5. Double-check the cache
            product = cache.get(key);

            if (product == null) {

                // 6. Fetch from database
                product = fetchFromDB(key);

                cache.put(key, product);
            }

            // 7. Publish result to all waiting threads
            future.complete(product);

            return product;

        } catch (RuntimeException | Error e) {

            // 8. Notify waiting threads about failure
            future.completeExceptionally(e);

            throw e;

        } finally {

            // 9. Clean up the future
            inFlight.remove(key, future);
        }
    }

    private String fetchFromDB(String key) {

        dbCalls.incrementAndGet();

        System.out.println(
                Thread.currentThread().getName()
                + " fetching product " + key + " from DB"
        );

        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }

        return switch (key) {
            case "42" -> "iPhone";
            case "99" -> "Samsung";
            default -> "Unknown Product";
        };
    }

    public static void main(String[] args)
            throws InterruptedException {

        SingleFlightDemo service = new SingleFlightDemo();

        ExecutorService executor =
                Executors.newFixedThreadPool(100);

        CountDownLatch start = new CountDownLatch(1);

        // 100 requests for iPhone
        for (int i = 0; i < 100; i++) {

            executor.submit(() -> {
                try {
                    start.await();

                    String product = service.getProduct("42");

                    System.out.println(
                            Thread.currentThread().getName()
                            + " received " + product
                    );

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        // One request for Samsung, on an independent thread
        Thread samsungThread = new Thread(() -> {
            try {
                start.await();

                String product = service.getProduct("99");

                System.out.println("Received: " + product);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        samsungThread.start();

        // Release all requests
        start.countDown();

        executor.shutdown();
        executor.awaitTermination(1, TimeUnit.MINUTES);

        samsungThread.join();

        System.out.println("\nTotal DB calls: "
                + service.dbCalls.get());

        System.out.println("Cache: " + service.cache);

        System.out.println("InFlight: " + service.inFlight);
    }
}