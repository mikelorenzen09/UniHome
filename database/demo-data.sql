-- Development only: replaces ALL listing data with the same demo listings for everyone on the team.
-- Accounts are kept. Deleted: listings, apartments, rental periods, leases, invoices, chat messages,
-- saved listings, notifications, announcements and images, also those of your own accounts.
-- Afterwards all 24 demo listings get their photos from the database/demo-photos folder in the repository (see the end).
-- Run after unihome-eer.sql, and again after running the data-tier tests (they add "Test ..." listings):
-- psql -U postgres -d postgres -v ON_ERROR_STOP=1 -f database/demo-data.sql
-- the file is UTF-8; without this, psql in a Windows terminal reads it as WIN1250 and breaks letters like ø
SET client_encoding = 'UTF8';
BEGIN;

DELETE FROM unihome_eer.message;
DELETE FROM unihome_eer.invoice;
DELETE FROM unihome_eer.notification;
DELETE FROM unihome_eer.saved_listing;
DELETE FROM unihome_eer.announcement;
DELETE FROM unihome_eer.lease;
DELETE FROM unihome_eer.rental_period;
DELETE FROM unihome_eer.unit;
DELETE FROM unihome_eer.listing_image;
DELETE FROM unihome_eer.listing;

INSERT INTO unihome_eer.account(email,password,first_name,last_name,role) VALUES
 ('landlord@example.test','landlord1234','Example','Landlord','LANDLORD'),
 ('tenant@example.test','tenant1234','Example','Tenant','TENANT')
ON CONFLICT (email) DO NOTHING;

UPDATE unihome_eer.account SET password = 'landlord1234' WHERE email = 'landlord@example.test' AND password = '!NO_LOGIN!';
UPDATE unihome_eer.account SET password = 'tenant1234' WHERE email = 'tenant@example.test' AND password = '!NO_LOGIN!';

