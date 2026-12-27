package edu.ev.common;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class RemoteTest {
    @Test void unavailableServiceFailsAfterTwoAttempts() {
        var count=new AtomicInteger();
        var error=assertThrows(ResponseStatusException.class,()->Remote.repeatable(()->{
            count.incrementAndGet(); throw new ResourceAccessException("offline");
        }));
        assertEquals(503,error.getStatusCode().value());
        assertEquals(2,count.get());
    }
}
