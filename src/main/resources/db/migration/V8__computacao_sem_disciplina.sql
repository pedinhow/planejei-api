-- =============================================================================
-- V8 — Computação sem disciplina
-- =============================================================================
-- O Complemento de Computação é transversal: seus objetos e habilidades não
-- pertencem a uma disciplina específica. A coluna disciplina_id passa a ser
-- opcional, mas continua obrigatória quando tipo = 'DISCIPLINA'.
--
-- A unique antiga (disciplina_id, tipo, etapa, nome) é substituída por dois
-- índices parciais, porque no PostgreSQL valores NULL não conflitam em uma
-- unique constraint comum.
-- =============================================================================

ALTER TABLE objeto_conhecimento
    ALTER COLUMN disciplina_id DROP NOT NULL;

ALTER TABLE objeto_conhecimento
    ADD CONSTRAINT ck_objeto_conhecimento_disciplina
    CHECK (
        (tipo = 'DISCIPLINA' AND disciplina_id IS NOT NULL)
        OR (tipo = 'COMPUTACAO')
    );

ALTER TABLE objeto_conhecimento
    DROP CONSTRAINT uk_objeto_conhecimento;

CREATE UNIQUE INDEX uk_objeto_conhecimento_disciplina
    ON objeto_conhecimento (disciplina_id, etapa, nome)
    WHERE tipo = 'DISCIPLINA';

CREATE UNIQUE INDEX uk_objeto_conhecimento_computacao
    ON objeto_conhecimento (etapa, nome)
    WHERE tipo = 'COMPUTACAO';

COMMENT ON COLUMN objeto_conhecimento.disciplina_id IS
    'Obrigatória para DISCIPLINA; nula para COMPUTACAO (complemento transversal)';
