package com.example.RateLimiting.service;


import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor

public class RateLimiterService {

    private final RedisTokenBucketService redisTokenBucketService;
    public boolean isAllowed(String clientId){
        return redisTokenBucketService.isAllowed(clientId);
    }

    public long getCapacity(String clientId) {
        return redisTokenBucketService.getCapacity(clientId);
    }

    public long getAvailableTokens(String clientId) {
        return redisTokenBucketService.getAvailableTokens(clientId);
    }
    //Client Request > GatewayFilter (intercepts request) > Check Rate
//Global Filters -> applied to all routes
//Route Filters -> applied to specific routes
//Custom Filters -> your own implementation of filter

}
