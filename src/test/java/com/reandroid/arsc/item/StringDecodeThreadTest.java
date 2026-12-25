package com.reandroid.arsc.item;

import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class StringDecodeThreadTest {

    private static final int THREADS = 8;
    private static final int ROUNDS = 20000;

    @Test
    public void testUtf8() throws Exception {
        decodeInThreads(true, "text \u00E4\u20AC");
    }
    @Test
    public void testUtf16() throws Exception {
        decodeInThreads(false, "text \u00E4\u20AC");
    }
    @Test
    public void testThreeByteSurrogates() throws Exception {
        decodeInThreads(true, "text \uD83D\uDE00");
    }

    private static void decodeInThreads(boolean utf8, String text) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(THREADS);
        try {
            CyclicBarrier barrier = new CyclicBarrier(THREADS);
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                // each thread has its own item and its own text
                String expected = text + i;
                StringItem item = new StringItem(utf8);
                item.set(expected);
                byte[] bytes = item.getBytes();
                futures.add(executor.submit(() -> {
                    barrier.await();
                    for (int j = 0; j < ROUNDS; j++) {
                        Assert.assertEquals(expected, item.decodeString(bytes));
                    }
                    return null;
                }));
            }
            for (Future<?> future : futures) {
                future.get();
            }
        } finally {
            executor.shutdownNow();
        }
    }
}
