-- Drops columns removed from the Document model; Hibernate (ddl-auto: update) never removes them.
ALTER TABLE IF EXISTS documents DROP COLUMN IF EXISTS category;
ALTER TABLE IF EXISTS documents DROP COLUMN IF EXISTS expiry_date;
