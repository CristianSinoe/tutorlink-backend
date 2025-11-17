DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_type t JOIN pg_enum e ON t.oid=e.enumtypid
      WHERE t.typname='scope_enum' AND e.enumlabel='ACADEMICO') THEN
    ALTER TYPE scope_enum ADD VALUE 'ACADEMICO';
  END IF;
END $$;