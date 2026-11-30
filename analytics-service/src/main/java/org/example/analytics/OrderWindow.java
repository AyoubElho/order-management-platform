package org.example.analytics;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderWindow(Instant start, Instant end, long count, BigDecimal total) { }
