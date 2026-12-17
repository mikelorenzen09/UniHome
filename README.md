# UniHome - SEP3 3-Tier Architecture

Blazor Server (presentation) -> REST -> Spring Boot (application tier) -> gRPC -> Spring Boot (data tier) -> PostgreSQL

The proof of concept covers one use case end to end: **listings** (create, list all, and get by ID), stored permanently in PostgreSQL.

## Folder structure

| Folder | What | Run from |
| --- | --- | --- |
| `Presentation-tier/` | Blazor Server app: listings page, calls the REST API | Rider / Visual Studio |
| `application-tier/` | Spring Boot: REST controller, application service, gRPC client | IntelliJ |
| `data-tier/` | Spring Boot: gRPC server, service, JPA repository | IntelliJ |
| `database/` | `unihome-eer.sql` (database setup and examples), `demo-data.sql` (demo listings), `demo-photos/` (their photos) | PostgreSQL (`psql`) |

## Ports and settings

| What | Value |
| --- | --- |
| Blazor Server | https://localhost:7236 (http://localhost:5283) |
| Application tier REST | http://localhost:8080 |
| Data tier gRPC | localhost:9090 |
| PostgreSQL | localhost:5432 |
| Database / schema | `postgres` (the default database) / `unihome_eer` |
| Database user / password | `postgres` / your own local password, from the `DB_PASSWORD` environment variable |

The database settings live in `data-tier/src/main/resources/application.properties`. The password is never committed: set `DB_PASSWORD` to your local PostgreSQL password in IntelliJ (Run configuration of `DataTierApplication` > Environment variables: `DB_PASSWORD=yourpassword`, and the same for the data-tier tests). Without it, `postgres` is used.

## Database setup

Run both from the project directory:

```powershell
psql -U postgres -d postgres -v ON_ERROR_STOP=1 -f database/unihome-eer.sql
```

Creates or updates the `unihome_eer` schema and its tables in the default `postgres` database.
It can be rerun after every schema change and keeps your data.
If the data tier stops with `Schema validation: missing column` (or `missing table`), your database is older than the code: run this script again.
Example logins: `landlord@example.test` / `landlord1234` and `tenant@example.test` / `tenant1234`.

```powershell
psql -U postgres -d postgres -v ON_ERROR_STOP=1 -f database/demo-data.sql
```

Replaces all listing data with the same 24 demo listings for the whole team.
Accounts are kept, but your own listings, leases, chats and saved listings are deleted.
All demo listings also get photos (84 in all), from `database/demo-photos` (one folder per listing). `demo-data.sql` reads them from there, so run it from the project directory. They are saved the same way as adding photos in the app: unchanged, JPEG, at most 2 MB each, the first photo of each listing as its main photo and at most 10 others. Which photo belongs to which listing is listed at the end of `demo-data.sql`. To change the photos, change that folder and that list together.

## How to run (in this order)

1. **PostgreSQL**: make sure the service is running and the database is set up (see above).
2. **Data tier**: open `data-tier/` in IntelliJ and run `DataTierApplication`. Wait for `gRPC Server started ... port: 9090`.
3. **Application tier**: open `application-tier/` in IntelliJ and run `ApplicationTierApplication`. Wait for `Tomcat started on port 8080`.
4. **Presentation**: open `Presentation-tier/` in Rider, run the `http` or `https` profile, and open **Listings** in the menu.

Each tier needs the one below it, so start them bottom-up.

## API

### REST (application tier, called by Blazor)

