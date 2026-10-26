package dk.via.unihome.applicationtier.client;

import dk.via.unihome.grpc.Listing;
import io.grpc.StatusRuntimeException;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.Scanner;

// TEMPORARY test menu: calls the data tier through ListingClient. Delete before merging to main.
@Component
public class ListingConsole implements CommandLineRunner {

  private final ListingClient client;

  public ListingConsole(ListingClient client) {
    this.client = client;
  }

  @Override
  public void run(String... args) {
    Scanner in = new Scanner(System.in);
    while (true) {
      System.out.println();
      System.out.println("1) Add listing   2) Get all listings   3) Get listing by id   0) Quit");
      System.out.print("> ");
      String choice = in.nextLine().trim();

      try {
        switch (choice) {
          case "1" -> {
            System.out.print("Name: ");
            String name = in.nextLine();
            System.out.print("Description: ");
            String description = in.nextLine();
            Listing added = client.createListing(name, description);
            System.out.println("Added: " + format(added));
          }
          case "2" -> {
            var listings = client.getListings();
            System.out.println(listings.size() + " listing(s):");
            for (Listing listing : listings) {
              System.out.println("  " + format(listing));
            }
          }
          case "3" -> {
            System.out.print("Id: ");
            Listing found = client.getListing(in.nextLine().trim());
            System.out.println("Found: " + format(found));
          }
          case "0" -> {
            System.out.println("Bye");
            return;
          }
          default -> System.out.println("Unknown choice");
        }
      } catch (StatusRuntimeException e) {
        // NOT_FOUND from the data tier, or UNAVAILABLE if the data tier isn't running
        System.out.println("gRPC error: " + e.getStatus());
      }
    }
  }

  private static String format(Listing listing) {
    return "id=" + listing.getId() + ", name=" + listing.getName() + ", description=" + listing.getDescription();
  }
}
