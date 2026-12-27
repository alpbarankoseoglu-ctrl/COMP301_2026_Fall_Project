package edu.ev.billing;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.ev.common.Contracts.ChargingSessionCompleted;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class BillingTest {
    final ChargingSessionCompleted event=new ChargingSessionCompleted(UUID.randomUUID(),UUID.randomUUID(),
        "driver","Pier",new BigDecimal("1.005"),new BigDecimal("9.00"),Instant.EPOCH);
    @Test void roundsOnlyFinalAmount() { assertEquals(new BigDecimal("9.05"),new Bill(event).amount); }
    @Test void repeatedMessageCreatesOneBill() throws Exception {
        var repo=mock(Bills.class);
        when(repo.existsById(event.sessionId())).thenReturn(false,true);
        var mapper=new ObjectMapper().findAndRegisterModules();
        var consumer=new Billing(repo,mapper);
        var message=new Message(mapper.writeValueAsBytes(event));
        consumer.receive(message); consumer.receive(message);
        verify(repo,times(1)).saveAndFlush(any(Bill.class));
    }
}