| Method | URL | Body | Response |
| --- | --- | --- | --- |
| `GET` | `/api/listings` | - | `200` + list of published listings |
| `GET` | `/api/listings/page?page=1&size=12&city=aarhus&maxPrice=5000&moveIn=2027-02-01` | - | `200` + one page of published listings, newest first: `{ listings, page, pageSize, totalCount, totalPages }`. Pages start at 1; out-of-range values are adjusted (page >= 1, size 1-50). `city` is optional: only listings whose city contains it, ignoring letter case (`aarhus` finds "Aarhus C"). `maxPrice` (DKK, monthly rent + utilities) and `moveIn` (a day the home must be free to live in) are optional too: one apartment type must match both and still have a free apartment; `400` if the date is invalid |
| `GET` | `/api/listings/cities` | - | `200` + the cities that have published listings, sorted, each once (for search suggestions) |
| `GET` | `/api/listings/{id}` | - | `200` + listing, or `404` if the ID does not exist |
| `POST` | `/api/listings` | create-listing JSON (below) | `201` + created listing; `400` + every field to correct; `403` if the account is not a landlord; `503` if the save could not be confirmed |
| `GET` | `/api/saved-listings` | - | `200` + the tenant's saved published listings, newest save first; `403` if the account is not a tenant |
| `PUT` | `/api/saved-listings/{listingId}` | - | `204` (also when already saved); `403` if the account is not a tenant; `404` if the listing does not exist |
| `DELETE` | `/api/saved-listings/{listingId}` | - | `204` (also when not saved) |
| `GET` | `/api/my-listings` | - | `200` + the landlord's published listings, newest first; `403` if the account is not a landlord |
| `PUT` | `/api/my-listings/{listingId}` | create-listing JSON, with the `id` of each unit and period to keep | `200` + changed listing; `400` + every field to correct; `403` if not a landlord; `404` if the listing is deleted or another landlord's; `503` if the save could not be confirmed |
| `DELETE` | `/api/my-listings/{listingId}` | - | `204`; `403` if not a landlord; `404` if the listing is deleted or another landlord's; `503` if the deletion could not be confirmed |
| `GET` | `/api/my-listings/rented-apartments` | - | `200` + `[{ periodId, apartmentNumber, tenantName }]`: who rents what in the landlord's listings (leases that haven't ended); `403` if the account is not a landlord |
| `GET` | `/api/my-leases` | - | `200` + the tenant's leases (with `monthlyTotal` = rent + fixed utilities) |
| `GET` | `/api/my-leases/{leaseId}/payments` | - | `200` + `{ payments, nextPayment }`: paid months, and the next month to pay (`null` when all are paid). Each payment has `rent`, `utilities`, `deposit`, `total` and `status` `PAID`, `OVERDUE`, `DUE` or `NOT_DUE_YET`; `404` if the lease is not the tenant's |
| `POST` | `/api/my-leases/{leaseId}/payments` | `{ "confirmed": true }` | `201` + the paid month; `400` if not confirmed; `404` if the lease is not the tenant's; `409` + message if all months are paid, the month is already paid, or it is more than one month before its due date |
| `GET` | `/api/notifications` | - | `200` + the user's system notifications, newest first: `[{ id, listingId, content, createdAt, read }]` |
| `GET` | `/api/notifications/unread-count` | - | `200` + `{ count }` |
| `PUT` | `/api/notifications/read` | - | `204`; marks all of the user's notifications as read |

Creating a listing, adding images, and the saved-listings and my-listings endpoints identify the caller by the `X-User-Id` header, which Blazor sets from the login cookie (same as the chat API). A request without it gets `400`.
Editing a listing (`PUT /api/my-listings/{listingId}`) cannot change its `type`. A unit or period with an `id` is changed, one without an `id` is added, and any left out is deleted. Existing periods may have started already; new ones must start today or later. A listing that is rented cannot be edited or deleted. Deleting a listing removes it from the database, with its ended leases, their chats and invoices, and its saves.

A listing's `status` is `AVAILABLE` until nothing in it is free to rent, then `RENTED`. A rented listing disappears from Browse homes, but its landlord and tenants can still open it. Editing it after its leases have ended makes it `AVAILABLE` again. (`WITHDRAWN` is only used by listings that were deleted before deletes were real.)

FR06 create-listing JSON (camelCase, amounts in DKK, dates `YYYY-MM-DD`, end date exclusive). There is no landlord id in the JSON: the landlord is the signed-in user from the `X-User-Id` header:

```json
{ "type": "BUILDING", "title": "...", "description": "...",
  "street": "...", "postalCode": "8700", "city": "Horsens", "country": "Denmark",
  "universityName": "VIA University College", "universityDistanceKm": 2.5,
  "units": [ { "name": "2-room apartment", "sizeM2": 45, "furnished": true, "numberOfRooms": 2,
               "monthlyRent": 6500, "fixedUtilities": 450, "deposit": 13000,
               "quantity": 3, "apartmentNumbers": ["1", "2", "3"],
               "periods": [ { "startDate": "2027-01-01", "endDate": "2027-12-31" } ] } ] }
```

A unit is one **apartment type**: `quantity` identical apartments (rented whole) that share the details and rental periods, told apart by `apartmentNumbers`. A standalone `APARTMENT` is one unit with quantity 1 and at most one (optional) number; a `BUILDING` has one or more apartment types.

