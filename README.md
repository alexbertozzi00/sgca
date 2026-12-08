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

# 3. Frontend em http://localhost:5173 (encaminha /api, /actuator e /mcp ao backend)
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
| POST | `/mcp` | `Authorization: Bearer sgca_…` — servidor MCP (Streamable HTTP sem estado); sem sessão nem CSRF; cookie de sessão não autentica aqui |

## Acesso por agentes de IA (MCP)

O backend expõe um servidor [MCP](https://modelcontextprotocol.io) em `POST /mcp` (Streamable HTTP sem estado) para
um Claude externo (Claude Code, Claude Desktop) cadastrar e classificar ameaças em nome do operador. Ferramentas:

| Ferramenta | O que faz |
|---|---|
| `obter_metodologia` | Versão vigente da SGCA: catálogo (classes, atributos com âncoras, opções, domínios) em JSON e a especificação completa em markdown (regras e casos de calibração) |
| `registrar_ameaca` | Cria a ameaça e a primeira avaliação com origem `AGENTE_IA`, em nome do dono do token, guardando o token usado. Responde com as classes (`DRAGON (Dragão, 7/10)`) e o link do dossiê |

Na interface, essas avaliações levam o selo **Agente de IA** (dossiê e central de ameaças), e o dossiê mostra o nome
do token com que foram gravadas ("via Claude Code"); revogado o token, fica só o selo.

**1. Crie um token pessoal** na tela **Acesso por IA** (menu do usuário, no canto superior direito). O token aparece
uma única vez, junto com o comando `claude mcp add` pronto para copiar; a mesma tela lista os tokens (prefixo,
criação, último uso) e os revoga. O endereço do MCP no comando é a origem do frontend + `/mcp`: em dev, o Vite
encaminha `/mcp` ao backend (`frontend/vite.config.ts`).

Alternativa pela API (só com sessão), com o backend rodando, no Git Bash:

```bash
curl -s -c jar.txt -b jar.txt http://localhost:8080/api/v1/auth/csrf > /dev/null
XSRF=$(grep XSRF-TOKEN jar.txt | awk '{print $7}')
curl -s -c jar.txt -b jar.txt -H "X-XSRF-TOKEN: $XSRF"   --data-urlencode 'username=admin' --data-urlencode 'password=sua-senha' http://localhost:8080/api/v1/auth/login
XSRF=$(grep XSRF-TOKEN jar.txt | awk '{print $7}')
curl -s -b jar.txt -H "X-XSRF-TOKEN: $XSRF" -H 'Content-Type: application/json'   -d '{"nome": "Claude Code"}' http://localhost:8080/api/v1/access-tokens
rm jar.txt
```

O campo `token` (`sgca_…`) aparece **só nessa resposta**; guarde-o como uma senha. Revogue com
`DELETE /api/v1/access-tokens/{id}`.

**2. Conecte o Claude Code:**

```bash
claude mcp add --transport http sgca http://localhost:5173/mcp   --header "Authorization: Bearer sgca_..."
claude mcp list   # deve mostrar sgca conectado; dentro do Claude Code, use /mcp
```

(Esse é o comando que a tela gera em dev; com o frontend fora do ar, aponte direto para `http://localhost:8080/mcp`.)
Sem `--scope`, o servidor fica só no projeto atual; `--scope user` o disponibiliza em todos. Não grave o token num
`.mcp.json` versionado (use `"Authorization": "Bearer ${SGCA_TOKEN}"` com uma variável de ambiente).

**Configuração:** `SGCA_URL_PUBLICA` (padrão `http://localhost:5173`) é o endereço do frontend usado nos links do
dossiê devolvidos pelo MCP. As especificações em `docs/methodology/*.md` entram no jar pelo build (`maven-resources-plugin`),
e `obter_metodologia` as serve do classpath.
