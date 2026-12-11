-- =============================================================================
-- Planejei — inicialização do banco de dados (desenvolvimento)
-- =============================================================================
-- Execute with psql from this directory:
--   psql -h localhost -U postgres -f scripts/init-db.sql
-- Set a unique local role password when prompted.
--
-- Use a unique local password. Never reuse it in production.

\set ON_ERROR_STOP on

-- 1) Papel (usuário) da aplicação --------------------------------------------
SELECT NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'planejei') AS criar_papel \gset
\if :criar_papel
    CREATE ROLE planejei LOGIN;

\else
    \echo 'Papel "planejei" já existe; senha preservada.'
\endif
-- 2) Bancos de dados ----------------------------------------------------------
-- CREATE DATABASE não pode ser executado dentro de bloco DO/transação.
-- O \gexec executa o comando gerado pelo SELECT somente se o banco não existir.
SELECT 'CREATE DATABASE planejei OWNER planejei ENCODING ''UTF8'' TEMPLATE template0'
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'planejei')\gexec

SELECT 'CREATE DATABASE planejei_test OWNER planejei ENCODING ''UTF8'' TEMPLATE template0'
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'planejei_test')\gexec

-- 3) Confirmação --------------------------------------------------------------
\echo 'Bancos disponíveis:'
SELECT datname, pg_get_userbyid(datdba) AS owner
FROM pg_database
WHERE datname IN ('planejei', 'planejei_test')
ORDER BY datname;
