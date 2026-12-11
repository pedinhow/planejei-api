-- =============================================================================
-- V6 — Plano de aula, ligações com a BNCC, atividades e materiais
-- =============================================================================
-- O plano guarda apenas turma_id: a escola é obtida pela turma, evitando um
-- plano apontar para escola diferente da turma.
--
-- O bimestre é opcional no banco; o serviço (Etapa 5) associa/reassocia pela
-- data de execução (RF007) e arquiva os planos junto com o bimestre (RF009).
--
-- Objetos de conhecimento e habilidades são N:N: o professor escolhe vários de
-- cada, da disciplina e da Computação. A área vem do campo tipo das tabelas da
-- BNCC, então as ligações não precisam de coluna de área.
-- =============================================================================

CREATE TABLE plano_de_aula (
    id                    UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    titulo                VARCHAR(150)  NOT NULL,
    objetivo              VARCHAR(2000),
    metodologia           VARCHAR(2000),
    recursos_tecnologicos VARCHAR(2000),
    materiais_didaticos   VARCHAR(2000),
    referencias           VARCHAR(2000),
    data_execucao         DATE          NOT NULL,
    duracao_horas_aula    INTEGER,
    status                VARCHAR(20)   NOT NULL DEFAULT 'RASCUNHO',
    usuario_id            UUID          NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    turma_id              UUID          NOT NULL REFERENCES turma (id) ON DELETE CASCADE,
    disciplina_id         UUID          NOT NULL REFERENCES disciplina (id) ON DELETE RESTRICT,
    bimestre_id           UUID          REFERENCES bimestre (id) ON DELETE SET NULL,
    criado_em             TIMESTAMPTZ   NOT NULL DEFAULT now(),
    atualizado_em         TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_plano_de_aula_status
        CHECK (status IN ('RASCUNHO', 'CONCLUIDO', 'ARQUIVADO')),
    CONSTRAINT ck_plano_de_aula_duracao
        CHECK (duracao_horas_aula IS NULL OR duracao_horas_aula > 0)
);

COMMENT ON TABLE plano_de_aula IS
    'Plano de aula do professor; escola derivada da turma';
COMMENT ON COLUMN plano_de_aula.status IS
    'RASCUNHO permite plano incompleto (RF023); ARQUIVADO atende RF021/RF009';

CREATE INDEX idx_plano_de_aula_usuario ON plano_de_aula (usuario_id);
CREATE INDEX idx_plano_de_aula_turma ON plano_de_aula (turma_id);
CREATE INDEX idx_plano_de_aula_disciplina ON plano_de_aula (disciplina_id);
CREATE INDEX idx_plano_de_aula_bimestre ON plano_de_aula (bimestre_id);
CREATE INDEX idx_plano_de_aula_data_execucao ON plano_de_aula (data_execucao);

CREATE TABLE plano_de_aula_objeto_conhecimento (
    plano_de_aula_id       UUID NOT NULL REFERENCES plano_de_aula (id) ON DELETE CASCADE,
    objeto_conhecimento_id UUID NOT NULL REFERENCES objeto_conhecimento (id) ON DELETE CASCADE,
    PRIMARY KEY (plano_de_aula_id, objeto_conhecimento_id)
);

COMMENT ON TABLE plano_de_aula_objeto_conhecimento IS
    'Objetos de conhecimento escolhidos no plano (vários por área)';

CREATE INDEX idx_plano_objeto_objeto
    ON plano_de_aula_objeto_conhecimento (objeto_conhecimento_id);

CREATE TABLE plano_de_aula_habilidade (
    plano_de_aula_id UUID NOT NULL REFERENCES plano_de_aula (id) ON DELETE CASCADE,
    habilidade_id    UUID NOT NULL REFERENCES habilidade (id) ON DELETE CASCADE,
    PRIMARY KEY (plano_de_aula_id, habilidade_id)
);

COMMENT ON TABLE plano_de_aula_habilidade IS
    'Habilidades escolhidas no plano (várias por área)';

CREATE INDEX idx_plano_habilidade_habilidade
    ON plano_de_aula_habilidade (habilidade_id);

CREATE TABLE atividade (
    id              UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    descricao       VARCHAR(2000) NOT NULL,
    avaliativa      BOOLEAN       NOT NULL DEFAULT false,
    sugerida        BOOLEAN       NOT NULL DEFAULT false,
    plano_de_aula_id UUID         NOT NULL REFERENCES plano_de_aula (id) ON DELETE CASCADE,
    criado_em       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    atualizado_em   TIMESTAMPTZ   NOT NULL DEFAULT now()
);

COMMENT ON TABLE atividade IS
    'Atividade do plano; sugerida distingue as dinâmicas prontas das próprias (RF020)';

CREATE INDEX idx_atividade_plano ON atividade (plano_de_aula_id);

CREATE TABLE material_apoio (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    nome_original   VARCHAR(255) NOT NULL,
    content_type    VARCHAR(100) NOT NULL,
    tamanho         BIGINT       NOT NULL,
    caminho         VARCHAR(500) NOT NULL,
    plano_de_aula_id UUID        NOT NULL REFERENCES plano_de_aula (id) ON DELETE CASCADE,
    criado_em       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_material_apoio_tamanho CHECK (tamanho >= 0)
);

COMMENT ON TABLE material_apoio IS
    'Metadado do arquivo anexado ao plano; o upload em si fica para a Etapa 9';

CREATE INDEX idx_material_apoio_plano ON material_apoio (plano_de_aula_id);
