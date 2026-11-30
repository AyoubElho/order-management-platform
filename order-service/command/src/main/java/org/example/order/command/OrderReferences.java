package org.example.order.command;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.UUID;

@Component
class OrderReferences {
    private final RestClient customers;
    private final RestClient products;

    OrderReferences(RestClient.Builder builder,
                    @Value("${customer.query.url}") String customerUrl,
                    @Value("${inventory.query.url}") String inventoryUrl) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(3000);
        this.customers = builder.clone().requestFactory(factory).baseUrl(customerUrl).build();
        this.products = builder.clone().requestFactory(factory).baseUrl(inventoryUrl).build();
    }

    void requireCustomer(UUID id) {
        try {
            customers.get().uri("/customers/{id}", id).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Customer not found", e);
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Customer service unavailable", e);
        }
    }

    BigDecimal productPrice(UUID id, int quantity) {
        try {
            Product product = products.get().uri("/products/{id}", id).retrieve().body(Product.class);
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

    record Product(BigDecimal price, Integer quantity, String status) { }
}
