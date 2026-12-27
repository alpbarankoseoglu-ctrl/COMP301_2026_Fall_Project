package edu.ev.reservation;

import edu.ev.common.Contracts.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Entity
public class Booking {
    @Id public UUID id;
    public String driver, station;
    public long pointId;
    public int kw;
    public BigDecimal rate;
    public Instant createdAt;
    @Enumerated(EnumType.STRING) public State status;
    public enum State { RESERVED, CANCELLED, CHARGING, COMPLETED }

    // PostgreSQL accepts many NULLs but only one non-null value per point.
    @Column(unique=true) Long occupiedPoint;

    protected Booking() {}
    Booking(String driver, Point p) {
        if (!p.online()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Point is offline.");
        id=UUID.randomUUID(); this.driver=driver; createdAt=Instant.now();
        pointId=p.id(); occupiedPoint=pointId; station=p.station(); kw=p.kw(); rate=p.rate();
        status=State.RESERVED;
    }
    public void cancel() {
        if (status == State.CANCELLED) return;
        require(State.RESERVED);
        occupiedPoint=null;
        status=State.CANCELLED;
    }
    public Claim claim() {
        if (status != State.CHARGING) require(State.RESERVED);
        status=State.CHARGING;
        return new Claim(id,driver,pointId,station,kw,rate);
    }
    public void finish() {
        if (status == State.COMPLETED) return;
        require(State.CHARGING);
        status=State.COMPLETED;
        occupiedPoint=null;
    }
    private void require(State state) {
        if (status != state) throw new ResponseStatusException(HttpStatus.CONFLICT,"Reservation is "+status);
    }
}
