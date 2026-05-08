package com.example.RateLimiting.filter;

import com.example.RateLimiting.service.RateLimiterService;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;

import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

@Component
public class TokenBucketRateLimiterFilter
        extends AbstractGatewayFilterFactory<TokenBucketRateLimiterFilter.Config> {
    // Client Request → GatewayFilter → Check Rate Limit
    // Global Filters → applied to all routes
    // Route Filters → applied to specific routes
    // Custom Filters → your own implementation
    private final RateLimiterService rateLimiterService;
    public TokenBucketRateLimiterFilter(RateLimiterService rateLimiterService) {
        super(Config.class);
        this.rateLimiterService = rateLimiterService;
    }
    @Override
    public TokenBucketRateLimiterFilter.Config newConfig() {
        return new Config();
    }

    @Override
    //how will we intercept the request
    public GatewayFilter apply(Config config) {

        return(exchange, chain) -> {
            ServerHttpRequest request = exchange.getRequest();
            ServerHttpResponse response = exchange.getResponse();

            String clientId = getClientId(request);
            if(!rateLimiterService.isAllowed(clientId)){
                response.setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
                addRateLimitHeaders(response,clientId);
                String errorBody = String.format(
                        "{\"error\":\"Rate limited exceeded\",\"clientId\":\"%s\"}",
                        clientId
                );
                return response.writeWith(
                        Mono.just(response.bufferFactory().wrap(errorBody.getBytes(StandardCharsets.UTF_8)))
                );
            }
            return chain.filter(exchange).then(Mono.fromRunnable(() -> {
                addRateLimitHeaders(response, clientId);
            }));
        };
    }
    private void addRateLimitHeaders(ServerHttpResponse response, String clientId) {

        response.getHeaders().add("X-RateLimit-Limit", String.valueOf(rateLimiterService.getCapacity(clientId)));
        response.getHeaders().add("X-RateLimit-Remaining", String.valueOf(rateLimiterService.getAvailableTokens(clientId)));

    }

    //tries to identify the client making request
    public String getClientId(ServerHttpRequest request) {
        String xForwardedFor = request.getHeaders().getFirst("X-Forwarded-For");
        //contains original client ip : X-Forwarded-For: 192.168.1.10, 10.0.0.2
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();//first ip is the actual one
        }
        //fallback to direct ip
        var remoteAddress = request.getRemoteAddress();
        if (remoteAddress != null && remoteAddress.getAddress() != null) {
            return remoteAddress.getAddress().getHostAddress();
        }
        return "unknown";
    }
    public static class Config {
    }

}