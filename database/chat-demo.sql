-- Development only: creates a lease between an existing LANDLORD and TENANT so they can chat.
-- Run after unihome-eer.sql, using two accounts registered through the UI:
-- psql -U postgres -d postgres -v ON_ERROR_STOP=1 -v landlord_email=a@x.dk -v tenant_email=b@x.dk -f database/chat-demo.sql
BEGIN;
-- psql variables are not replaced inside $$ blocks, so pass them through settings.
SELECT set_config('chat_demo.landlord', :'landlord_email', true),
       set_config('chat_demo.tenant', :'tenant_email', true);

DO $$
DECLARE
    v_landlord int; v_tenant int; v_listing int; v_unit int; v_period int;
BEGIN
    SELECT account_id INTO v_landlord FROM unihome_eer.account
     WHERE lower(email) = lower(current_setting('chat_demo.landlord')) AND role = 'LANDLORD';
    IF v_landlord IS NULL THEN
        RAISE EXCEPTION 'No LANDLORD account with email %', current_setting('chat_demo.landlord');
    END IF;

    SELECT account_id INTO v_tenant FROM unihome_eer.account
     WHERE lower(email) = lower(current_setting('chat_demo.tenant')) AND role = 'TENANT';
    IF v_tenant IS NULL THEN
        RAISE EXCEPTION 'No TENANT account with email %', current_setting('chat_demo.tenant');
    END IF;

    IF EXISTS (SELECT 1 FROM unihome_eer.lease le
               JOIN unihome_eer.rental_period rp ON rp.period_id = le.period_id
               JOIN unihome_eer.unit u ON u.unit_id = rp.unit_id
               JOIN unihome_eer.listing li ON li.listing_id = u.listing_id
               WHERE le.tenant_id = v_tenant AND li.landlord_id = v_landlord) THEN
        RAISE NOTICE 'These accounts already share a lease; nothing to do.';
        RETURN;
    END IF;

    INSERT INTO unihome_eer.listing(landlord_id, title, description, english_description,
                                    street, postal_code, city, listing_type, status,
                                    university_name, university_distance_km)
    VALUES (v_landlord, 'Chat demo flat', 'Demo listing for chat testing', 'Demo listing for chat testing',
            'Demovej 1', '8700', 'Horsens', 'APARTMENT', 'RENTED', 'VIA', 1.0)
    RETURNING listing_id INTO v_listing;

    INSERT INTO unihome_eer.unit(listing_id, name, size, furnished, monthly_rent,
                                 fixed_utilities, deposit, status, number_of_rooms)
    VALUES (v_listing, 'Demo room', 20, true, 4000, 400, 4000, 'PUBLISHED', 1)
    RETURNING unit_id INTO v_unit;

    INSERT INTO unihome_eer.rental_period(unit_id, start_date, end_date, status)
    VALUES (v_unit, current_date, current_date + 365, 'OFFERED')
    RETURNING period_id INTO v_period;

    INSERT INTO unihome_eer.lease(period_id, tenant_id, start_date, end_date, original_end_date,
                                  monthly_rent, fixed_utilities, deposit, contract_text, accepted_at)
    VALUES (v_period, v_tenant, current_date, current_date + 365, current_date + 365,
            4000, 400, 4000, 'Demo contract for chat testing; not legally binding.', now());

    RAISE NOTICE 'Created a demo lease between % and %',
        current_setting('chat_demo.landlord'), current_setting('chat_demo.tenant');
END;
$$;
COMMIT;
