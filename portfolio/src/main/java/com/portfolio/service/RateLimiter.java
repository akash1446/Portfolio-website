package com.portfolio.service;
import java.util.*;
import org.springframework.stereotype.Component;
/** Small in-memory limiter. Keys such as an IP address are kept only in memory for the window and are never written to the database. */
@Component
public class RateLimiter {
  private final Map<String, Deque<Long>> hits = new HashMap<>();
  public synchronized boolean allow(String key, int max, long windowMs) {
    long now = System.currentTimeMillis();
    if (hits.size() > 50_000) hits.clear();
    Deque<Long> q = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
    while (!q.isEmpty() && now - q.peekFirst() > windowMs) q.pollFirst();
    if (q.size() >= max) return false;
    q.addLast(now); return true;
  }
}
