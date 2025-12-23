package com.nowcoder.community.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collection;
import java.util.Collections;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Consistent hashing ring implementation.
 *
 * <p>Typical usage: map a key (e.g. userId, cacheKey) to a node (e.g. ip:port) with minimal remapping
 * when nodes are added/removed. Virtual nodes are used to improve distribution.</p>
 *
 * <p>Note: this class is not thread-safe. If used concurrently, protect it with external synchronization.</p>
 */
public class ConsistentHashRing {

    /**
     * Hash ring, mapping hash position -> real node id.
     */
    private final TreeMap<Long, String> ring = new TreeMap<>();

    /**
     * Number of virtual nodes per real node.
     */
    private final int virtualNodes;

    public ConsistentHashRing(int virtualNodes) {
        if (virtualNodes <= 0) {
            throw new IllegalArgumentException("virtualNodes must be > 0");
        }
        this.virtualNodes = virtualNodes;
    }

    public ConsistentHashRing(int virtualNodes, Collection<String> initialNodes) {
        this(virtualNodes);
        if (initialNodes != null) {
            for (String node : initialNodes) {
                addNode(node);
            }
        }
    }

    public int getVirtualNodes() {
        return virtualNodes;
    }

    /**
     * Adds a real node and its virtual nodes onto the ring.
     */
    public void addNode(String node) {
        if (node == null || node.trim().isEmpty()) {
            throw new IllegalArgumentException("node must be non-empty");
        }
        for (int i = 0; i < virtualNodes; i++) {
            long h = hash32(node + "#VN" + i);
            ring.put(h, node);
        }
    }

    /**
     * Removes a real node and its virtual nodes from the ring.
     */
    public void removeNode(String node) {
        if (node == null || node.trim().isEmpty()) {
            return;
        }
        for (int i = 0; i < virtualNodes; i++) {
            long h = hash32(node + "#VN" + i);
            ring.remove(h);
        }
    }

    /**
     * Gets the node responsible for the given key.
     *
     * @return node id, or null if ring is empty
     */
    public String getNode(String key) {
        if (ring.isEmpty()) {
            return null;
        }
        long h = hash32(key == null ? "" : key);
        SortedMap<Long, String> tail = ring.tailMap(h);
        Long nodeHash = tail.isEmpty() ? ring.firstKey() : tail.firstKey();
        return ring.get(nodeHash);
    }

    /**
     * Returns an immutable snapshot of the current ring (hash -> node).
     */
    public SortedMap<Long, String> snapshot() {
        return Collections.unmodifiableSortedMap(new TreeMap<>(ring));
    }

    /**
     * 32-bit hash in range [0, 2^32-1], returned as long to keep it non-negative.
     *
     * <p>We use MD5 (available in JDK) and take the first 4 bytes.</p>
     */
    private static long hash32(String input) {
        byte[] bytes = (input == null ? "" : input).getBytes(StandardCharsets.UTF_8);
        byte[] digest = md5(bytes);
        return ((digest[0] & 0xffL) << 24)
                | ((digest[1] & 0xffL) << 16)
                | ((digest[2] & 0xffL) << 8)
                | (digest[3] & 0xffL);
    }

    private static byte[] md5(byte[] input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            return md.digest(input);
        } catch (NoSuchAlgorithmException e) {
            // MD5 is guaranteed by the JDK; if missing, fail fast.
            throw new IllegalStateException("MD5 not available", e);
        }
    }
}

