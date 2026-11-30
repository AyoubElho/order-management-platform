package org.example.order.command;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.client.RestClient;

import java.net.InetSocketAddress;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class OrderReferencesTest {
    private final LoadBalancerClient loadBalancer = mock(LoadBalancerClient.class);
    private final AtomicInteger requests = new AtomicInteger();
    private final AtomicReference<String> authorization = new AtomicReference<>();
    private HttpServer server;

    @BeforeEach
    void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/customers", exchange -> {
            requests.incrementAndGet();
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() { SecurityContextHolder.clearContext(); server.stop(0); }

    @Test
    void forwardsTheAuthenticatedAccessTokenToTheQueryService() {
        var jwt = Jwt.withTokenValue("test-access-token").header("alg", "none").claim("sub", "user").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
        String fallback = "http://127.0.0.1:" + server.getAddress().getPort();
        var references = new OrderReferences(RestClient.builder(), loadBalancer, fallback, fallback);
        references.requireCustomer(UUID.randomUUID());
        assertThat(authorization).hasValue("Bearer test-access-token");
    }

    @Test
    void usesDiscoveredInstanceWhenAvailable() {
        when(loadBalancer.choose("customer-query")).thenReturn(new DefaultServiceInstance(
                "test", "customer-query", "127.0.0.1", server.getAddress().getPort(), false));
        var references = new OrderReferences(RestClient.builder(), loadBalancer, "http://127.0.0.1:1", "http://127.0.0.1:1");
        references.requireCustomer(UUID.randomUUID());
        assertThat(requests).hasValue(1);
    }

    @Test
    void usesConfiguredAddressWhenNoInstanceIsDiscovered() {
        String fallback = "http://127.0.0.1:" + server.getAddress().getPort();
        var references = new OrderReferences(RestClient.builder(), loadBalancer, fallback, fallback);
        references.requireCustomer(UUID.randomUUID());
        assertThat(requests).hasValue(1);
    }
}