INSERT INTO unihome_eer.listing(landlord_id,title,description,english_description,street,postal_code,city,listing_type,status,university_name,university_distance_km)
SELECT a.account_id, v.title, v.description, v.description, v.street, v.postal_code, v.city, v.listing_type, 'AVAILABLE', v.university, v.km
FROM unihome_eer.account a, (VALUES
 ('Student house by the harbour', 'Rooms in a renovated house by the harbour, with a shared kitchen, laundry and bike storage. Ten minutes on foot to campus.', 'Havnegade 12', '8700', 'Horsens', 'BUILDING', 'VIA University College', 0.9),
 ('Bright 2-room apartment near the centre', 'Furnished apartment on the second floor with a large living room and a separate bedroom. Shops and the bus station are around the corner.', 'Søndergade 30', '8700', 'Horsens', 'APARTMENT', 'VIA University College', 1.6),
 ('Cosy studio close to campus', 'Small studio with its own kitchenette and bathroom, perfect for one student. Internet is included in the utilities.', 'Banegårdsgade 8', '8700', 'Horsens', 'APARTMENT', 'VIA University College', 0.4),
 ('Room in a farmhouse outside town', 'Quiet room in an old farmhouse with a big garden. Shared kitchen and living room with two other students. A car or e-bike is recommended.', 'Nørregade 3', '8740', 'Brædstrup', 'APARTMENT', 'VIA University College', 18.2),
 ('Shared student flat in the Latin Quarter', 'Rooms in a classic flat in the old town, close to cafés and the university park. Shared kitchen and bathroom.', 'Klostergade 41', '8000', 'Aarhus', 'BUILDING', 'Aarhus University', 1.2),
 ('Modern 2-room apartment in Aarhus N', 'New apartment with a balcony, dishwasher and washing machine. The light rail stops right outside.', 'Finlandsgade 14', '8200', 'Aarhus', 'APARTMENT', 'Aarhus University', 2.3),
 ('Room in a villa in Viby', 'Furnished room on the first floor of a family villa, with its own entrance and a shared bathroom.', 'Skanderborgvej 180', '8260', 'Aarhus', 'APARTMENT', 'VIA University College', 6.8),
 ('Apartment with an easy commute to Aarhus', 'Spacious apartment near the train station, 40 minutes to Aarhus by train. Good for students who want more space for less money.', 'Vestergade 5', '8600', 'Silkeborg', 'APARTMENT', 'Aarhus University', 43.5),
 ('Student apartment on Nørrebro', 'Two-room apartment on the fourth floor, close to the lakes and the metro. Shared courtyard with bike parking.', 'Jagtvej 112', '2200', 'København', 'APARTMENT', 'University of Copenhagen', 1.1),
 ('Room near the DTU campus', 'Furnished room in a shared house, a short bike ride from the campus. Shared kitchen with four other students.', 'Lundtoftevej 95', '2800', 'Kongens Lyngby', 'APARTMENT', 'DTU', 0.7),
 ('Two-room flat near SDU', 'Ground-floor flat with a small terrace, next to the university and the light rail.', 'Niels Bohrs Allé 70', '5230', 'Odense', 'APARTMENT', 'University of Southern Denmark', 1.5),
 ('Student building in Aalborg Øst', 'New student building with single and double rooms, a common room and a roof terrace.', 'Fredrik Bajers Vej 30', '9220', 'Aalborg', 'BUILDING', 'Aalborg University', 0.8),
 ('Loft apartment in the old town', 'Furnished loft with sloping ceilings and a view over the rooftops. Walking distance to the shops and the bus station.', 'Smedetorvet 4', '8700', 'Horsens', 'APARTMENT', 'VIA University College', 1.3),
 ('Terraced house for two students', 'Small terraced house with two bedrooms, a shared living room and a private garden. Ideal for two friends.', 'Langmarksvej 61', '8700', 'Horsens', 'APARTMENT', 'VIA University College', 3.1),
 ('Rooms in a collective in Aarhus C', 'Big shared flat with a long dining table and a weekly common dinner. Close to the train station and the river.', 'Mejlgade 52', '8000', 'Aarhus', 'BUILDING', 'Aarhus University', 0.9),
 ('Studio by the lake in Viborg', 'Bright studio with a view of the lake, its own kitchen and a bike shed.', 'Søndersøvej 18', '8800', 'Viborg', 'APARTMENT', 'VIA University College', 1.9),
 ('Room near the campus in Herning', 'Furnished room in a quiet residential area, with a shared kitchen and free parking.', 'Birk Centerpark 7', '7400', 'Herning', 'APARTMENT', 'Aarhus University', 0.6),
 ('Apartment on Frederiksberg', 'Classic two-room apartment with high ceilings and wooden floors, close to the metro and the gardens.', 'Gammel Kongevej 140', '1850', 'Frederiksberg', 'APARTMENT', 'Copenhagen Business School', 0.8),
 ('Studio in Ørestad', 'Modern studio in a new building with a shared roof terrace. The metro takes you to the city in ten minutes.', 'Ørestads Boulevard 75', '2300', 'København', 'APARTMENT', 'IT University of Copenhagen', 1.4),
 ('Student hall near Roskilde University', 'Rooms in a student hall with shared kitchens on each floor, a gym and a music room.', 'Trekroner Allé 2', '4000', 'Roskilde', 'BUILDING', 'Roskilde University', 1.0),
 ('Room in a house in Kolding', 'Room in a friendly shared house, a short bike ride from the university and the centre.', 'Fynsvej 33', '6000', 'Kolding', 'APARTMENT', 'University of Southern Denmark', 2.2),
 ('Apartment by the harbour in Esbjerg', 'Two-room apartment with a balcony and a view of the harbour.', 'Englandsgade 21', '6700', 'Esbjerg', 'APARTMENT', 'University of Southern Denmark', 1.7),
 ('Shared apartment in Odense C', 'Two rooms in a shared apartment in the centre, close to the cafés and the train station.', 'Vestergade 77', '5000', 'Odense', 'BUILDING', 'University of Southern Denmark', 4.6),
 ('Cheap room in the countryside near Aalborg', 'Room in a farmhouse with a large garden and animals. The bus to the university takes 35 minutes.', 'Hammer Bakker 12', '9310', 'Vodskov', 'APARTMENT', 'Aalborg University', 14.5)
) AS v(title, description, street, postal_code, city, listing_type, university, km)
WHERE a.email = 'landlord@example.test';

