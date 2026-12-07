package dk.via.unihome.applicationtier.config;

import dk.via.unihome.generated.ChatServiceGrpc;
import dk.via.unihome.generated.LeaseServiceGrpc;
import dk.via.unihome.generated.ListingServiceGrpc;
import dk.via.unihome.generated.NotificationServiceGrpc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.grpc.client.GrpcChannelFactory;

@Configuration
public class GrpcClientConfig {

  // Creates a stub connected to the channel named "datatier" (see application.properties).
  // The stub is the object we call methods on - it sends them to the data tier.
  @Bean
  public ListingServiceGrpc.ListingServiceBlockingStub listingStub(GrpcChannelFactory channels) {
    return ListingServiceGrpc.newBlockingStub(channels.createChannel("datatier"));
  }

  @Bean
  public ChatServiceGrpc.ChatServiceBlockingStub chatStub(GrpcChannelFactory channels) {
    return ChatServiceGrpc.newBlockingStub(channels.createChannel("datatier"));
  }

  @Bean
  public LeaseServiceGrpc.LeaseServiceBlockingStub leaseStub(GrpcChannelFactory channels) {
    return LeaseServiceGrpc.newBlockingStub(channels.createChannel("datatier"));
  }

  @Bean
  public NotificationServiceGrpc.NotificationServiceBlockingStub notificationStub(GrpcChannelFactory channels) {
    return NotificationServiceGrpc.newBlockingStub(channels.createChannel("datatier"));
  }
}
