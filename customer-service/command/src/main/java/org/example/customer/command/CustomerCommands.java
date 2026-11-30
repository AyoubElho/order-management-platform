package org.example.customer.command;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

record CreateCustomer(@TargetAggregateIdentifier String id, String name, String address, String email, String phone) { }
record UpdateCustomer(@TargetAggregateIdentifier String id, String name, String address, String email, String phone) { }
record DeleteCustomer(@TargetAggregateIdentifier String id) { }
