package com.example.RateLimiting.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.example.RateLimiting.filter.TokenBucketRateLimiterFilter;

// define how spring cloud gateway routes the incoming requests.
// client -> backend services

@Configuration
public class GatewayConfig {

    private final TokenBucketRateLimiterFilter tokenBucketRateLimiterFilter;

    public GatewayConfig(TokenBucketRateLimiterFilter tokenBucketRateLimiterFilter) {
        this.tokenBucketRateLimiterFilter = tokenBucketRateLimiterFilter;
    }
    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        // Starts building gateway routes. For local testing, forward a small set
        // of /api endpoints to internal controller endpoints so the gateway does
        // not proxy back into its own /api/** route.
        return builder.routes()
                .route("api-route", r -> r
                        .path("/api/health", "/api/rate-limit/status")
                        .filters(f -> f//Applies filters before forwarding the req
                                .rewritePath("/api/(?<segment>.*)", "/gateway/${segment}")
                                .filter(tokenBucketRateLimiterFilter.apply(new TokenBucketRateLimiterFilter.Config()))
                        )
                        .uri("forward:/")
                )
                .build();
    }
}
// Request arrives -> stripPrefix(1) -> remove /api/prefix -> TokenBucketRateLimiterFilter -> api-server-url
