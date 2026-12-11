-- =============================================================================
-- V11 - Corrige o CHECK de anos da habilidade
-- =============================================================================
-- A V9 criou ck_habilidade_anos com dois ramos:
--   (ano_inicial IS NULL AND ano_final IS NULL)
--   OR (ano_inicial BETWEEN 1 AND 9 AND ano_final BETWEEN 1 AND 9 ...)
--
-- Em SQL, um CHECK que resulta em NULL não é violado. Quando apenas um dos
-- anos era nulo, o primeiro ramo era falso e o segundo avaliava NULL, então o
-- PostgreSQL aceitava o registro (ano meio-nulo).
--
-- A V9 já foi publicada e não pode ser editada (checksum do Flyway). Esta
-- migração recria a constraint exigindo que os dois anos estejam preenchidos
-- no ramo válido.
-- =============================================================================

ALTER TABLE habilidade
    DROP CONSTRAINT ck_habilidade_anos;

ALTER TABLE habilidade
    ADD CONSTRAINT ck_habilidade_anos
    CHECK (
        (ano_inicial IS NULL AND ano_final IS NULL)
        OR (
            ano_inicial IS NOT NULL
            AND ano_final IS NOT NULL
            AND ano_inicial BETWEEN 1 AND 9
            AND ano_final BETWEEN 1 AND 9
            AND ano_final >= ano_inicial
        )
    );
