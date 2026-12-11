-- =============================================================================
-- V2 — Escola e vínculo professor ↔ escola
-- =============================================================================
-- A escola não tem dono único: o vínculo N:N fica em usuario_escola. Assim,
-- dois professores podem cadastrar a mesma escola sem duplicar o registro.
-- =============================================================================

CREATE TABLE escola (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    nome          VARCHAR(150) NOT NULL,
    endereco      VARCHAR(255),
    telefone      VARCHAR(20),
    email_contato VARCHAR(255),
    criado_em     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em TIMESTAMPTZ  NOT NULL DEFAULT now()
);

COMMENT ON TABLE escola IS 'Escola em que o professor leciona';

CREATE TABLE usuario_escola (
    id            UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    usuario_id    UUID        NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    escola_id     UUID        NOT NULL REFERENCES escola (id) ON DELETE CASCADE,
    criado_em     TIMESTAMPTZ NOT NULL DEFAULT now(),
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uk_usuario_escola UNIQUE (usuario_id, escola_id)
);

COMMENT ON TABLE usuario_escola IS 'Vínculo N:N entre professor e escola';

-- Índice para a busca inversa (escolas de um professor já é coberta pela unique).
CREATE INDEX idx_usuario_escola_escola ON usuario_escola (escola_id);
