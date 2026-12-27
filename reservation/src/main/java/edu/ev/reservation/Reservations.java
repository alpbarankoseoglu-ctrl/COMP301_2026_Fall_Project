package edu.ev.reservation;

import edu.ev.common.*;
import edu.ev.common.Contracts.*;
import jakarta.persistence.LockModeType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.security.Principal;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.jpa.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

interface Bookings extends JpaRepository<Booking,UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Booking> findByIdAndDriver(UUID id, String driver);
    List<Booking> findByDriverOrderByCreatedAtDesc(String driver);
    @Query("select b.occupiedPoint from Booking b where b.occupiedPoint is not null")
    List<Long> occupied();
}

@RestController
public class Reservations {
    private final Bookings bookings;
    private final RestClient stations;
    private final String key;

    Reservations(Bookings bookings, @Value("${STATION_URL:http://localhost:8081}") String origin,
                 @Value("${app.internal}") String key) {
        this.bookings=bookings; this.key=key;
        this.stations=Remote.client(origin,key);
    }

    public record Request(@Positive long pointId) {}
    @GetMapping("/api/reservations/occupied")
    public List<Long> occupied() { return bookings.occupied(); }

    @GetMapping("/api/reservations")
    public List<Booking> mine(Principal principal) {
        return bookings.findByDriverOrderByCreatedAtDesc(principal.getName());
    }

    @PostMapping("/api/reservations") @ResponseStatus(HttpStatus.CREATED)
    public Booking reserve(@Valid @RequestBody Request request, Principal principal) {
        var point=Remote.repeatable(() -> stations.get().uri("/api/stations/{id}",request.pointId())
                .retrieve().body(Point.class));
        return bookings.saveAndFlush(new Booking(principal.getName(),point));
    }

    @DeleteMapping("/api/reservations/{id}") @Transactional
    public Booking cancel(@PathVariable UUID id, Principal principal) {
        var booking=lock(id,principal.getName());
        booking.cancel();
        return booking;
    }

    @PutMapping("/internal/reservations/{id}/claim") @Transactional
    public Claim claim(@PathVariable UUID id, @RequestHeader("X-Service-Key") String secret,
                       @RequestParam String driver) {
        Security.checkInternal(key,secret);
        return lock(id,driver).claim();
    }

    @PutMapping("/internal/reservations/{id}/finish") @Transactional @ResponseStatus(HttpStatus.NO_CONTENT)
    public void finish(@PathVariable UUID id, @RequestHeader("X-Service-Key") String secret,
                       @RequestParam String driver) {
        Security.checkInternal(key,secret);
        lock(id,driver).finish();
    }
    private Booking lock(UUID id,String driver) {
        return bookings.findByIdAndDriver(id,driver).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND,"Reservation not found"));
    }
}
