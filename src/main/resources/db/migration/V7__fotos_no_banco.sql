-- Fotos passam a ficar no banco: hospedagens gratuitas (Render) apagam o disco a cada reinício.
CREATE TABLE foto (
    nome       VARCHAR(80)  PRIMARY KEY,
    dados      BYTEA        NOT NULL,
    criada_em  TIMESTAMP(6) WITH TIME ZONE NOT NULL
);
