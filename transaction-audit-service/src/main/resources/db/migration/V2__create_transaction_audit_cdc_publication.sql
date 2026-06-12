CREATE PUBLICATION transaction_audit_publication
    FOR TABLE transaction_audit;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_catalog.pg_roles WHERE rolname = 'debezium') THEN
        GRANT SELECT ON TABLE transaction_audit TO debezium;
    END IF;
END
$$;
