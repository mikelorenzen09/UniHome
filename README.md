# SEP3 Project – 3-Tier Architecture

Blazor Server (presentation) → REST → Spring Boot (application tier) → gRPC → Spring Boot (data tier) → PostgreSQL

## Folder structure

| Folder | What | Run from |
| --- | --- | --- |
| `presentation-tier/` | Blazor Server app | Rider / Visual Studio |
| `application-tier/` | Spring Boot: REST controller, application service, gRPC client | IntelliJ |
| `data-tier/` | Spring Boot: gRPC server, service, repository | IntelliJ |
| `database/` | `create-database.sql` (tables + test data) | pgAdmin |

## Ports and settings (do not change without telling the group)

| What | Value |
| --- | --- |
| Blazor Server | https://localhost:7236 (http://localhost:5283) |
| Application tier REST | http://localhost:8080 |
| Data tier gRPC | localhost:9090 |
| PostgreSQL | localhost:5432 |
| Database name | unihome |
| Database user / password | postgres / agree on one password for the group |

## How to run (in this order)

1. **PostgreSQL**: make sure it is running. First time only: run `database/create-database.sql` in pgAdmin.
2. **Data tier**: open `data-tier/` in IntelliJ and run the main application class.
3. **Application tier**: open `application-tier/` in IntelliJ and run the main application class.
4. **Presentation**: open `presentation-tier/` in Rider and run it, then open the Blazor URL in the browser.

## Rules

- The `.proto` file exists in both Spring Boot projects. Only the gRPC owner edits it, and every change goes into both copies in the same commit.
- Rebuild (Maven compile) after changing the `.proto` file.
- One branch per person/feature, merge to `main` through a pull request. `main` must always run.

## Common errors

| Error | Usually means |
| --- | --- |
| Connection refused on 9090 | Data tier is not running, or wrong gRPC port |
| Connection refused on 8080 | Application tier is not running |
| Password authentication failed | Database user/password differs from the table above |
| Generated gRPC classes not found | Project not rebuilt after changing the `.proto` file |
| Fields arrive empty in Blazor | JSON field names do not match (use camelCase) |
