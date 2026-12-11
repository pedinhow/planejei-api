-- =============================================================================
-- V5 — BNCC: objetos de conhecimento e habilidades
-- =============================================================================
-- Estrutura fiel à BNCC:
--   * objeto de conhecimento é o CONTEÚDO (sem código);
--   * habilidade é identificada por CÓDIGO (ex.: EF15LP01);
--   * uma habilidade pode mobilizar vários objetos (N:N).
--
-- Agrupadores:
--   * Português (tipo DISCIPLINA): campo de atuação e prática de linguagem;
--   * Computação (tipo COMPUTACAO): eixo.
-- =============================================================================

CREATE TABLE objeto_conhecimento (
    id                UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    disciplina_id     UUID         NOT NULL REFERENCES disciplina (id) ON DELETE CASCADE,
    tipo              VARCHAR(20)  NOT NULL,
    etapa             VARCHAR(100) NOT NULL,
    campo_atuacao     VARCHAR(150),
    pratica_linguagem VARCHAR(150),
    eixo              VARCHAR(150),
    nome              VARCHAR(255) NOT NULL,
    descricao         VARCHAR(2000),
    criado_em         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_objeto_conhecimento_tipo
        CHECK (tipo IN ('DISCIPLINA', 'COMPUTACAO')),
    CONSTRAINT uk_objeto_conhecimento
        UNIQUE (disciplina_id, tipo, etapa, nome)
);

COMMENT ON TABLE objeto_conhecimento IS
    'Conteúdo da BNCC (sem código); o código pertence à habilidade';

CREATE TABLE habilidade (
    id            UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    tipo          VARCHAR(20)   NOT NULL,
    codigo        VARCHAR(50)   NOT NULL,
    descricao     VARCHAR(2000) NOT NULL,
    eixo          VARCHAR(150),
    etapa         VARCHAR(100)  NOT NULL,
    criado_em     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    atualizado_em TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_habilidade_tipo
        CHECK (tipo IN ('DISCIPLINA', 'COMPUTACAO')),
    CONSTRAINT uk_habilidade_codigo UNIQUE (codigo)
);

COMMENT ON TABLE habilidade IS 'Habilidade BNCC identificada por código (ex.: EF15LP01)';

CREATE TABLE habilidade_objeto_conhecimento (
    habilidade_id          UUID NOT NULL REFERENCES habilidade (id) ON DELETE CASCADE,
    objeto_conhecimento_id UUID NOT NULL REFERENCES objeto_conhecimento (id) ON DELETE CASCADE,
    PRIMARY KEY (habilidade_id, objeto_conhecimento_id)
);

COMMENT ON TABLE habilidade_objeto_conhecimento IS
    'Relação N:N entre habilidades e objetos de conhecimento';

CREATE INDEX idx_habilidade_objeto_objeto
    ON habilidade_objeto_conhecimento (objeto_conhecimento_id);
