-- Run after unihome-eer.sql. Keep email matching consistent for login.
CREATE UNIQUE INDEX IF NOT EXISTS account_email_case_insensitive
    ON unihome_eer.account (lower(email));

-- An account keeps the role it was created with.
CREATE OR REPLACE FUNCTION unihome_eer.keep_account_role()
RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.role IS DISTINCT FROM OLD.role THEN
        RAISE EXCEPTION 'Account role cannot be changed';
    END IF;
    RETURN NEW;
END;
$$;
DROP TRIGGER IF EXISTS keep_account_role ON unihome_eer.account;
CREATE TRIGGER keep_account_role
BEFORE UPDATE OF role ON unihome_eer.account
FOR EACH ROW EXECUTE FUNCTION unihome_eer.keep_account_role();
