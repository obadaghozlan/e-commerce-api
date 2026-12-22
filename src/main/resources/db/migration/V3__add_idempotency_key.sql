ALTER TABLE orders ADD COLUMN idempotency_key UUID;
ALTER TABLE orders ADD CONSTRAINT idempotency_key_user_id UNIQUE (idempotency_key, user_id);