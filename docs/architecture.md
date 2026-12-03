# Arquitetura e decisões — SGCA

Registro das decisões técnicas tomadas na implementação. Complementa o
[plano de implementação](SGCA-plano-de-implementacao.md).

## Stack (confirmada em 02/12/2026)

| Camada | Escolha |
|---|---|
| Backend | Java 21, Spring Boot 4.2, Maven (wrapper), Spring Data JPA, Flyway, Lombok |
| Banco | PostgreSQL (dev/testes: `postgres:17-alpine`; alinhar com a versão da VPS na fase 7) |
| Frontend | React 19 + TypeScript 7, Vite 8, Tailwind CSS 4, componentes no estilo shadcn/ui, TanStack Query, React Router 7 |
| Testes | JUnit 5 + Testcontainers (PostgreSQL real), MockMvc; Vitest + Testing Library |
| Lint | Backend: Spotless (palantir-java-format) + `javac -Xlint:all -Werror`. Frontend: oxlint + `tsc -b` |

## Organização do backend

Pacotes por **camada técnica** (padrão dos demais projetos do autor), sob `com.sgca`.
Todos os repositórios ficam juntos em `repository/`, todos os services em `service/`, e assim por diante:

```text
com/sgca/
├── config/        propriedades e inicialização (ex.: UsuarioInicialRunner)
├── controller/    endpoints REST
├── exception/     exceções de API
├── model/
│   ├── dto/       contratos de request/response
│   ├── entity/    entidades JPA
│   └── enums/     enums de domínio
├── repository/    Spring Data JPA
├── security/      Spring Security (SegurancaConfig, UsuarioAutenticado, UsuarioDetailsService)
├── service/       regras de negócio
└── utils/         utilitários sem estado
```

### Nomenclatura

- Classes, campos e métodos em **português** (`NivelAmeaca`, `NivelAmeacaRepository`, `MetodologiaService.buscarAtual()`).
  Sufixos técnicos do framework continuam em inglês: `Repository`, `Service`, `Controller`, `Config`, `Response`, `Runner`.
- JSON da API usa os mesmos nomes dos campos Java (português), sem `@JsonProperty`. Tabelas/colunas e URLs continuam em inglês
  (mapeamento por `@Table`/`@Column`).
- Um tipo por arquivo: nada de records/classes aninhados.
- Constantes de enum em português (`StatusMetodologia.ATIVA`, `TipoClassificacao.ABSOLUTA`), gravadas por nome
  (`@Enumerated(EnumType.STRING)`) e expostas assim no JSON.
- Códigos de dados da metodologia (`DRAGON`, `IMPACT`, `TECHNOLOGY`…) são registros do banco, não enums Java.

Pastas previstas no padrão mas ainda sem uso (`infrastructure/`, `integration/`, `job/`) serão criadas
quando houver conteúdo — ex.: `integration/` para o provedor de LLM (fase 3) e o cliente do Jira (fase 6).

### Lombok

Usar **Lombok** para eliminar boilerplate no backend:

- Entidades JPA: `@Getter` e `@NoArgsConstructor(access = AccessLevel.PROTECTED)`; `@Setter` só nos campos que realmente mudam. Não usar `@Data` nem `@EqualsAndHashCode`/`@ToString` gerados em entidades (relacionamentos lazy e identidade JPA).
- Beans Spring (services, controllers, runners): `@RequiredArgsConstructor` com campos `private final` para injeção por construtor.
- Logs: `@Slf4j`.
- DTOs continuam como `record` (já são imutáveis e concisos; Lombok não é necessário).

## Autenticação

- **Sessão + senha** no Spring Security. Cookie `SGCA_SESSION` (HttpOnly, SameSite=Lax, Secure fora do perfil `local`), expira após 8h de inatividade.
- Senhas com `DelegatingPasswordEncoder` (bcrypt). Logins normalizados para minúsculas.
- **Sem cadastro público.** Usuários são criados pelo bootstrap (`SGCA_BOOTSTRAP_USERNAME/PASSWORD`), que só cria se não existir e nunca sobrescreve a senha.
- **CSRF no padrão SPA** (`csrf.spa()`): cookie `XSRF-TOKEN` legível pelo JS, reenviado em `X-XSRF-TOKEN` em toda requisição mutável, inclusive login e logout. `GET /api/v1/auth/csrf` força a emissão do cookie.
- Endpoints: `POST /api/v1/auth/login` (form-urlencoded `username`, `password` → 204/401), `POST /api/v1/auth/logout` (204), `GET /api/v1/auth/me`.
- Respostas da API: 401 sem sessão (sem redirect), erros no formato Problem Details (RFC 9457).
- Sessões ficam em memória: reiniciar o backend desloga os operadores. Aceitável para o MVP (instância única).

## Isolamento por usuário

A identidade vem **exclusivamente** do `UsuarioAutenticado` da sessão (`@AuthenticationPrincipal`).
A partir da fase 2, toda consulta de ameaça/avaliação deve filtrar por `owner_id = usuarioAutenticado.getId()`
no próprio repositório; recurso de outro operador responde 404 (`RecursoNaoEncontradoException`), sem revelar existência.

## Banco de dados

- Migrations Flyway em `backend/src/main/resources/db/migration`; `ddl-auto=validate` (Hibernate nunca altera o schema).
- UUIDs (`gen_random_uuid()`), `timestamptz`, constraints nomeadas (`_uk`, `_ck`, `_ux`).
- N metodologias (`methodology`), globais e não personalizáveis por usuário; cada uma com versões em `methodology_version` (no máximo uma `ATIVA` por metodologia), `threat_level`, `attribute_definition`, `methodology_option` (contenção, comportamento, estado) e `domain` (global).
- `threat_level` e `attribute_definition` têm `unique (methodology_version_id, id)` para que as tabelas da fase 2 usem FKs compostas e garantam que níveis/atributos pertencem à metodologia da avaliação.
- Entidades de metodologia são `@Immutable` na aplicação: o catálogo só muda via migration.

## Perfis e configuração

| Ambiente | Como conecta |
|---|---|
| `local` | `application-local.yml` → PostgreSQL de `deploy/compose.dev.yml` (porta 5433, credenciais apenas locais) |
| Testes | Testcontainers (`@ServiceConnection`), banco vazio a cada execução |
| Produção | Variáveis `SPRING_DATASOURCE_URL/USERNAME/PASSWORD`; sem valores padrão |

## Health check

`GET /actuator/health` público, sem detalhes; probes `/actuator/health/liveness` e `/readiness`. Nenhum outro endpoint do actuator é exposto.

## Pendências conhecidas

- Sem limitação de tentativas de login (rate limit) — avaliar antes da publicação (fase 7), possivelmente no proxy reverso.
- Sem tela/CLI para gerenciar usuários além do bootstrap.
- OpenAPI ainda não gerado (previsto quando houver os contratos da fase 2).
- Versão do PostgreSQL da VPS não verificada (fase 0).
