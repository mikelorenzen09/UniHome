package dk.via.unihome.applicationtier.notification;

import dk.via.unihome.applicationtier.notification.NotificationEventPublisher.NotificationsCreatedEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.net.ConnectException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class RabbitNotificationEventPublisherTest {

  private static final NotificationsCreatedEvent EVENT = new NotificationsCreatedEvent(5, List.of(2, 4));

  private final RabbitTemplate rabbit = mock(RabbitTemplate.class);
  private final NotificationEventPublisher publisher =
      new RabbitNotificationEventPublisher(rabbit, new FanoutExchange("unihome.chat.events"));

  @Test
  void eventIsSentWithItsMessageType() {
    publisher.notificationsCreated(EVENT);

    var postProcessor = ArgumentCaptor.forClass(MessagePostProcessor.class);
    verify(rabbit).convertAndSend(eq("unihome.chat.events"), eq(""), eq(EVENT), postProcessor.capture());
    var message = postProcessor.getValue().postProcessMessage(new Message(new byte[0], new MessageProperties()));
    assertEquals("NotificationsCreated", message.getMessageProperties().getType());
  }

  @Test
  void brokerDownIsNotAnError() {
    doThrow(new AmqpConnectException(new ConnectException("refused")))
        .when(rabbit).convertAndSend(any(String.class), any(String.class), any(Object.class),
            any(MessagePostProcessor.class));

    assertDoesNotThrow(() -> publisher.notificationsCreated(EVENT));
  }
}
