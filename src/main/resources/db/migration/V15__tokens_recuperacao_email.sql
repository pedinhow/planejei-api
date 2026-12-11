-- =============================================================================
-- V15 -- Tokens de recuperação de senha e confirmação de e-mail (RF003/RF004)
-- =============================================================================
-- O token em texto puro nunca é gravado: a coluna "hash" guarda o SHA-256 do
-- valor enviado por e-mail. Os dois fluxos têm finalidades distintas e não
-- podem ser usados um no lugar do outro.
-- =============================================================================

CREATE TABLE token_acesso (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    usuario_id  UUID         NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    tipo        VARCHAR(30)  NOT NULL,
    hash        VARCHAR(64)  NOT NULL UNIQUE,
    expira_em   TIMESTAMPTZ  NOT NULL,
    usado_em    TIMESTAMPTZ,
    novo_email  VARCHAR(255),
    criado_em   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_token_acesso_tipo
        CHECK (tipo IN ('RECUPERACAO_SENHA', 'CONFIRMACAO_EMAIL'))
);

COMMENT ON TABLE token_acesso IS
    'Tokens temporários de uso único para recuperação de senha e confirmação de e-mail';
COMMENT ON COLUMN token_acesso.hash IS 'SHA-256 do token; o valor em texto puro nunca é persistido';
COMMENT ON COLUMN token_acesso.novo_email IS 'Preenchido somente em CONFIRMACAO_EMAIL';

CREATE INDEX idx_token_acesso_usuario_tipo ON token_acesso (usuario_id, tipo);
CREATE INDEX idx_token_acesso_expira_em ON token_acesso (expira_em);
