package com.nowcoder.community.util;

import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class ConsistentHashRingTests {

    @Test
    public void shouldMapKeyToSomeNode() {
        ConsistentHashRing ring = new ConsistentHashRing(100, Arrays.asList("A", "B", "C"));
        String node = ring.getNode("user:123");
        Assert.assertNotNull(node);
        Assert.assertTrue(Arrays.asList("A", "B", "C").contains(node));
    }

    @Test
    public void shouldRemapOnlySmallPartWhenAddNode() {
        int keys = 10_000;
        ConsistentHashRing ring = new ConsistentHashRing(200, Arrays.asList("A", "B", "C"));

        Map<String, String> before = new HashMap<>();
        for (int i = 0; i < keys; i++) {
            String k = "k" + i;
            before.put(k, ring.getNode(k));
        }

        ring.addNode("D");

        int moved = 0;
        for (int i = 0; i < keys; i++) {
            String k = "k" + i;
            String after = ring.getNode(k);
            if (!before.get(k).equals(after)) {
                moved++;
            }
        }

        double ratio = moved * 1.0 / keys;
        // Expected about 1/(N+1) = 1/4 = 0.25, allow a broad range to avoid flaky tests.
        Assert.assertTrue("moved ratio=" + ratio, ratio > 0.15 && ratio < 0.35);
    }

    @Test
    public void shouldNotReturnRemovedNode() {
        int keys = 5_000;
        ConsistentHashRing ring = new ConsistentHashRing(200, Arrays.asList("A", "B", "C"));

        ring.removeNode("B");

        for (int i = 0; i < keys; i++) {
            String node = ring.getNode("k" + i);
            Assert.assertNotEquals("B", node);
        }
    }
}

