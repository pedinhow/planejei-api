-- =============================================================================
-- V3 — Disciplina, turma e bimestre
-- =============================================================================

CREATE TABLE disciplina (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    nome          VARCHAR(100) NOT NULL,
    criado_em     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_disciplina_nome UNIQUE (nome)
);

COMMENT ON TABLE disciplina IS 'Disciplina escolar; tabela em vez de enum para permitir expansão';

CREATE TABLE turma (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    nome          VARCHAR(100) NOT NULL,
    ano_serie     VARCHAR(50)  NOT NULL,
    escola_id     UUID         NOT NULL REFERENCES escola (id) ON DELETE CASCADE,
    criado_em     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em TIMESTAMPTZ  NOT NULL DEFAULT now()
);

COMMENT ON COLUMN turma.ano_serie IS 'Texto livre: 1º ano, EJA, etc.';

CREATE INDEX idx_turma_escola ON turma (escola_id);

CREATE TABLE bimestre (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    nome          VARCHAR(100) NOT NULL,
    data_inicio   DATE         NOT NULL,
    data_fim      DATE         NOT NULL,
    arquivado     BOOLEAN      NOT NULL DEFAULT false,
    usuario_id    UUID         NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    criado_em     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_bimestre_datas CHECK (data_fim >= data_inicio)
);

COMMENT ON TABLE bimestre IS 'Período letivo do professor; arquivar bimestre arquiva os planos (RF009)';

CREATE INDEX idx_bimestre_usuario ON bimestre (usuario_id);
