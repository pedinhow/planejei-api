-- =============================================================================
-- V9 - Ano e campo/prática na habilidade
-- =============================================================================
-- A BNCC organiza as habilidades por ano (ou bloco de anos) e, em Língua
-- Portuguesa, por campo de atuação e prática de linguagem. Essas informações
-- pertencem à habilidade, não ao objeto de conhecimento: um mesmo objeto pode
-- ser mobilizado por habilidades de anos e práticas diferentes.
--
-- As colunas ficam anuláveis para não quebrar dados criados antes da carga
-- (testes e registros manuais). A carga oficial preenche todas elas.
-- =============================================================================

ALTER TABLE habilidade
    ADD COLUMN ano_inicial INTEGER,
    ADD COLUMN ano_final   INTEGER,
    ADD COLUMN campo_atuacao     VARCHAR(150),
    ADD COLUMN pratica_linguagem VARCHAR(150);

ALTER TABLE habilidade
    ADD CONSTRAINT ck_habilidade_anos
    CHECK (
        (ano_inicial IS NULL AND ano_final IS NULL)
        OR (
            ano_inicial BETWEEN 1 AND 9
            AND ano_final BETWEEN 1 AND 9
            AND ano_final >= ano_inicial
        )
    );

CREATE INDEX idx_habilidade_anos
    ON habilidade (ano_inicial, ano_final);

COMMENT ON COLUMN habilidade.ano_inicial IS
    'Primeiro ano do Ensino Fundamental a que a habilidade se aplica';
COMMENT ON COLUMN habilidade.ano_final IS
    'Último ano do Ensino Fundamental a que a habilidade se aplica';
COMMENT ON COLUMN habilidade.campo_atuacao IS
    'Campo de atuação de Língua Portuguesa (nulo nas demais situações)';
COMMENT ON COLUMN habilidade.pratica_linguagem IS
    'Prática de linguagem de Língua Portuguesa (nula nas demais situações)';
