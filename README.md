# SGCA — Sistema Geral de Classificação de Ameaças

Aplicação web para registrar, classificar e acompanhar ameaças.
Plano: [docs/SGCA-plano-de-implementacao.md](docs/SGCA-plano-de-implementacao.md) ·
Decisões técnicas: [docs/architecture.md](docs/architecture.md) ·
Metodologia: [docs/methodology/sgca-v0.2.md](docs/methodology/sgca-v0.2.md) (vigente; a
[v0.1](docs/methodology/sgca-v0.1.md) continua valendo para as avaliações feitas nela)

## Estrutura

```text
backend/    API Spring Boot (Java 21, Maven)
frontend/   SPA React + TypeScript (Vite)
deploy/     compose.dev.yml (PostgreSQL local)
docs/       metodologia e arquitetura
```

## Pré-requisitos

- JDK 21
- Node.js 24+
- Docker (PostgreSQL local e testes de integração com Testcontainers)

## Execução local

```bash
# 1. PostgreSQL descartável (porta 5433 em loopback)
docker compose -f deploy/compose.dev.yml up -d

# 2. Backend em http://localhost:8080 — migrations aplicadas na inicialização
cd backend
SPRING_PROFILES_ACTIVE=local \
SGCA_BOOTSTRAP_USERNAME=admin \
SGCA_BOOTSTRAP_PASSWORD='escolha-uma-senha-longa' \
./mvnw spring-boot:run

# 3. Frontend em http://localhost:5173 (encaminha /api ao backend)
cd frontend
npm install
npm run dev
```

No PowerShell, defina as variáveis com `$env:SPRING_PROFILES_ACTIVE='local'` etc. e use `.\mvnw.cmd`.

O usuário de bootstrap só é criado se ainda não existir (senha com no mínimo 12 caracteres);
depois disso as variáveis `SGCA_BOOTSTRAP_*` podem ser removidas. Não há cadastro público.

Alternativa sem compose: `./mvnw spring-boot:test-run` sobe o backend com um PostgreSQL em container
(Testcontainers), descartado ao encerrar.

Para recriar o banco local do zero: `docker compose -f deploy/compose.dev.yml down -v`. Enquanto o projeto não for
publicado, as migrations podem ser reescritas; após um pull que altere migrations já aplicadas, recrie o banco local.

## Testes, lint e build

```bash
cd backend && ./mvnw verify        # testes (Testcontainers) + Spotless + build
cd backend && ./mvnw spotless:apply # corrige formatação Java/SQL/YAML

cd frontend && npm run check        # oxlint + vitest + tsc + vite build
```

> **Windows com Smart App Control / App Control ativo:** o binário nativo do oxlint pode ser
> bloqueado pelo sistema. Nesse caso, rode o lint em container:
> `docker run --rm -v "$(pwd -W):/src:ro" node:24-alpine sh -c "mkdir /w && cp -r /src/src /src/.oxlintrc.json /w/ && cd /w && npm i -s --no-save oxlint && npx oxlint --deny-warnings src"`
> (Git Bash, a partir de `frontend/`).

## API

| Método | Endpoint | Autenticação |
|---|---|---|
| GET | `/actuator/health` | pública |
| GET | `/api/v1/auth/csrf` | pública — emite o cookie `XSRF-TOKEN` |
| POST | `/api/v1/auth/login` | form `username`, `password` + header `X-XSRF-TOKEN` |
| POST | `/api/v1/auth/logout` | sessão + CSRF |
| GET | `/api/v1/auth/me` | sessão |
| GET | `/api/v1/methodologies` | sessão |
| GET | `/api/v1/methodologies/{codigo}` | sessão |
| GET | `/api/v1/methodologies/{codigo}/versions/{versao}` | sessão |
| GET | `/api/v1/threats` | sessão — ameaças do operador |
| POST | `/api/v1/threats` | sessão + CSRF — ameaça com a primeira avaliação (201) |
| GET | `/api/v1/threats/{id}` | sessão — dossiê com a avaliação atual (404 se for de outro operador) |
| GET | `/api/v1/threats?arquivadas=true` | sessão — ameaças arquivadas |
| PUT | `/api/v1/threats/{id}` | sessão + CSRF — edita a identificação (409 se arquivada) |
| POST | `/api/v1/threats/{id}/assessments` | sessão + CSRF — reavaliação: nova avaliação atual (201; 409 se arquivada) |
| POST | `/api/v1/threats/{id}/archive` | sessão + CSRF — arquiva |
| POST | `/api/v1/threats/{id}/restore` | sessão + CSRF — restaura |
| DELETE | `/api/v1/threats/{id}` | sessão + CSRF — exclui definitivamente com as avaliações (204; 409 se não arquivada) |
| GET | `/api/v1/access-tokens` | sessão — tokens pessoais do operador (sem o valor do token) |
| POST | `/api/v1/access-tokens` | sessão + CSRF — `{"nome": "..."}` cria um token `sgca_…`, exibido só nesta resposta (201) |
| DELETE | `/api/v1/access-tokens/{id}` | sessão + CSRF — revoga o token (204) |
| * | `/mcp/**` | `Authorization: Bearer sgca_…` — sem sessão nem CSRF; cookie de sessão não autentica aqui |