Rules (application tier): `APARTMENT` has exactly one unit, `BUILDING` at least one; number of rooms 1-100; for a building, `quantity` 1-100 and exactly that many apartment numbers, each 1-20 characters without commas and unique in the building; rent > 0, utilities and deposit >= 0 (max 2 decimals); each unit needs at least one period, starting today or later, ending after its start, not overlapping; Danish postal code (1000-9999) and country Denmark; the nearest university (`universityName`, 1-255 characters, written by the landlord) and the distance to it (`universityDistanceKm`, 0.1-100 km, at most 1 decimal), required when creating and when editing. A `400` body looks like `{ "message": "...", "errors": [ { "field": "units[0].apartmentNumbers", "message": "..." } ] }`. Responses add `monthlyTotal` (rent + fixed utilities, per apartment) per unit.

### gRPC (data tier, called by the application tier)

Defined in `UniHome.proto`, service `ListingService`:

| RPC | Request | Response |
| --- | --- | --- |
| `CreateListing` | `CreateListingRequest { landlord_id, Listing listing }` | `Listing`, or `PERMISSION_DENIED` if the account is not a landlord |
| `GetListings` | `GetListingsRequest {}` | `GetListingsResponse { repeated Listing listings }` |
| `GetListing` | `GetListingRequest { id }` | `Listing`, or status `NOT_FOUND` |
| `SaveListing` | `SavedListingRequest { tenant_id, listing_id }` | `SavedListingResponse {}`, `PERMISSION_DENIED` if not a tenant, or `NOT_FOUND` |
| `UnsaveListing` | `SavedListingRequest { tenant_id, listing_id }` | `SavedListingResponse {}` |
| `GetSavedListings` | `GetSavedListingsRequest { tenant_id }` | `GetListingsResponse`, or `PERMISSION_DENIED` if not a tenant |
| `UpdateListing` | `UpdateListingRequest { landlord_id, Listing listing }` (`listing.id` = listing to change) | `UpdateListingResponse { Listing listing, repeated int32 notified_tenant_ids }` (the tenants told that a rented listing is available again); `PERMISSION_DENIED` if not a landlord; `NOT_FOUND` if withdrawn or another landlord's; `INVALID_ARGUMENT` if the type changes or a unit/period id isn't part of the listing |
| `DeleteListing` | `DeleteListingRequest { landlord_id, listing_id }` | `DeleteListingResponse {}` (the listing, its images, saves, notifications and announcements are deleted); `PERMISSION_DENIED` or `NOT_FOUND` as above |
| `GetLandlordListings` | `GetLandlordListingsRequest { landlord_id }` | `GetListingsResponse` (newest first), or `PERMISSION_DENIED` if not a landlord |
| `GetListingsPage` | `GetListingsPageRequest { page, page_size, city, max_price_ore, move_in_date }` | `GetListingsPageResponse { repeated Listing listings, page, page_size, total_count, total_pages }`, or `INVALID_ARGUMENT` if page < 1, page size is not 1-100 or city is longer than 100 characters. `city` "" means all cities, `max_price_ore` 0 any price and `move_in_date` "" any date |
| `GetCities` | `GetCitiesRequest {}` | `GetCitiesResponse { repeated string cities }`: each city once (letter case merged), sorted |

A `Listing` also holds `university_name` and `university_distance_km` (`double`, one decimal; stored as `numeric(4,1)`, so a later distance filter can compare it in SQL). Listings created before these fields existed got `'VIA'` and `1.0` km. A `Listing` holds `repeated Unit units`, and each `Unit` holds `quantity`, `repeated string apartment_numbers` and `repeated RentalPeriod periods`, matching the `unihome_eer.listing`, `unit` and `rental_period` tables (`unit.apartment_numbers` stores the numbers as `'1, 2, 3'`). IDs are integers, amounts are whole øre (`int64`, 3500.00 DKK = 350000), dates are `"YYYY-MM-DD"` strings. The data tier saves a listing with all its units and periods in one save call.

Service `LeaseService` (tenants and their payments, simulated):

