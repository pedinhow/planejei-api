-- =============================================================================
-- V19 - Integridade curricular: etapa/ano da turma e disciplinas selecionáveis
-- =============================================================================
-- Aditiva: preserva V1..V17 e não remove colunas nem dados.
-- A V18 continua reservada para a proposta de FKs RESTRICT registrada em
-- docs/modelo-de-dados.md §6; esta migration usa V19 para não colidir com ela.
--
-- anoSerie permanece como rótulo livre (decisão registrada). As colunas etapa
-- e ano são derivadas de forma conservadora: padrões não reconhecíveis ficam
-- nulos e, portanto, não entram na validação curricular do plano.
-- =============================================================================

ALTER TABLE turma
    ADD COLUMN etapa VARCHAR(50),
    ADD COLUMN ano INTEGER;

ALTER TABLE turma
    ADD CONSTRAINT ck_turma_ano CHECK (ano BETWEEN 1 AND 9);

COMMENT ON COLUMN turma.etapa IS
    'Etapa canônica (Educação Infantil, Ensino Fundamental ou Ensino Médio); nula quando ano_serie não é reconhecível';
COMMENT ON COLUMN turma.ano IS
    'Ano escolar de 1 a 9 derivado de ano_serie; nulo para Educação Infantil e turmas sem ano reconhecível';

-- Backfill conservador: só classifica padrões inequívocos de ano/série.
WITH classificadas AS (
    SELECT id,
           (regexp_match(lower(ano_serie), '([1-9])[^0-9]*ano'))[1]::integer AS ano
      FROM turma
     WHERE etapa IS NULL
       AND regexp_match(lower(ano_serie), '([1-9])[^0-9]*ano') IS NOT NULL
)
UPDATE turma t
   SET etapa = 'Ensino Fundamental',
       ano = c.ano
  FROM classificadas c
 WHERE c.id = t.id;

UPDATE turma
   SET etapa = 'Educação Infantil',
       ano = NULL
 WHERE etapa IS NULL
   AND (lower(ano_serie) LIKE '%infantil%'
        OR lower(ano_serie) ~ '(^|[^a-z])ei([^a-z]|$)');

UPDATE turma
   SET etapa = 'Ensino Médio',
       ano = NULL
 WHERE etapa IS NULL
   AND lower(ano_serie) LIKE '%médio%';

-- A V16 armazenou os nove componentes do EF com selecionavel = false, exceto
-- Português. A validação de etapa/ano/disciplina agora cobre todo o catálogo,
-- então os nove passam a ser opções válidas nos planos.
UPDATE disciplina SET selecionavel = true;

COMMENT ON COLUMN disciplina.selecionavel IS
    'Disciplina disponível como opção nos planos; desde V19 os nove componentes do catálogo do Ensino Fundamental estão ativos';
