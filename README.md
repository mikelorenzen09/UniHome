# UniHome ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€¦Ã¢â‚¬Å“ SEP3 3-Tier Architecture

Blazor Server (presentation) ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬ÃƒÂ¢Ã¢â‚¬Å¾Ã‚Â¢ REST ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬ÃƒÂ¢Ã¢â‚¬Å¾Ã‚Â¢ Spring Boot (application tier) ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬ÃƒÂ¢Ã¢â‚¬Å¾Ã‚Â¢ gRPC ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬ÃƒÂ¢Ã¢â‚¬Å¾Ã‚Â¢ Spring Boot (data tier) ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬ÃƒÂ¢Ã¢â‚¬Å¾Ã‚Â¢ PostgreSQL

The proof of concept covers one use case end to end: **listings** (create, list all, get by id), stored permanently in PostgreSQL.

## Folder structure

| Folder | What | Run from |
| --- | --- | --- |
| `Presentation-tier/` | Blazor Server app: listings page, calls the REST API | Rider / Visual Studio |
| `application-tier/` | Spring Boot: REST controller, application service, gRPC client | IntelliJ |
| `data-tier/` | Spring Boot: gRPC server, service, JPA repository | IntelliJ |
| `database/` | `create-database.sql` (the `listing` table + sample data) | PostgreSQL (`psql`) |

## Ports and settings (do not change without telling the group)

| What | Value |
| --- | --- |
| Blazor Server | https://localhost:7236 (http://localhost:5283) |
| Application tier REST | http://localhost:8080 |
| Data tier gRPC | localhost:9090 |
| PostgreSQL | localhost:5432 |
| Database name | `uni_home` |
| Database user / password | `postgres` / agree on one password for the group |

The database settings live in `data-tier/src/main/resources/application.properties`. If your local password differs, don't commit it: override it in IntelliJ instead (Run configuration ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬ÃƒÂ¢Ã¢â‚¬Å¾Ã‚Â¢ Program arguments: `--spring.datasource.password=yourpassword`).

## Database setup (first time, and every time `create-database.sql` changes)

Open **SQL Shell (psql)** (or a terminal with `psql` on the PATH) and log in as `postgres`.

1. Create the database (first time only):
   ```sql
   CREATE DATABASE uni_home;
   ```
2. Run the script from the project folder:
   ```
   psql -U postgres -d uni_home -f database/create-database.sql
   ```
   Inside SQL Shell you can instead connect with `\c uni_home` and run `\i 'C:/path/to/UniHome/database/create-database.sql'` (use forward slashes).

The script is safe to run again: it only creates the table if it is missing and skips sample rows that already exist. Hibernate never creates or changes tables (`spring.jpa.hibernate.ddl-auto=none`), so the data tier fails on the first request if the script has not been run.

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
| `GET` | `/api/listings` | ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€¦Ã¢â‚¬Å“ | `200` + list of listings |
| `GET` | `/api/listings/{id}` | ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€¦Ã¢â‚¬Å“ | `200` + listing, or `404` if the id does not exist |
| `POST` | `/api/listings` | `{ "name": "...", "description": "..." }` | `201` + created listing, or `400` if name/description is missing |

A listing in JSON: `{ "id": "<uuid>", "name": "...", "description": "..." }` (camelCase).

### gRPC (data tier, called by the application tier)

Defined in `UniHome.proto`, service `ListingService`:

| RPC | Request | Response |
| --- | --- | --- |
| `CreateListing` | `CreateListingRequest { name, description }` | `Listing` |
| `GetListings` | `GetListingsRequest {}` | `GetListingsResponse { repeated Listing listings }` |
| `GetListing` | `GetListingRequest { id }` | `Listing`, or status `NOT_FOUND` |

Ids are UUID strings.

## Testing by hand

- **REST**: Postman against `http://localhost:8080/api/listings` (application tier and data tier must run).
- **gRPC**: BloomRPC or Postman (gRPC request) against `localhost:9090`, importing `data-tier/src/main/proto/UniHome.proto` (only the data tier must run).
- **Database**: `SELECT * FROM listing;` in `psql`.

Note: the data-tier tests (`ListingServiceTest`) use the real `uni_home` database, so each run adds a "Test room" and a "Test flat" row. Remove them before a demo with `DELETE FROM listing WHERE name IN ('Test room', 'Test flat');`.

## Rules

- The `.proto` file exists in both Spring Boot projects. Only the gRPC owner edits it, and every change goes into both copies in the same commit.
- Rebuild (Maven compile) both Spring Boot projects after changing the `.proto` file. Generated classes are not committed: both tiers put them in `src/main/java/dk/via/unihome/generated/` (git-ignored), like the course examples.
- One branch per person/feature, merge to `main` through a pull request. `main` must always run.
- Don't commit personal settings (passwords, Postman workspace files).

## Common errors

| Error | Usually means |
| --- | --- |
| Connection refused on 9090 / `UNAVAILABLE` | Data tier is not running, or wrong gRPC port |
| Connection refused on 8080 / Blazor shows "Cannot load listings" | Application tier is not running |
| REST returns `500` | Usually the data tier is down: check the application tier console |
| Password authentication failed | Database user/password differs from your local PostgreSQL |
| `relation "listing" does not exist` | `database/create-database.sql` has not been run on `uni_home` |
| `database "uni_home" does not exist` | Database not created yet (see Database setup) |
| Generated gRPC classes not found | Project not rebuilt after changing the `.proto` file |
| A deleted class still runs (e.g. an old test console) | Stale build output: Build ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬ÃƒÂ¢Ã¢â‚¬Å¾Ã‚Â¢ Rebuild Project (or `mvnw clean package`) |
| Fields arrive empty in Blazor | JSON field names do not match (use camelCase) |

## EER account database setup

The current listing proof of concept still uses `public.listing`. The account
schema is separate and does not replace it. On a fresh development database, run:

```powershell
psql -U postgres -d uni_home -v ON_ERROR_STOP=1 -f database/create-database.sql
psql -U postgres -d uni_home -v ON_ERROR_STOP=1 -f database/unihome-eer.sql
psql -U postgres -d uni_home -v ON_ERROR_STOP=1 -f database/account-constraints.sql
```

`unihome-eer.sql` creates the schema once and deliberately stops if it already
exists. Do not rerun it over an existing schema. If it is already installed, run
`add-password-column.sql` followed by `account-constraints.sql`. The password
migration preserves the old column and copies its values to the new column.
It is only for this plaintext prototype, not a database containing real hashes.

```powershell
psql -U postgres -d uni_home -v ON_ERROR_STOP=1 -f database/add-password-column.sql
psql -U postgres -d uni_home -v ON_ERROR_STOP=1 -f database/account-constraints.sql
``` That script rejects role changes and adds a
case-insensitive email index. If an existing database contains emails that differ
only by case, resolve the duplicate accounts before adding the index. The example
accounts contain placeholder passwords and cannot be used to sign in.

## Local registration and login

Register using an email, name, password, and one role. The role cannot be
changed later. After registering, sign in from the Login page. Logout is manual.
The browser remembers a signed-in user, but clearing browser data, a browser
cookie lifetime limit, or changes to the app's encryption keys may require login again.

**Local prototype only:** At the team's request, passwords are stored as plain
text in the `password` column and compared directly. Anyone with database
access can read them. Do not use real or reused passwords, expose this setup on a
network, or deploy it. Password hashing and protected backend authorization must
be added before shared or public use. The create-listing page is landlord-only, but the existing
listing creation API is not yet protected. The example placeholder accounts cannot sign in.
