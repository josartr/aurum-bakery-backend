-- Se agrega el rol SELLER (vendedor) propuesto en las instrucciones de la EP3.
ALTER TABLE users DROP CONSTRAINT IF EXISTS chk_users_role;
ALTER TABLE users ADD CONSTRAINT chk_users_role CHECK (role IN ('CLIENT', 'SELLER', 'ADMIN'));