CREATE TEMP TABLE demo_unit ON COMMIT DROP AS
SELECT * FROM (VALUES
 ('Student house by the harbour', 'Room with shared kitchen', 18, true, 3500, 400, 3500, 1, '1, 2', DATE '2027-01-01', DATE '2027-12-31'),
 ('Student house by the harbour', 'Large room with balcony', 24, false, 3900, 400, 3900, 1, '3', DATE '2027-01-01', DATE '2027-12-31'),
 ('Bright 2-room apartment near the centre', 'Entire apartment', 45, true, 7000, 600, 14000, 2, '', DATE '2027-02-01', DATE '2028-01-31'),
 ('Cosy studio close to campus', 'Entire apartment', 28, true, 4800, 450, 9600, 1, '', DATE '2027-01-15', DATE '2027-07-31'),
 ('Room in a farmhouse outside town', 'Entire apartment', 20, false, 2800, 300, 2800, 1, '', DATE '2027-02-01', DATE '2027-12-31'),
 ('Shared student flat in the Latin Quarter', 'Single room', 14, true, 4200, 500, 4200, 1, '1, 2, 3', DATE '2027-02-01', DATE '2028-01-31'),
 ('Shared student flat in the Latin Quarter', 'Double room', 22, false, 5600, 500, 5600, 1, '4', DATE '2027-02-01', DATE '2028-01-31'),
 ('Modern 2-room apartment in Aarhus N', 'Entire apartment', 52, false, 8900, 750, 26700, 2, '', DATE '2027-03-01', DATE '2028-02-29'),
 ('Room in a villa in Viby', 'Entire apartment', 16, true, 3600, 350, 3600, 1, '', DATE '2027-01-01', DATE '2027-06-30'),
 ('Apartment with an easy commute to Aarhus', 'Entire apartment', 60, false, 6500, 700, 13000, 2, '', DATE '2027-02-01', DATE '2028-01-31'),
 ('Student apartment on Nørrebro', 'Entire apartment', 38, false, 9800, 700, 29400, 2, '', DATE '2027-02-01', DATE '2027-08-31'),
 ('Room near the DTU campus', 'Entire apartment', 14, true, 4600, 400, 4600, 1, '', DATE '2027-01-15', DATE '2027-12-31'),
 ('Two-room flat near SDU', 'Entire apartment', 48, false, 6200, 650, 12400, 2, '', DATE '2027-02-01', DATE '2028-01-31'),
 ('Student building in Aalborg Øst', 'Single room', 20, true, 3700, 450, 3700, 1, '1, 2, 3, 4', DATE '2027-02-01', DATE '2028-01-31'),
 ('Student building in Aalborg Øst', 'Double room', 32, false, 5200, 550, 5200, 1, '5, 6', DATE '2027-02-01', DATE '2028-01-31'),
 ('Loft apartment in the old town', 'Entire apartment', 40, true, 6400, 550, 12800, 2, '', DATE '2027-02-01', DATE '2028-01-31'),
 ('Terraced house for two students', 'Entire apartment', 75, false, 8200, 900, 16400, 3, '', DATE '2027-03-01', DATE '2028-02-29'),
 ('Rooms in a collective in Aarhus C', 'Single room', 15, true, 4400, 550, 4400, 1, '1, 2, 3, 4, 5', DATE '2027-02-01', DATE '2028-01-31'),
 ('Rooms in a collective in Aarhus C', 'Room with private bathroom', 20, false, 5300, 550, 5300, 1, '6', DATE '2027-02-01', DATE '2028-01-31'),
 ('Studio by the lake in Viborg', 'Entire apartment', 30, false, 4300, 450, 8600, 1, '', DATE '2027-01-15', DATE '2027-12-31'),
 ('Room near the campus in Herning', 'Entire apartment', 17, true, 3300, 350, 3300, 1, '', DATE '2027-02-01', DATE '2027-07-31'),
 ('Apartment on Frederiksberg', 'Entire apartment', 55, false, 11500, 800, 34500, 2, '', DATE '2027-02-01', DATE '2028-01-31'),
 ('Studio in Ørestad', 'Entire apartment', 32, true, 8700, 650, 17400, 1, '', DATE '2027-01-15', DATE '2027-12-31'),
 ('Student hall near Roskilde University', 'Single room', 16, false, 3900, 450, 3900, 1, '101, 102, 103, 104', DATE '2027-02-01', DATE '2028-01-31'),
 ('Student hall near Roskilde University', 'Room with kitchenette', 24, false, 4700, 450, 4700, 1, '201, 202', DATE '2027-02-01', DATE '2028-01-31'),
 ('Room in a house in Kolding', 'Entire apartment', 15, true, 3200, 400, 3200, 1, '', DATE '2027-02-01', DATE '2027-12-31'),
 ('Apartment by the harbour in Esbjerg', 'Entire apartment', 50, false, 5600, 650, 11200, 2, '', DATE '2027-03-01', DATE '2028-02-29'),
 ('Shared apartment in Odense C', 'Room facing the street', 13, true, 3800, 450, 3800, 1, '1', DATE '2027-02-01', DATE '2027-12-31'),
 ('Shared apartment in Odense C', 'Room facing the courtyard', 16, true, 4100, 450, 4100, 1, '2', DATE '2027-02-01', DATE '2027-12-31'),
 ('Cheap room in the countryside near Aalborg', 'Entire apartment', 18, false, 2500, 300, 2500, 1, '', DATE '2027-02-01', DATE '2027-12-31')
) AS v(title, name, size, furnished, rent, utilities, deposit, rooms, numbers, start_date, end_date);

