-- E-mails passam a ser guardados cifrados (AES-GCM) + um índice cego (HMAC-SHA256)
-- para buscas. O texto cifrado é maior que o e-mail, então as colunas crescem.
-- A cifragem dos dados existentes acontece no V5 (migração Java V5__CifrarEmails).

ALTER TABLE usuario ADD COLUMN email_hash VARCHAR(64);
ALTER TABLE relato ADD COLUMN contato_hash VARCHAR(64);
ALTER TABLE notificacao ADD COLUMN contato_hash VARCHAR(64);

-- A unicidade e a busca passam para o índice cego (ver V6).
ALTER TABLE usuario DROP CONSTRAINT uk_usuario_email;
DROP INDEX idx_notif_contato;

ALTER TABLE usuario ALTER COLUMN email SET DATA TYPE VARCHAR(512);
ALTER TABLE relato ALTER COLUMN contato SET DATA TYPE VARCHAR(512);
ALTER TABLE notificacao ALTER COLUMN contato SET DATA TYPE VARCHAR(512);
