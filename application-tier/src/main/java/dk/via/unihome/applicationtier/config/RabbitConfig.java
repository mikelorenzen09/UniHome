package dk.via.unihome.applicationtier.config;

import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

  // Declared on the broker automatically the first time we connect.
  @Bean
  public FanoutExchange chatExchange(@Value("${unihome.chat.exchange}") String name) {
    return new FanoutExchange(name, true, false);
  }

  // Sends events as JSON so the C# subscriber can read them.
  @Bean
  public MessageConverter jsonMessageConverter() {
    return new JacksonJsonMessageConverter();
  }
}