INSERT INTO unihome_eer.unit(listing_id,name,size,furnished,monthly_rent,fixed_utilities,deposit,status,number_of_rooms,apartment_numbers)
SELECT l.listing_id, d.name, d.size, d.furnished, d.rent, d.utilities, d.deposit, 'PUBLISHED', d.rooms, d.numbers
FROM demo_unit d JOIN unihome_eer.listing l ON l.title = d.title;

INSERT INTO unihome_eer.rental_period(unit_id,start_date,end_date,status)
SELECT u.unit_id, d.start_date, d.end_date, 'OFFERED'
FROM demo_unit d
JOIN unihome_eer.listing l ON l.title = d.title
JOIN unihome_eer.unit u ON u.listing_id = l.listing_id AND u.name = d.name;

-- the example tenant rents room 3 of the harbour house, so the landlord has a tenant to chat with and announce to
INSERT INTO unihome_eer.lease(period_id,tenant_id,start_date,end_date,original_end_date,monthly_rent,fixed_utilities,deposit,contract_text,accepted_at,apartment_number)
SELECT p.period_id, t.account_id, p.start_date, p.end_date, p.end_date, u.monthly_rent, u.fixed_utilities, u.deposit,
       'Synthetic example contract; not legally binding.', TIMESTAMPTZ '2026-12-01 12:00:00+01', '3'
FROM unihome_eer.rental_period p
JOIN unihome_eer.unit u ON u.unit_id = p.unit_id AND u.name = 'Large room with balcony'
JOIN unihome_eer.account t ON t.email = 'tenant@example.test';

INSERT INTO unihome_eer.invoice(lease_id,period_start,period_end,due_date,rent_amount,utilities_amount,deposit_amount,paid_at)
SELECT le.lease_id, le.start_date, (le.start_date + INTERVAL '1 month')::date, le.start_date,
       le.monthly_rent, le.fixed_utilities, le.deposit, le.accepted_at
FROM unihome_eer.lease le;

INSERT INTO unihome_eer.message(lease_id,sender_id,content,sent_at,is_read)
SELECT le.lease_id, s.account_id, v.content, v.sent_at, true
FROM unihome_eer.lease le, (VALUES
 ('tenant@example.test', 'Hi, can I pick up the keys a day before the move-in date?', TIMESTAMPTZ '2026-12-02 09:15:00+01'),
 ('landlord@example.test', 'Of course. I am at the house from 16:00 on 31 December.', TIMESTAMPTZ '2026-12-02 10:40:00+01')
) AS v(email, content, sent_at)
JOIN unihome_eer.account s ON s.email = v.email;

