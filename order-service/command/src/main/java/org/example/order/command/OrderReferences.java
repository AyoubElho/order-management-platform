package org.example.order.command;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.UUID;

@Component
class OrderReferences {
    private final RestClient.Builder builder;
    private final LoadBalancerClient loadBalancer;
    private final String customerUrl;
    private final String inventoryUrl;

    OrderReferences(RestClient.Builder builder, LoadBalancerClient loadBalancer,
                    @Value("${customer.query.url}") String customerUrl,
                    @Value("${inventory.query.url}") String inventoryUrl) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(3000);
        this.builder = builder.requestFactory(factory);
        this.loadBalancer = loadBalancer;
        this.customerUrl = customerUrl;
        this.inventoryUrl = inventoryUrl;
    }

    void requireCustomer(UUID id) {
        try {
            client("customer-query", customerUrl).get().uri("/customers/{id}", id).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Customer not found", e);
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Customer service unavailable", e);
        }
    }

    BigDecimal productPrice(UUID id, int quantity) {
        try {
            Product product = client("inventory-query", inventoryUrl).get().uri("/products/{id}", id).retrieve().body(Product.class);
            if (product == null || product.price() == null || product.price().signum() < 0
                    || product.quantity() == null || product.quantity() < quantity || !"DISPONIBLE".equals(product.status())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product unavailable or insufficient stock");
            }
            return product.price();
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product not found", e);
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Inventory service unavailable", e);
        }
    }

    private RestClient client(String service, String fallbackUrl) {
        ServiceInstance instance = loadBalancer.choose(service);
        RestClient.Builder client = builder.clone().baseUrl(instance == null ? fallbackUrl : instance.getUri().toString());
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken authentication) {
            client.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + authentication.getToken().getTokenValue());
        }
        return client.build();
    }

    record Product(BigDecimal price, Integer quantity, String status) { }
}
