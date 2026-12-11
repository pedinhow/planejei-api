-- =============================================================================
-- V1 — Criação da tabela de usuários
-- =============================================================================
-- O Flyway aplica este arquivo uma única vez e registra o resultado em
-- flyway_schema_history. A partir daqui, toda alteração de schema deve ser
-- feita por uma nova migração (V2, V3, ...). Nunca altere um arquivo já
-- aplicado: o Flyway valida o checksum e falha se o conteúdo mudar.
--
-- Convenções adotadas:
--   * nomes de tabelas e colunas em português, no singular;
--   * chaves primárias UUID geradas pelo banco (gen_random_uuid é nativo
--     desde o PostgreSQL 13);
--   * timestamps com fuso horário (TIMESTAMPTZ), gravados em UTC.
-- =============================================================================

CREATE TABLE usuario (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    nome          VARCHAR(150) NOT NULL,
    email         VARCHAR(255) NOT NULL,
    senha_hash    VARCHAR(100) NOT NULL,
    foto_url      VARCHAR(500),
    criado_em     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_usuario_email UNIQUE (email)
);

COMMENT ON TABLE  usuario               IS 'Professor usuário do Planejei';
COMMENT ON COLUMN usuario.senha_hash    IS 'Hash BCrypt da senha; nunca a senha em texto puro';
COMMENT ON COLUMN usuario.foto_url      IS 'URL opcional da foto de perfil';
