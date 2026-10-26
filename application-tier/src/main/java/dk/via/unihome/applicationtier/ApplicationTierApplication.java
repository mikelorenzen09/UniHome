package dk.via.unihome.applicationtier;

import dk.via.unihome.grpc.ListingServiceGrpc;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.grpc.client.ImportGrpcClients;

@SpringBootApplication
@ImportGrpcClients(
        target = "datatier",
        types = ListingServiceGrpc.ListingServiceBlockingStub.class
)
public class ApplicationTierApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApplicationTierApplication.class, args);
    }
}