package com.sk.ds;

import java.util.concurrent.CompletableFuture;

public class FutureDemo {

    public static void main(String[] args)
            throws InterruptedException {

        CompletableFuture<String> future = new CompletableFuture<>();

        Thread B = new Thread(() -> {

            System.out.println("B: Waiting");

            String result = future.join();

            System.out.println("B: " + result);
        });

        B.start();

        Thread.sleep(3000);

        future.complete("iPhone 17");
    }
}