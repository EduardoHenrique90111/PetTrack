-- Login com e-mail e senha. A senha fica só como hash PBKDF2 (veja Senhas.java).
ALTER TABLE usuario ADD COLUMN senha_hash VARCHAR(200);
ALTER TABLE usuario ADD COLUMN senha_falhas INTEGER NOT NULL DEFAULT 0;
ALTER TABLE usuario ADD COLUMN senha_bloqueada_ate TIMESTAMP(6) WITH TIME ZONE;