INSERT INTO unihome_eer.announcement(listing_id,landlord_id,title,content)
SELECT l.listing_id, l.landlord_id, 'Welcome to the harbour house',
       'The bike storage code is on the notice board in the hallway. Laundry days are listed next to the machines.'
FROM unihome_eer.listing l WHERE l.title = 'Student house by the harbour';

INSERT INTO unihome_eer.saved_listing(tenant_id,listing_id,unit_id)
SELECT t.account_id, l.listing_id, NULL
FROM unihome_eer.account t JOIN unihome_eer.listing l
  ON l.title IN ('Shared student flat in the Latin Quarter', 'Student apartment on Nørrebro')
WHERE t.email = 'tenant@example.test';

-- Photos, read from the database/demo-photos folder in the repository.
-- \lo_import reads a file on your own computer, relative to the folder psql is started in (the project directory).
-- Saved like adding photos in the app: unchanged, in this order, the first photo of each listing is its main photo.
\set QUIET on
CREATE TEMP TABLE demo_photo(seq serial, oid oid, title text) ON COMMIT DROP;
\lo_import 'database/demo-photos/bright-2-room-apartment-near-the-centre/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Bright 2-room apartment near the centre');
\lo_import 'database/demo-photos/bright-2-room-apartment-near-the-centre/02.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Bright 2-room apartment near the centre');
\lo_import 'database/demo-photos/bright-2-room-apartment-near-the-centre/03.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Bright 2-room apartment near the centre');
\lo_import 'database/demo-photos/bright-2-room-apartment-near-the-centre/04.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Bright 2-room apartment near the centre');
\lo_import 'database/demo-photos/cosy-studio-close-to-campus/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Cosy studio close to campus');
\lo_import 'database/demo-photos/cosy-studio-close-to-campus/02.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Cosy studio close to campus');
\lo_import 'database/demo-photos/cosy-studio-close-to-campus/03.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Cosy studio close to campus');
\lo_import 'database/demo-photos/cosy-studio-close-to-campus/04.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Cosy studio close to campus');
\lo_import 'database/demo-photos/studio-in-orestad/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Studio in Ørestad');
\lo_import 'database/demo-photos/studio-in-orestad/02.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Studio in Ørestad');
\lo_import 'database/demo-photos/studio-in-orestad/03.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Studio in Ørestad');
\lo_import 'database/demo-photos/modern-2-room-apartment-in-aarhus-n/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Modern 2-room apartment in Aarhus N');
\lo_import 'database/demo-photos/modern-2-room-apartment-in-aarhus-n/02.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Modern 2-room apartment in Aarhus N');
\lo_import 'database/demo-photos/modern-2-room-apartment-in-aarhus-n/03.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Modern 2-room apartment in Aarhus N');
\lo_import 'database/demo-photos/modern-2-room-apartment-in-aarhus-n/04.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Modern 2-room apartment in Aarhus N');
\lo_import 'database/demo-photos/modern-2-room-apartment-in-aarhus-n/05.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Modern 2-room apartment in Aarhus N');
\lo_import 'database/demo-photos/modern-2-room-apartment-in-aarhus-n/06.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Modern 2-room apartment in Aarhus N');
\lo_import 'database/demo-photos/two-room-flat-near-sdu/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Two-room flat near SDU');
\lo_import 'database/demo-photos/two-room-flat-near-sdu/02.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Two-room flat near SDU');
\lo_import 'database/demo-photos/two-room-flat-near-sdu/03.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Two-room flat near SDU');
\lo_import 'database/demo-photos/two-room-flat-near-sdu/04.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Two-room flat near SDU');
\lo_import 'database/demo-photos/two-room-flat-near-sdu/05.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Two-room flat near SDU');
\lo_import 'database/demo-photos/two-room-flat-near-sdu/06.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Two-room flat near SDU');
\lo_import 'database/demo-photos/apartment-on-frederiksberg/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Apartment on Frederiksberg');
\lo_import 'database/demo-photos/apartment-on-frederiksberg/02.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Apartment on Frederiksberg');
\lo_import 'database/demo-photos/apartment-on-frederiksberg/03.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Apartment on Frederiksberg');
\lo_import 'database/demo-photos/apartment-on-frederiksberg/04.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Apartment on Frederiksberg');
\lo_import 'database/demo-photos/apartment-on-frederiksberg/05.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Apartment on Frederiksberg');
\lo_import 'database/demo-photos/student-apartment-on-norrebro/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Student apartment on Nørrebro');
\lo_import 'database/demo-photos/student-apartment-on-norrebro/02.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Student apartment on Nørrebro');
\lo_import 'database/demo-photos/student-apartment-on-norrebro/03.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Student apartment on Nørrebro');
\lo_import 'database/demo-photos/student-apartment-on-norrebro/04.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Student apartment on Nørrebro');
\lo_import 'database/demo-photos/student-apartment-on-norrebro/05.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Student apartment on Nørrebro');
\lo_import 'database/demo-photos/studio-by-the-lake-in-viborg/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Studio by the lake in Viborg');
\lo_import 'database/demo-photos/studio-by-the-lake-in-viborg/02.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Studio by the lake in Viborg');
\lo_import 'database/demo-photos/studio-by-the-lake-in-viborg/03.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Studio by the lake in Viborg');
\lo_import 'database/demo-photos/studio-by-the-lake-in-viborg/04.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Studio by the lake in Viborg');
\lo_import 'database/demo-photos/studio-by-the-lake-in-viborg/05.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Studio by the lake in Viborg');
\lo_import 'database/demo-photos/studio-by-the-lake-in-viborg/06.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Studio by the lake in Viborg');
\lo_import 'database/demo-photos/apartment-with-an-easy-commute-to-aarhus/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Apartment with an easy commute to Aarhus');
\lo_import 'database/demo-photos/apartment-with-an-easy-commute-to-aarhus/02.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Apartment with an easy commute to Aarhus');
\lo_import 'database/demo-photos/apartment-with-an-easy-commute-to-aarhus/03.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Apartment with an easy commute to Aarhus');
\lo_import 'database/demo-photos/apartment-with-an-easy-commute-to-aarhus/04.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Apartment with an easy commute to Aarhus');
\lo_import 'database/demo-photos/apartment-with-an-easy-commute-to-aarhus/05.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Apartment with an easy commute to Aarhus');
\lo_import 'database/demo-photos/apartment-with-an-easy-commute-to-aarhus/06.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Apartment with an easy commute to Aarhus');
\lo_import 'database/demo-photos/rooms-in-a-collective-in-aarhus-c/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Rooms in a collective in Aarhus C');
\lo_import 'database/demo-photos/rooms-in-a-collective-in-aarhus-c/02.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Rooms in a collective in Aarhus C');
\lo_import 'database/demo-photos/rooms-in-a-collective-in-aarhus-c/03.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Rooms in a collective in Aarhus C');
\lo_import 'database/demo-photos/rooms-in-a-collective-in-aarhus-c/04.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Rooms in a collective in Aarhus C');
\lo_import 'database/demo-photos/rooms-in-a-collective-in-aarhus-c/05.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Rooms in a collective in Aarhus C');
\lo_import 'database/demo-photos/rooms-in-a-collective-in-aarhus-c/06.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Rooms in a collective in Aarhus C');
\lo_import 'database/demo-photos/apartment-by-the-harbour-in-esbjerg/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Apartment by the harbour in Esbjerg');
\lo_import 'database/demo-photos/apartment-by-the-harbour-in-esbjerg/02.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Apartment by the harbour in Esbjerg');
\lo_import 'database/demo-photos/apartment-by-the-harbour-in-esbjerg/03.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Apartment by the harbour in Esbjerg');
\lo_import 'database/demo-photos/apartment-by-the-harbour-in-esbjerg/04.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Apartment by the harbour in Esbjerg');
\lo_import 'database/demo-photos/apartment-by-the-harbour-in-esbjerg/05.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Apartment by the harbour in Esbjerg');
\lo_import 'database/demo-photos/apartment-by-the-harbour-in-esbjerg/06.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Apartment by the harbour in Esbjerg');
\lo_import 'database/demo-photos/student-hall-near-roskilde-university/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Student hall near Roskilde University');
\lo_import 'database/demo-photos/student-hall-near-roskilde-university/02.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Student hall near Roskilde University');
\lo_import 'database/demo-photos/student-hall-near-roskilde-university/03.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Student hall near Roskilde University');
\lo_import 'database/demo-photos/student-hall-near-roskilde-university/04.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Student hall near Roskilde University');
\lo_import 'database/demo-photos/student-hall-near-roskilde-university/05.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Student hall near Roskilde University');
\lo_import 'database/demo-photos/student-hall-near-roskilde-university/06.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Student hall near Roskilde University');
\lo_import 'database/demo-photos/student-hall-near-roskilde-university/07.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Student hall near Roskilde University');
\lo_import 'database/demo-photos/room-near-the-campus-in-herning/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Room near the campus in Herning');
\lo_import 'database/demo-photos/room-near-the-campus-in-herning/02.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Room near the campus in Herning');
\lo_import 'database/demo-photos/room-near-the-campus-in-herning/03.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Room near the campus in Herning');
\lo_import 'database/demo-photos/room-near-the-campus-in-herning/04.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Room near the campus in Herning');
\lo_import 'database/demo-photos/room-near-the-campus-in-herning/05.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Room near the campus in Herning');
\lo_import 'database/demo-photos/room-near-the-campus-in-herning/06.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Room near the campus in Herning');
\lo_import 'database/demo-photos/room-near-the-campus-in-herning/07.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Room near the campus in Herning');
\lo_import 'database/demo-photos/room-near-the-campus-in-herning/08.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Room near the campus in Herning');
\lo_import 'database/demo-photos/room-near-the-campus-in-herning/09.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Room near the campus in Herning');
\lo_import 'database/demo-photos/cheap-room-in-the-countryside-near-aalborg/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Cheap room in the countryside near Aalborg');
\lo_import 'database/demo-photos/loft-apartment-in-the-old-town/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Loft apartment in the old town');
\lo_import 'database/demo-photos/room-in-a-farmhouse-outside-town/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Room in a farmhouse outside town');
\lo_import 'database/demo-photos/room-in-a-house-in-kolding/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Room in a house in Kolding');
\lo_import 'database/demo-photos/room-in-a-villa-in-viby/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Room in a villa in Viby');
\lo_import 'database/demo-photos/room-near-the-dtu-campus/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Room near the DTU campus');
\lo_import 'database/demo-photos/shared-apartment-in-odense-c/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Shared apartment in Odense C');
\lo_import 'database/demo-photos/shared-student-flat-in-the-latin-quarter/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Shared student flat in the Latin Quarter');
\lo_import 'database/demo-photos/student-building-in-aalborg-ost/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Student building in Aalborg Øst');
\lo_import 'database/demo-photos/student-house-by-the-harbour/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Student house by the harbour');
\lo_import 'database/demo-photos/terraced-house-for-two-students/01.jpg'
INSERT INTO demo_photo(oid, title) VALUES (:LASTOID, 'Terraced house for two students');

DO $$ BEGIN
  IF EXISTS (SELECT 1 FROM demo_photo p WHERE NOT EXISTS (SELECT 1 FROM unihome_eer.listing l WHERE l.title = p.title)) THEN
    RAISE EXCEPTION 'demo photos: a listing title above does not match a demo listing';
  END IF;
END $$;

INSERT INTO unihome_eer.listing_image(listing_id, content_type, data, is_main)
SELECT l.listing_id, 'image/jpeg', lo_get(p.oid), p.seq = min(p.seq) OVER (PARTITION BY p.title)
FROM demo_photo p JOIN unihome_eer.listing l ON l.title = p.title
ORDER BY p.seq;

SELECT count(lo_unlink(oid)) AS removed FROM demo_photo \gset
\set QUIET off

COMMIT;
