package dk.via.unihome.applicationtier.chat;

import dk.via.unihome.applicationtier.chat.ChatDtos.MessageSentEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class ChatEventPublisher {
  private static final Logger LOG = LoggerFactory.getLogger(ChatEventPublisher.class);

  private final RabbitTemplate rabbit;
  private final FanoutExchange exchange;

  public ChatEventPublisher(RabbitTemplate rabbit, FanoutExchange chatExchange) {
    this.rabbit = rabbit;
    this.exchange = chatExchange;
  }

  public void publish(MessageSentEvent event) {
    try {
      // Fanout ignores the routing key: every bound queue (one per Blazor server) gets a copy.
      rabbit.convertAndSend(exchange.getName(), "", event);
      LOG.info("Published MessageSent [{}] for lease [{}]", event.messageId(), event.leaseId());
    } catch (AmqpException e) {
      // The message is already stored; only the live notification is lost (clients re-sync).
      LOG.warn("Could not publish MessageSent [{}]: {}", event.messageId(), e.getMessage());
    }
  }
}
