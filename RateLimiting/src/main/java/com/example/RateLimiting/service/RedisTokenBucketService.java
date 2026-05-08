package com.example.RateLimiting.service;


import com.example.RateLimiting.config.RateLimiterProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

@Service
@RequiredArgsConstructor

//store token bucket state in redis
//manage tokens per client
//handle token refill based on time
//provide rate limit logic

public class RedisTokenBucketService {

    private final JedisPool jedisPool;

    private final RateLimiterProperties properties;


    private final String TOKENS_KEY_PREFIX = "rate_limiter:tokens:";
    private final String LAST_REFILL_KEY_PREFIX = "rate_limiter:last_refill:";
    //pattern:
    //rate_limiter: {type}: {clientid}

    public boolean isAllowed(String clientId) {
    //to check if the request from the given client should be allowed

        //each client has its own token bucket, create a unique reids key
        String tokenKey = TOKENS_KEY_PREFIX + clientId;
        try (Jedis jedis = jedisPool.getResource()) {
            refillTokens(clientId, jedis);
            String tokenStr = jedis.get(tokenKey);
            long currentTokens = tokenStr != null
                    ? Long.parseLong(tokenStr)
                    : properties.getCapacity();

            if(currentTokens<=0){
                return false;
            }//if no tokens left, request denied
            long decremented= jedis.decr(tokenKey);
            return decremented>=0;
        }
    }

    public long getCapacity(String clientId){
        return properties.getCapacity();
    }
    public long getAvailableTokens(String clientId) {

        String tokenKey = TOKENS_KEY_PREFIX + clientId;
        try (Jedis jedis = jedisPool.getResource()) {
            refillTokens(clientId, jedis);
            String tokenStr = jedis.get(tokenKey);
            return tokenStr != null
                    ? Long.parseLong(tokenStr)
                    : properties.getCapacity();
        }
    }
    public void refillTokens(String clientId, Jedis jedis) {
        String tokensKey = TOKENS_KEY_PREFIX + clientId;
        String lastRefillKey = LAST_REFILL_KEY_PREFIX + clientId;
        long now = System.currentTimeMillis();
        String lastRefillStr = jedis.get(lastRefillKey);
        if (lastRefillStr == null) {
            jedis.set(tokensKey, String.valueOf(properties.getCapacity()));
            jedis.set(lastRefillKey, String.valueOf(now));
            return;
        }
        long lastRefillTime = Long.parseLong(lastRefillStr);
        long elapsedTime = now - lastRefillTime;

        if (elapsedTime <= 0) {
            return;
        }
        long tokensToAdd = (elapsedTime * properties.getRefillRate()) / 1000;
        //since elapsed time is in millisecond
        if (tokensToAdd <= 0)
            return;
        //initialise tokens for a client in redis

        String tokenStr = jedis.get(tokensKey);
        long currentTokens = tokenStr != null ? Long.parseLong(tokenStr) : properties.getCapacity();
        long newTokens = Math.min(properties.getCapacity(), currentTokens + tokensToAdd);
        //we check how many tokens we have to add
        jedis.set(tokensKey,String.valueOf(newTokens));
        jedis.set(lastRefillKey, String.valueOf(now));
    }
}
