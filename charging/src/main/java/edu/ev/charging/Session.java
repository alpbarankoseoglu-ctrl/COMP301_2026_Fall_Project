package edu.ev.charging;

import edu.ev.common.Contracts.*;
import jakarta.persistence.*;
import java.math.*;
import java.time.*;
import java.util.UUID;

@Entity @Table(name="charge_session")
public class Session {
    @Id public UUID id;
    @Column(unique=true, nullable=false) public UUID reservationId;
    public String driver, station;
    public long pointId;
    public int kw;
    public BigDecimal rate;
    @Column(precision=12,scale=3) public BigDecimal kwh;
    public Instant startedAt, endedAt;
    public long seconds;
    public boolean published, released;
    public String status;
    @Version Long version;

    protected Session() {}
    Session(Claim c, Instant now) {
        id=UUID.randomUUID(); reservationId=c.id(); driver=c.driver(); pointId=c.pointId();
        station=c.station(); kw=c.kw(); rate=c.rate(); startedAt=now; status="ACTIVE";
    }
    void stop(Instant now) {
        if (endedAt != null) return;
        endedAt=now;
        seconds=Math.max(1,Duration.between(startedAt,now).getSeconds());
        // One wall-clock second represents a simulated minute, limited to 60 kWh.
        kwh=BigDecimal.valueOf(kw).multiply(BigDecimal.valueOf(seconds))
            .divide(BigDecimal.valueOf(60),3,RoundingMode.HALF_UP).min(new BigDecimal("60.000"));
        status="COMPLETED";
    }
    ChargingSessionCompleted event() {
        return new ChargingSessionCompleted(id,reservationId,driver,station,kwh,rate,endedAt);
    }
}
