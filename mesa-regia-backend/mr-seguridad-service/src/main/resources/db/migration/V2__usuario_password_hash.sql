-- No modificar V1: Flyway aplicará V2 a las instalaciones existentes.
-- NULL mantiene compatibles a los usuarios creados antes de implementar login;
-- no podrán autenticarse hasta que se les asigne una contraseña.
ALTER TABLE usuario ADD COLUMN password_hash VARCHAR(100) NULL;
