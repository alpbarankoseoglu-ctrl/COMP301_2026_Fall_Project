package edu.ev.common;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class Contracts {
    private Contracts() {}
    public static final String QUEUE = "current.completed.v1";
    public static final String FAILED = "current.failed.v1";
    public record Point(long id, String station, String district, String address, String connector,
                        int kw, BigDecimal rate, boolean online) {}
    public record Claim(UUID id, String driver, long pointId, String station, int kw, BigDecimal rate) {}
    public record ChargingSessionCompleted(UUID sessionId, UUID reservationId, String driver, String station,
                                           BigDecimal kwh, BigDecimal rate, Instant endedAt) {}
}
