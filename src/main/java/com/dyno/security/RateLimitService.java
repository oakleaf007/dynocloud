package com.dyno.security;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.springframework.stereotype.Service;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;

@Service
public class RateLimitService {

    private final ConcurrentMap<String, Bucket> buckets = new ConcurrentHashMap<>();
    public boolean allowRequest(String key) {
        // retrieve it if exist else create new bucket for this IP

        Bucket bucket = buckets.computeIfAbsent(key, k -> createBucket());

        return bucket.tryConsume(1);
    }

    private Bucket createBucket() {
        // configuring limit
        Bandwidth limit = Bandwidth.builder().capacity(5).refillGreedy(5, Duration.ofMinutes(1)).build();

        return Bucket.builder().addLimit(limit).build();
    }

}
