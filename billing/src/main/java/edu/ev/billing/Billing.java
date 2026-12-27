package edu.ev.billing;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.ev.common.Contracts;
import java.io.IOException;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.web.bind.annotation.*;

interface Bills extends JpaRepository<Bill,UUID> {
    List<Bill> findByDriverOrderByEndedAtDesc(String driver);
}

@RestController
public class Billing {
    private final Bills bills;
    private final ObjectMapper mapper;
    Billing(Bills bills, ObjectMapper mapper) { this.bills=bills; this.mapper=mapper; }

    @Bean Queue completed() {
        return QueueBuilder.durable(Contracts.QUEUE).deadLetterExchange("")
            .deadLetterRoutingKey(Contracts.FAILED).build();
    }
    @Bean Queue failed() { return QueueBuilder.durable(Contracts.FAILED).build(); }

    @RabbitListener(queues=Contracts.QUEUE)
    public void receive(Message message) throws IOException {
        var event=mapper.readValue(message.getBody(), Contracts.ChargingSessionCompleted.class);
        if (!bills.existsById(event.sessionId())) bills.saveAndFlush(new Bill(event));
    }

    @GetMapping("/api/bills")
    public List<Bill> mine(Principal p) { return bills.findByDriverOrderByEndedAtDesc(p.getName()); }
}
