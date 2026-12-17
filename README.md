# UniHome

UniHome is a housing platform for international students in Denmark. Students can find and rent a room or apartment near their campus, and landlords can advertise and manage their properties in one place.

The project was made by Group 5 as the third semester project (SEP3) in Software Technology Engineering at VIA University College.

## What it does

**For students (tenants)**
- Browse homes and filter them by city, price and move-in date
- Save listings and get notified when a saved home becomes available again
- Rent an apartment for a rental period, with a simulated payment
- See their lease, contract and payments, and cancel with notice
- Chat with their landlord and read announcements from them

**For landlords**
- Create, edit and delete listings, from a single apartment to a whole building
- See which apartments are rented and by whom
- Chat with their tenants and post announcements

## How it is built

UniHome follows a three-tier architecture:

| Tier | Technology | Role |
| --- | --- | --- |
| Presentation | C# Blazor Server | The website the users see |
| Application | Java Spring Boot (REST) | The business rules and validation |
| Data | Java Spring Boot (gRPC) with JPA | Saving and reading data |
| Database | PostgreSQL | Stores accounts, listings, leases and messages |

The presentation tier talks to the application tier through a REST API, and the application tier talks to the data tier through gRPC. Chat messages and notifications are delivered in real time with RabbitMQ.

## Note

UniHome is a student prototype and is not meant for real use.
