package dk.via.unihome.applicationtier.chat;

import dk.via.unihome.applicationtier.chat.ChatDtos.MessageSentEvent;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.net.ConnectException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RabbitChatEventPublisherTest {

  private static final MessageSentEvent EVENT =
      new MessageSentEvent(9, 7, 2, 1, "Hello", "2026-12-09T10:00:00Z");

  private final RabbitTemplate rabbit = mock(RabbitTemplate.class);
  private final ChatEventPublisher publisher =
      new RabbitChatEventPublisher(rabbit, new FanoutExchange("unihome.chat.events"));

  @Test
  void sentMessageIsPublished() {
    publisher.messageSent(EVENT);

    verify(rabbit).convertAndSend("unihome.chat.events", "", EVENT);
  }

  @Test
  void brokerDownIsNotAnError() {
    doThrow(new AmqpConnectException(new ConnectException("refused")))
        .when(rabbit).convertAndSend(any(String.class), any(String.class), any(Object.class));

    assertDoesNotThrow(() -> publisher.messageSent(EVENT));
  }
}
