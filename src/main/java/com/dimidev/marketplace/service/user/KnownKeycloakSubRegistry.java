package com.dimidev.marketplace.service.user;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class KnownKeycloakSubRegistry {

    public static final String KEY_PREFIX = "user_sub:";

    private final StringRedisTemplate stringRedisTemplate;
    private final Duration ttl;

    public KnownKeycloakSubRegistry(
            StringRedisTemplate stringRedisTemplate,
            @Value("${app.cache.known-sub-ttl:PT168H}") Duration ttl
    ) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.ttl = ttl;
    }

    public boolean isKnown(String keycloakSub) {
        Boolean exists = stringRedisTemplate.hasKey(toKey(keycloakSub));
        return Boolean.TRUE.equals(exists);
    }

    public void remember(String keycloakSub) {
        stringRedisTemplate.opsForValue().set(toKey(keycloakSub), "1", ttl);
    }

    public void forget(String keycloakSub) {
        stringRedisTemplate.delete(toKey(keycloakSub));
    }

    private String toKey(String keycloakSub) {
        return KEY_PREFIX + keycloakSub;
    }
}


