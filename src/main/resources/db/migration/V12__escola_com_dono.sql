-- =============================================================================
-- V12 — Escola com dono único
-- =============================================================================
-- Decisão de escopo: o Planejei é uma ferramenta de planejamento individual.
-- Cada escola pertence a um único professor. A tabela usuario_escola (N:N) é
-- substituída por escola.usuario_id (1:N).
--
-- Estratégia de preservação dos dados:
--   1. A migration aborta se houver escola sem vínculo ou com mais de um
--      vínculo. Nesses casos não existe dono determinístico e a decisão é
--      humana, não automática.
--   2. A migration aborta se houver plano cujo dono seja diferente do
--      professor vinculado à escola da turma. Isso evita deixar planos
--      visíveis, mas não editáveis, após a simplificação.
--   3. Com exatamente um vínculo por escola, o backfill copia esse vínculo
--      para escola.usuario_id. A informação de dono é preservada.
--   4. A tabela usuario_escola é removida somente depois do backfill.
--
-- Antes de aplicar: faça um pg_dump do banco. O Flyway Community não possui
-- undo; um rollback manual não restaura múltiplos vínculos originais.
-- =============================================================================

DO $$
DECLARE
    sem_vinculo   integer;
    com_multiplos integer;
BEGIN
    SELECT count(*) INTO sem_vinculo
    FROM escola e
    WHERE NOT EXISTS (
        SELECT 1
        FROM usuario_escola ue
        WHERE ue.escola_id = e.id
    );

    SELECT count(*) INTO com_multiplos
    FROM (
        SELECT ue.escola_id
        FROM usuario_escola ue
        GROUP BY ue.escola_id
        HAVING count(*) > 1
    ) escolas_compartilhadas;

    IF sem_vinculo > 0 OR com_multiplos > 0 THEN
        RAISE EXCEPTION
            'V12 abortada: % escola(s) sem vínculo e % escola(s) com múltiplos vínculos. Resolva os vínculos antes de migrar.',
            sem_vinculo, com_multiplos;
    END IF;
END $$;

DO $$
DECLARE
    planos_inconsistentes integer;
BEGIN
    SELECT count(*) INTO planos_inconsistentes
    FROM plano_de_aula p
    JOIN turma t ON t.id = p.turma_id
    JOIN usuario_escola ue ON ue.escola_id = t.escola_id
    WHERE p.usuario_id <> ue.usuario_id;

    IF planos_inconsistentes > 0 THEN
        RAISE EXCEPTION
            'V12 abortada: % plano(s) pertencem a professor diferente do dono da escola da turma.',
            planos_inconsistentes;
    END IF;
END $$;

ALTER TABLE escola ADD COLUMN usuario_id UUID;

UPDATE escola e
SET usuario_id = ue.usuario_id
FROM usuario_escola ue
WHERE ue.escola_id = e.id;

ALTER TABLE escola ALTER COLUMN usuario_id SET NOT NULL;

ALTER TABLE escola
    ADD CONSTRAINT fk_escola_usuario
    FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE RESTRICT;

CREATE INDEX idx_escola_usuario ON escola (usuario_id);

COMMENT ON COLUMN escola.usuario_id IS
    'Professor dono da escola; cada escola pertence a um único professor';
COMMENT ON TABLE escola IS
    'Escola do professor; cada escola pertence a um único professor';

DROP TABLE usuario_escola;
