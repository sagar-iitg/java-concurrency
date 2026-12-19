package com.sk.ds;

import java.util.HashMap;
import java.util.Map;

public class HashMapExample {

    public static void main(String[] args)
            throws InterruptedException {

        int failures = 0;

        for (int i = 0; i < 10_000; i++) {

            Map<Integer, String> map = new HashMap<>(16);

            map.put(2, "Orange");

            Thread t1 = new Thread(() -> {
                map.put(1, "Apple");
            });

            Thread t2 = new Thread(() -> {
                map.put(17, "Mango");
            });

            t1.start();
            t2.start();

            t1.join();
            t2.join();

            if (!map.containsKey(1) || !map.containsKey(17)) {
                failures++;
                System.out.println("Failure: " + map);
            }
        }

        System.out.println("Total experiments: 10000");
        System.out.println("Total failures: " + failures);
    }
}