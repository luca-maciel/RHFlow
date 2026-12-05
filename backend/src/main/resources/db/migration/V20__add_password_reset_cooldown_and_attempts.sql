ALTER TABLE usuario
    ADD COLUMN reset_token_gerado_em TIMESTAMP,
    ADD COLUMN reset_token_tentativas INTEGER NOT NULL DEFAULT 0;
