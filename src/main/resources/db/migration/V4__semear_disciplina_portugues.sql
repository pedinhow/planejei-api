-- =============================================================================
-- V4 — Disciplina inicial
-- =============================================================================
-- A primeira versão do Planejei trabalha apenas com Português. O ON CONFLICT
-- torna a migração idempotente caso a linha já exista.
-- =============================================================================

INSERT INTO disciplina (nome)
VALUES ('Português')
ON CONFLICT (nome) DO NOTHING;