| RPC | Request | Response |
| --- | --- | --- |
| `GetRentedApartments` | `GetRentedApartmentsRequest { landlord_id }` | `GetRentedApartmentsResponse { repeated RentedApartment apartments }` (leases that haven't ended, with `start_date` and `end_date`, by apartment number; after a cancellation one apartment can have the tenant moving out and the next one), or `PERMISSION_DENIED` if not a landlord |
| `GetLeasePayments` | `LeasePaymentsRequest { tenant_id, lease_id }` | `LeasePayments { repeated Invoice invoices, Invoice next_payment, next_payment_payable }`; `next_payment` is unset when every month is paid; `NOT_FOUND` if the lease is not the tenant's |
| `PayNextMonth` | `LeasePaymentsRequest { tenant_id, lease_id }` | the paid `Invoice`; `NOT_FOUND` as above; `FAILED_PRECONDITION` if all months are paid, the month is already paid, or it is more than one month before its due date |

Service `NotificationService` (`UniHome.proto`, FR17):

| RPC | Request | Response |
| --- | --- | --- |
| `GetNotifications` | `GetNotificationsRequest { tenant_id }` | `GetNotificationsResponse { repeated Notification notifications }`, newest first; each has `id, listing_id, content, created_at` (ISO-8601) and `read` |
| `GetUnreadNotificationCount` | `GetNotificationsRequest { tenant_id }` | `UnreadNotificationCount { count }` |
| `MarkNotificationsRead` | `GetNotificationsRequest { tenant_id }` | `MarkNotificationsReadResponse {}` |

When a rented listing becomes available again, every tenant who saved it gets a notification: when the landlord edits it after its leases have ended, or when a tenant cancels a lease and frees an apartment (`CancelLease` then returns `listing_id` and `notified_tenant_ids`). The application tier then publishes a `NotificationsCreated` event (`{ listingId, tenantIds }`, AMQP message type `NotificationsCreated`) on the chat exchange, and the chat widget shows it at once in its **System** row. Chat events have no message type.

Only paid months are stored as `invoice` rows. The next month starts where the last paid month ends (capped at the lease end), is due on its first day, and costs the full monthly rent + fixed utilities.

## Testing by hand

- **REST**: Postman against `http://localhost:8080/api/listings` (application tier and data tier must run).
- **gRPC**: BloomRPC or Postman (gRPC request) against `localhost:9090`, importing `data-tier/src/main/proto/UniHome.proto` (only the data tier must run).
- **Database**: `SELECT * FROM unihome_eer.listing;` in `psql`.

Note: the data-tier tests (`ListingServiceTest`) use the real database and the example accounts from `unihome-eer.sql`, so each run adds "Test apartment", "Test building" and "Test flat" listings for `landlord@example.test`. Run `database/demo-data.sql` again afterwards to get back to the demo listings.

## Rules

- The `.proto` file exists in both Spring Boot projects. Only the gRPC owner edits it, and every change goes into both copies in the same commit.
- Rebuild (Maven compile) both Spring Boot projects after changing the `.proto` file. Generated classes are not committed: both tiers put them in `src/main/java/dk/via/unihome/generated/` (git-ignored), like the course examples.
- One branch per person/feature, merge to `main` through a pull request. `main` must always run.
- Do not commit personal settings (passwords, Postman workspace files).

## Common errors

| Error | Usually means |
| --- | --- |
| Connection refused on 9090 / `UNAVAILABLE` | Data tier is not running, or wrong gRPC port |
| Connection refused on 8080 / Blazor shows "Cannot load listings" | Application tier is not running |
| REST returns `503` | The data tier is down or did not answer within 5 seconds: check the data tier console |
| REST returns `500` | An unexpected error: check the application tier console |
| Password authentication failed | `DB_PASSWORD` is not set, or differs from your local PostgreSQL password |
| `relation "listing" does not exist` (or `listing_image`) | `database/unihome-eer.sql` has not been run (again) on the `postgres` database |
| Generated gRPC classes not found | Project not rebuilt after changing the `.proto` file |
| `cannot find symbol` inside `src/main/java/dk/via/unihome/generated/` | A message was renamed or removed in the `.proto`, and its old generated class is still there (`mvnw clean` does not remove it). Delete the `generated` folder in that tier, then `mvnw clean compile` (a plain rebuild does not recreate the folder) |
| A deleted class still runs (e.g. an old test console) | Stale build output: Build > Rebuild Project (or `mvnw clean package`) |
| Fields arrive empty in Blazor | JSON field names do not match (use camelCase) |

## EER account database setup

The one setup script also creates the account tables and constraints. The example accounts use placeholder passwords and cannot be used to sign in. All listing data is in `unihome_eer.listing`; the old proof-of-concept table `public.listing` is no longer created or used.

## Local registration and login

Register using an email, name, password, and one role. The role cannot be changed later. After registering, sign in from the Login page. Logout is manual. The browser remembers a signed-in user, but clearing browser data, a browser cookie lifetime limit, or changes to the app's encryption keys may require login again.

**Local prototype only:** At the team's request, passwords are stored as plain text in the `password` column and compared directly. Anyone with database access can read them. Do not use real or reused passwords, expose this setup on a network, or deploy it. Password hashing and protected backend authorization must be added before shared or public use. The create-listing page is landlord-only, but the existing listing creation API is not yet protected. The example placeholder accounts cannot sign in.
