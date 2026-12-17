package dk.via.unihome.applicationtier.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * Sends the "notifications created" event to the same fanout exchange as the chat, with the
 * message type set to NotificationsCreated. A failure is logged, never thrown.
 */
@Component
public class RabbitNotificationEventPublisher implements NotificationEventPublisher {
    public static final String TYPE = "NotificationsCreated";
    private static final Logger LOG = LoggerFactory.getLogger(RabbitNotificationEventPublisher.class);

    private final RabbitTemplate rabbit;
    private final FanoutExchange exchange;

    public RabbitNotificationEventPublisher(RabbitTemplate rabbit, FanoutExchange chatExchange) {
        this.rabbit = rabbit;
        this.exchange = chatExchange;
    }

    @Override
    public void notificationsCreated(NotificationsCreatedEvent event) {
        try {
            rabbit.convertAndSend(exchange.getName(), "", event, message -> {
                message.getMessageProperties().setType(TYPE);
                return message;
            });
            LOG.info("Published NotificationsCreated for listing [{}] to {} tenant(s)",
                    event.listingId(), event.tenantIds().size());
        } catch (AmqpException e) {
            LOG.warn("Could not publish NotificationsCreated for listing [{}]: {}", event.listingId(), e.getMessage());
        }
    }
}
