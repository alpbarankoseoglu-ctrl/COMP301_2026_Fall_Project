package edu.ev.charging;

import edu.ev.common.*;
import edu.ev.common.Contracts.Claim;
import jakarta.persistence.LockModeType;
import java.security.Principal;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.jpa.repository.*;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

interface SessionStore extends JpaRepository<Session, UUID> {
    Optional<Session> findByReservationIdAndDriver(UUID reservation, String driver);
    List<Session> findByDriverOrderByStartedAtDesc(String driver);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Session> findByIdAndDriver(UUID id, String driver);
    @Query("select s from Session s where s.endedAt is not null and (s.released=false or s.published=false)")
    List<Session> pending();
}

@Component
class ReservationClient {
    private final RestClient client;
    ReservationClient(@Value("${RESERVATION_URL:http://localhost:8082}") String origin,
                      @Value("${app.internal}") String key) {
        client=Remote.client(origin,key);
    }
    Claim claim(UUID id,String driver) {
        return Remote.repeatable(() -> client.put()
            .uri("/internal/reservations/{id}/claim?driver={driver}",id,driver)
            .retrieve().body(Claim.class));
    }
    void release(Session s) {
        Remote.repeatable(() -> client.put()
            .uri("/internal/reservations/{id}/finish?driver={driver}",s.reservationId,s.driver)
            .retrieve().toBodilessEntity());
    }
}

@RestController @RequestMapping("/api/sessions")
public class Sessions {
    private final SessionStore store;
    private final ReservationClient reservations;
    Sessions(SessionStore store, ReservationClient reservations) {
        this.store=store; this.reservations=reservations;
    }
    @GetMapping
    public List<Session> mine(Principal p) { return store.findByDriverOrderByStartedAtDesc(p.getName()); }

    @PostMapping("/{reservationId}/start")
    public ResponseEntity<Session> start(@PathVariable UUID reservationId, Principal p) {
        var existing=store.findByReservationIdAndDriver(reservationId,p.getName());
        if (existing.isPresent()) return ResponseEntity.ok(existing.get());
        var claim=reservations.claim(reservationId,p.getName());
        return ResponseEntity.status(201).body(store.saveAndFlush(new Session(claim,Instant.now())));
    }

    @PutMapping("/{id}/stop") @Transactional
    public Session stop(@PathVariable UUID id, Principal p) {
        var s=store.findByIdAndDriver(id,p.getName()).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND,"Session not found"));
        s.stop(Instant.now());
        return s;
    }
}
