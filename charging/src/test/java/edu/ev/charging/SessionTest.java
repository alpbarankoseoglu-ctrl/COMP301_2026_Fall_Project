package edu.ev.charging;

import edu.ev.common.Contracts.Claim;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SessionTest {
    final Session s=new Session(new Claim(UUID.randomUUID(),"driver",1,"Pier",150,BigDecimal.TEN),Instant.EPOCH);
    @Test void duplicateStopPreservesEnergyAndTime() {
        s.stop(Instant.ofEpochSecond(2));
        s.stop(Instant.ofEpochSecond(20));
        assertEquals(new BigDecimal("5.000"),s.kwh);
        assertEquals(2,s.seconds);
    }
    @Test void simulationCapsEnergy() {
        s.stop(Instant.ofEpochSecond(3600));
        assertEquals(new BigDecimal("60.000"),s.kwh);
    }
    @Test void repeatStartDoesNotClaimTwice() {
        var store=mock(SessionStore.class);
        var client=mock(ReservationClient.class);
        when(store.findByReservationIdAndDriver(s.reservationId,s.driver)).thenReturn(Optional.of(s));
        assertSame(s,new Sessions(store,client).start(s.reservationId,()->s.driver).getBody());
        verifyNoInteractions(client);
    }
}
