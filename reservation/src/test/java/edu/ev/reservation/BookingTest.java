package edu.ev.reservation;

import edu.ev.common.Contracts.Point;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookingTest {
    final Booking booking=new Booking("driver",new Point(5,"Pier","Moda","Dock","CCS2",100,BigDecimal.TEN,true));
    @Test void claimIsRepeatableAndChargingCannotBeCancelled() {
        assertEquals(booking.claim(),booking.claim());
        assertThrows(ResponseStatusException.class,booking::cancel);
        booking.finish(); booking.finish();
        assertNull(booking.occupiedPoint);
        assertThrows(ResponseStatusException.class,booking::claim);
    }
    @Test void cancellationFreesPoint() {
        booking.cancel(); booking.cancel();
        assertNull(booking.occupiedPoint);
        assertThrows(ResponseStatusException.class,booking::claim);
    }
    @Test void ownershipIsCheckedBeforeCancel() {
        var store=mock(Bookings.class);
        var api=new Reservations(store,"http://localhost","unused");
        assertThrows(ResponseStatusException.class,()->api.cancel(booking.id,()->"other"));
        verify(store).findByIdAndDriver(booking.id,"other");
    }
}
