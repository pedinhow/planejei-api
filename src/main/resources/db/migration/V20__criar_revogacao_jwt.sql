-- Armazena apenas o SHA-256 do JWT e sua expiração original.
-- Os registros são removidos após expirar e nunca guardam o token em texto puro.
CREATE TABLE jwt_revogado (
    token_hash  VARCHAR(64) PRIMARY KEY,
    expira_em   TIMESTAMPTZ NOT NULL,
    revogado_em TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_jwt_revogado_expira_em ON jwt_revogado (expira_em);
