package edu.ev.billing;

import edu.ev.common.Contracts.ChargingSessionCompleted;
import jakarta.persistence.*;
import java.math.*;
import java.time.Instant;
import java.util.UUID;

@Entity
public class Bill {
    @Id public UUID sessionId;
    public UUID reservationId;
    public String driver, station;
    @Column(precision=12, scale=3) public BigDecimal kwh;
    public BigDecimal rate, amount;
    public String currency, status;
    public Instant endedAt;
    protected Bill() {}
    Bill(ChargingSessionCompleted event) {
        if (event.sessionId()==null || event.reservationId()==null || event.driver()==null ||
            event.station()==null || event.endedAt()==null || event.kwh().signum()<=0 || event.rate().signum()<=0)
            throw new IllegalArgumentException("Invalid completion event");
        sessionId=event.sessionId(); reservationId=event.reservationId(); driver=event.driver();
        station=event.station(); kwh=event.kwh(); rate=event.rate(); endedAt=event.endedAt();
        amount=kwh.multiply(rate).setScale(2,RoundingMode.HALF_UP);
        currency="TRY"; status="SIMULATED_PAID";
    }
}
