package org.example.customer.common;

public record CustomerChangedEvent(String id, long revision, boolean deleted,
                                   String name, String address, String email, String phone) {
}
