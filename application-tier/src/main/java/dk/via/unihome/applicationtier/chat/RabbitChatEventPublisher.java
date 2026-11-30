package dk.via.unihome.applicationtier.chat;

import dk.via.unihome.applicationtier.chat.ChatDtos.MessageSentEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

// ChatEventPublisher over RabbitMQ: one fanout exchange, one queue per Blazor server.
@Component
public class RabbitChatEventPublisher implements ChatEventPublisher {
  private static final Logger LOG = LoggerFactory.getLogger(RabbitChatEventPublisher.class);

  private final RabbitTemplate rabbit;
  private final FanoutExchange exchange;

  public RabbitChatEventPublisher(RabbitTemplate rabbit, FanoutExchange chatExchange) {
    this.rabbit = rabbit;
    this.exchange = chatExchange;
  }

  @Override
  public void messageSent(MessageSentEvent event) {
    try {
      // Fanout ignores the routing key: every bound queue gets a copy.
      rabbit.convertAndSend(exchange.getName(), "", event);
      LOG.info("Published MessageSent [{}] for lease [{}]", event.messageId(), event.leaseId());
    } catch (AmqpException e) {
      LOG.warn("Could not publish MessageSent [{}]: {}", event.messageId(), e.getMessage());
    }
  }
}
