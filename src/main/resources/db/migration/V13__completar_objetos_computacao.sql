-- =============================================================================
-- V13 — Completar objetos de conhecimento de Computação (Ensino Fundamental)
-- =============================================================================
-- A V10 inseriu somente os objetos referenciados diretamente por habilidades.
-- Quatro objetos que a BNCC Computação apresenta como agrupadores ficaram de
-- fora: Programação, Estratégias de solução de problemas, Armazenamento e
-- Transmissão de dados e Sistemas distribuídos e internet. A V10 também não
-- preencheu o eixo dos objetos de Computação.
--
-- Esta migração:
--   1. insere os quatro objetos ausentes, sem vínculo com habilidades, pois a
--      modelagem atual não representa a hierarquia pai/filho (pendência D6);
--   2. preenche o eixo dos 59 objetos de Computação do Ensino Fundamental,
--      conforme as tabelas da BNCC Computação;
--   3. não altera habilidades, vínculos ou objetos de outras etapas.
--
-- Fonte: BNCC Computação na Educação Básica (anexo ao Parecer CNE/CEB
-- 2/2022), conferida com backend/src/main/resources/bncc/computacao.json.
-- =============================================================================

-- 1. Objetos agrupadores ausentes na V10
INSERT INTO objeto_conhecimento (id, disciplina_id, tipo, etapa, eixo, nome)
VALUES
    ('771d8d25-540e-5a73-9dd7-3b04640cb60e'::uuid, NULL, 'COMPUTACAO', 'Ensino Fundamental', 'Mundo Digital', 'Armazenamento e Transmissão de dados'),
    ('eeff75fb-930c-583e-9c99-e5cab294ea0f'::uuid, NULL, 'COMPUTACAO', 'Ensino Fundamental', 'Pensamento Computacional', 'Estratégias de solução de problemas'),
    ('f5dd095f-bd37-5383-be9d-55de58b68cae'::uuid, NULL, 'COMPUTACAO', 'Ensino Fundamental', 'Pensamento Computacional', 'Programação'),
    ('64294aae-9993-5f67-b398-1d4eaad8f1fc'::uuid, NULL, 'COMPUTACAO', 'Ensino Fundamental', 'Mundo Digital', 'Sistemas distribuídos e internet')
ON CONFLICT DO NOTHING;

-- 2. Eixo de cada objeto de Computação, conforme a BNCC Computação
UPDATE objeto_conhecimento
SET eixo = 'Pensamento Computacional',
    atualizado_em = now()
WHERE tipo = 'COMPUTACAO'
  AND etapa = 'Ensino Fundamental'
  AND nome IN (
      'Algoritmos',
      'Algoritmos clássicos',
      'Algoritmos com repetições condicionais simples',
      'Algoritmos com repetições simples',
      'Algoritmos com repetições simples e aninhadas',
      'Algoritmos com seleção condicional',
      'Análise de programas',
      'Autômatos e linguagens baseadas em eventos',
      'Conceituação de Algoritmos',
      'Decomposição',
      'Estratégias de solução de problemas',
      'Generalização',
      'Linguagem de Programação',
      'Listas e grafos',
      'Lógica computacional',
      'Matrizes e registros',
      'Modelagem de objetos',
      'Organização de objetos',
      'Organização e representação da informação',
      'Programação',
      'Programação com listas e recursão',
      'Programação usando grafos e árvores',
      'Programação usando registros e matrizes',
      'Projetos com programação',
      'Propriedades de grafos',
      'Reúso',
      'Tipos de dados'
  );

UPDATE objeto_conhecimento
SET eixo = 'Mundo Digital',
    atualizado_em = now()
WHERE tipo = 'COMPUTACAO'
  AND etapa = 'Ensino Fundamental'
  AND nome IN (
      'Armazenamento de dados',
      'Armazenamento e Transmissão de dados',
      'Arquitetura de computadores',
      'Codificação da informação',
      'Funcionamento de dispositivos computacionais',
      'Fundamentos de Segurança Cibernética',
      'Fundamentos de sistemas distribuídos',
      'Fundamentos de transmissão de dados',
      'Gestão de dados',
      'Hardware e software',
      'Instrução de máquina',
      'Interface física',
      'Internet',
      'Protocolos de comunicação em redes',
      'Segurança cibernética',
      'Sistema Operacional',
      'Sistemas distribuídos e internet'
  );

UPDATE objeto_conhecimento
SET eixo = 'Cultura Digital',
    atualizado_em = now()
WHERE tipo = 'COMPUTACAO'
  AND etapa = 'Ensino Fundamental'
  AND nome IN (
      'Autoria em meio digital',
      'Cyberbullying',
      'Impactos da tecnologia digital',
      'Produção Digital',
      'Qualidade da informação',
      'Redes sociais e segurança da informação',
      'Segurança e responsabilidade no uso da tecnologia',
      'Segurança e responsabilidade no uso da tecnologia computacional',
      'Segurança e responsabilidade no uso de tecnologia computacional',
      'Segurança em ambientes virtuais',
      'Tecnologia digital e sociedade',
      'Tecnologia digital e sustentabilidade',
      'Uso crítico das mídias digitais',
      'Uso de artefatos computacionais',
      'Uso de tecnologias computacionais'
  );
