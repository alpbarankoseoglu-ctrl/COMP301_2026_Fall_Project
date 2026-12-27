package edu.ev.charging;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.ev.common.Contracts;
import java.util.concurrent.TimeUnit;
import org.slf4j.*;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
public class Delivery {
    private static final Logger log=LoggerFactory.getLogger(Delivery.class);
    private final SessionStore store;
    private final RabbitTemplate rabbit;
    private final ReservationClient reservations;
    private final ObjectMapper mapper;
    Delivery(SessionStore store, RabbitTemplate rabbit, ReservationClient reservations, ObjectMapper mapper) {
        this.store=store; this.rabbit=rabbit; this.reservations=reservations; this.mapper=mapper;
    }

    @Bean Queue completed() {
        return QueueBuilder.durable(Contracts.QUEUE).deadLetterExchange("")
            .deadLetterRoutingKey(Contracts.FAILED).build();
    }
    @Bean Queue failed() { return QueueBuilder.durable(Contracts.FAILED).build(); }

    // A stopped session doubles as a durable outbox row. Replays are safe on both receivers.
    @Scheduled(fixedDelayString="${delivery.delay:2000}")
    public void deliver() {
        for (Session s:store.pending()) {
            if (!s.released) {
                try {
                    reservations.release(s);
                    s.released=true;
                } catch (RuntimeException e) { log.warn("Release pending for {}",s.id); }
            }
            if (!s.published) {
                try {
                    var receipt=new CorrelationData();
                    var message=MessageBuilder.withBody(mapper.writeValueAsBytes(s.event()))
                        .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                        .setDeliveryMode(MessageDeliveryMode.PERSISTENT).setMessageId(s.id.toString()).build();
                    rabbit.send("", Contracts.QUEUE, message,receipt);
                    s.published=receipt.getFuture().get(3,TimeUnit.SECONDS).isAck() && receipt.getReturned()==null;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); return;
                } catch (Exception e) { log.warn("Publishing pending for {}",s.id); }
            }
            store.save(s);
        }
    }
}
