# Planejei API

Backend REST do aplicativo Planejei, desenvolvido como apoio ao planejamento pedagógico docente. O serviço centraliza autenticação, gestão de escolas, turmas e planos de aula, persistência relacional e consulta a dados curriculares usados pelo planejamento.

Este repositório contém somente o backend. O frontend é um cliente independente da API.

## Tecnologias

- Java 21
- Spring Boot 4.1.2
- Spring Security e JWT
- Spring Data JPA e Hibernate
- PostgreSQL 18
- Flyway
- Maven Wrapper 3.3.4
- Springdoc OpenAPI 3.2.0
- JaCoCo 0.8.13

## Pré-requisitos

- JDK 21
- PostgreSQL 18 (ou versão compatível com as migrations)
- Conexão de rede na primeira execução do Maven Wrapper, para baixar o Maven e dependências

## Banco de dados

A aplicação usa PostgreSQL. O Hibernate está configurado com ddl-auto=validate; o Flyway aplica as migrations versionadas ao iniciar a aplicação.

Para desenvolvimento local, crie um usuário e bancos próprios. O script scripts/init-db.sql cria planejei e planejei_test quando ainda não existem e solicita a senha local de forma interativa. Execute-o somente em uma instância local controlada:

    psql -h localhost -U postgres -f scripts/init-db.sql

As migrations do backend estão em src/main/resources/db/migration. Não aponte o perfil test para banco de desenvolvimento: a suíte pode aplicar migrations e gravar dados no banco configurado.

## Configuração

O arquivo .env.example documenta as variáveis; o Spring Boot não carrega .env automaticamente. Defina-as no shell ou na configuração de execução da IDE. Configure uma senha exclusiva para o banco e gere um segredo JWT de pelo menos 32 bytes, por exemplo com openssl rand -base64 32.

Variáveis principais:

| Variável | Uso |
| --- | --- |
| DB_URL | JDBC URL do banco de desenvolvimento |
| DB_USER, DB_PASSWORD | Credenciais do banco de desenvolvimento |
| TEST_DB_URL | JDBC URL de um banco de testes descartável e isolado |
| TEST_DB_USER, TEST_DB_PASSWORD | Credenciais do banco de testes |
| JWT_SECRET | Segredo HMAC usado para assinar JWTs |
| UPLOAD_DIR | Diretório local para materiais enviados |
| CORS_ORIGEM_WEB, CORS_ORIGEM_WEB_ALT | Origens permitidas para clientes web |
| MAIL_HOST, MAIL_PORT, MAIL_USERNAME, MAIL_PASSWORD | Configuração opcional de e-mail |
| FRONTEND_BASE_URL | URL usada nos links enviados por e-mail |

Os valores de .env.example são campos de exemplo. Preencha as senhas e o segredo localmente; não os publique. O diretório de uploads é local e não faz parte do repositório.

## Executar

No PowerShell, defina as variáveis de banco e o segredo JWT para sua instalação:

    $env:DB_URL = "jdbc:postgresql://localhost:5432/planejei"
    $env:DB_USER = "planejei"
    $env:DB_PASSWORD = "<senha-local>"
    $env:JWT_SECRET = "<segredo-com-pelo-menos-32-bytes>"
    .\mvnw.cmd spring-boot:run

O perfil padrão é dev. O backend funciona sem o frontend; use um cliente HTTP ou a interface Swagger para consumir a API.

## Testes

A suíte automatizada usa o perfil test e PostgreSQL. Antes de executá-la, crie e configure um banco de testes descartável, sem dados de desenvolvimento:

    $env:TEST_DB_URL = "jdbc:postgresql://localhost:5432/planejei_test"
    $env:TEST_DB_USER = "planejei"
    $env:TEST_DB_PASSWORD = "<senha-local>"
    .\mvnw.cmd test

Os testes integram a aplicação com o contexto Spring e o banco configurado, além de testes isolados com Mockito. A suíte não é um teste ponta a ponta do frontend. Gere o relatório JaCoCo com:

    .\mvnw.cmd verify

O relatório HTML, quando produzido pelo build, fica em target/site/jacoco/index.html. Os resultados devem ser obtidos na máquina e no banco isolado em que o comando for executado; este README não atribui métricas não verificadas nesta publicação.

## OpenAPI / Swagger

Com a aplicação em execução:

- Swagger UI: http://localhost:8080/swagger-ui.html
- Documento OpenAPI: http://localhost:8080/api-docs

## Arquitetura

A aplicação segue organização em camadas: controllers expõem os recursos HTTP; serviços concentram regras de aplicação; repositories usam Spring Data JPA para persistência. DTOs e mappers definem os contratos entre API e modelo de domínio. Configurações transversais cobrem segurança, auditoria, tratamento de erros e armazenamento local de materiais.

## Dados curriculares

Os arquivos e dados curriculares têm atribuição e termos próprios, descritos em src/main/resources/bncc/README.md. Essa atribuição se aplica aos dados curriculares indicados ali; ela não é uma licença do código-fonte deste repositório. Nenhuma licença para o código está sendo declarada nesta versão.

## Histórico da publicação

Esta cópia é publicada com histórico Git independente e contém o estado atual do diretório backend, inclusive alterações locais que fazem parte da versão do TCC. Arquivos de build, IDE, uploads locais, credenciais e documentos externos ao backend são excluídos.