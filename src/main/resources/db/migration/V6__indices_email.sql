-- Depois do V5 todos os registros têm índice cego preenchido.
ALTER TABLE usuario ALTER COLUMN email_hash SET NOT NULL;
ALTER TABLE relato ALTER COLUMN contato_hash SET NOT NULL;
ALTER TABLE notificacao ALTER COLUMN contato_hash SET NOT NULL;

CREATE UNIQUE INDEX uk_usuario_email_hash ON usuario (email_hash);
CREATE INDEX idx_relato_contato_hash ON relato (contato_hash);
CREATE INDEX idx_notif_contato_hash ON notificacao (contato_hash);
