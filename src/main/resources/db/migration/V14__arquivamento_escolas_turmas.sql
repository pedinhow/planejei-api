-- =============================================================================
-- V14 -- Arquivamento de escolas e turmas (RF005)
-- =============================================================================
-- Arquivar retira o registro das listagens ativas, mas preserva planos,
-- atividades, materiais e histórico. A exclusao permanente continua sendo
-- operacao explicita da camada de servico (com verificacao de arquivos).
-- =============================================================================

ALTER TABLE escola
    ADD COLUMN arquivado BOOLEAN NOT NULL DEFAULT false;

ALTER TABLE turma
    ADD COLUMN arquivado BOOLEAN NOT NULL DEFAULT false;

CREATE INDEX idx_escola_usuario_arquivado ON escola (usuario_id, arquivado);
CREATE INDEX idx_turma_escola_arquivado ON turma (escola_id, arquivado);

COMMENT ON COLUMN escola.arquivado IS
    'Escola arquivada nao aparece nas listagens ativas; preserve suas turmas';
COMMENT ON COLUMN turma.arquivado IS
    'Turma arquivada nao aparece nas listagens ativas; preserve seus planos';
