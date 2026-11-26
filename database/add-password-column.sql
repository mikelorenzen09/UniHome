-- For an existing local prototype database made with the older schema.
BEGIN;
ALTER TABLE unihome_eer.account ADD COLUMN IF NOT EXISTS password varchar(255);

-- Keep the old column and its data; this prototype used it for plain text.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'unihome_eer' AND table_name = 'account'
                 AND column_name = 'password_hash') THEN
        UPDATE unihome_eer.account SET password = password_hash WHERE password IS NULL;
        ALTER TABLE unihome_eer.account ALTER COLUMN password_hash DROP NOT NULL;
    END IF;
END;
$$;
COMMIT;
