-- =============================================================================
-- V17 — Disciplinas associadas à turma (muitos-para-muitos)
-- =============================================================================
-- Aditiva: cria apenas a tabela de ligação. Nenhuma coluna é removida e nenhum
-- dado existente é alterado. Turmas sem associação continuam válidas: a
-- ausência de linhas nesta tabela significa "sem disciplinas informadas".
--
-- A disciplina individual do plano permanece em plano_de_aula.disciplina_id;
-- esta relação serve apenas para sugerir opções ao criar/editar um plano.
-- Computação não entra aqui: é componente transversal representado por
-- objeto_conhecimento.tipo = 'COMPUTACAO'.
-- =============================================================================

CREATE TABLE turma_disciplina (
    turma_id      UUID NOT NULL REFERENCES turma (id) ON DELETE CASCADE,
    disciplina_id UUID NOT NULL REFERENCES disciplina (id) ON DELETE CASCADE,
    PRIMARY KEY (turma_id, disciplina_id)
);

CREATE INDEX idx_turma_disciplina_disciplina ON turma_disciplina (disciplina_id);

COMMENT ON TABLE turma_disciplina IS
    'Disciplinas/workload associadas à turma; usadas para sugerir a disciplina do plano';
