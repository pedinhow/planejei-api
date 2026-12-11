-- =============================================================================
-- V7 — Auditoria
-- =============================================================================
-- Log imutável: sem atualizado_em. usuario_id é opcional para registrar
-- tentativas não autenticadas. detalhes em JSONB permite validar o JSON no
-- banco e consultar campos internos.
-- =============================================================================

CREATE TABLE log_auditoria (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    usuario_id  UUID         REFERENCES usuario (id) ON DELETE SET NULL,
    acao        VARCHAR(50)  NOT NULL,
    entidade    VARCHAR(100) NOT NULL,
    entidade_id UUID,
    detalhes    JSONB,
    ip          VARCHAR(45),
    criado_em   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

COMMENT ON TABLE log_auditoria IS
    'Registro imutável de ações relevantes; usuario_id nulo em ações anônimas';

CREATE INDEX idx_log_auditoria_usuario ON log_auditoria (usuario_id);
CREATE INDEX idx_log_auditoria_criado_em ON log_auditoria (criado_em);
CREATE INDEX idx_log_auditoria_entidade ON log_auditoria (entidade, entidade_id);
