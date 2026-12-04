# Guia de arquitetura e padrões de código

Modelo reutilizável extraído do SGCA. Descreve a stack, a organização e as convenções adotadas, de forma
genérica, para servir de ponto de partida em novos projetos (SPA React + API Spring Boot + PostgreSQL).

Nos exemplos, troque `<app>` pelo nome do projeto (ex.: `sgca`), `com.<app>` pelo pacote base e `Pedido` pelas
entidades do seu domínio.

---

## 1. Princípios

1. **Solução mais simples que resolve o problema.** Nada de camadas de compatibilidade, conversores genéricos,
   classes base abstratas ou interfaces de mapeamento “para o futuro”. Abstração só quando remove duplicação real
   ou risco concreto.
2. **Enquanto o projeto não foi publicado, mude a fonte em vez de contornar.** Migrations, contratos de API e nomes
   podem ser reescritos livremente até o primeiro deploy com dados reais. Depois disso, apenas migrations novas.
3. **Desconhecido é `null`, nunca zero ou string vazia.** Texto em branco vira `null` no backend, e o frontend
   mostra “não informado” em vez de inventar um valor.
4. **Segurança por padrão.** Tudo exige autenticação, exceto o que for liberado explicitamente. A identidade vem
   sempre da sessão, nunca de um ID enviado pelo cliente.
5. **Incrementos verticais pequenos.** Cada fase entrega backend + frontend + testes de um fluxo completo, com
   critério de aceite verificável.
6. **Decisões registradas.** O que foi decidido (e por quê) vai para `docs/architecture.md` no mesmo PR do código.

---

## 2. Stack

| Camada | Escolha |
|---|---|
| Backend | Java 21, Spring Boot 4.x, Maven Wrapper, Spring Web MVC, Spring Data JPA, Spring Security, Bean Validation, Flyway, Lombok, Actuator |
| Banco | PostgreSQL (dev e testes com `postgres:17-alpine`; alinhar com a versão de produção) |
| Frontend | React 19 + TypeScript, Vite, Tailwind CSS 4, componentes no estilo shadcn/ui (Radix + CVA), TanStack Query, React Router 7, lucide-react |
| Testes | JUnit 5 + Testcontainers (PostgreSQL real) + MockMvc; Vitest + Testing Library + jsdom |
| Qualidade | Backend: Spotless (palantir-java-format) + `javac -Xlint:all -Werror`. Frontend: oxlint + `tsc -b` |

---

## 3. Estrutura do repositório

```text
.
├── backend/                 API Spring Boot (Maven Wrapper)
├── frontend/                SPA React + Vite
├── deploy/
│   └── compose.dev.yml      PostgreSQL descartável para desenvolvimento (não é o compose de produção)
├── docs/
│   ├── <app>-plano-de-implementacao.md   plano por fases, com critérios de aceite e checkboxes
│   └── architecture.md                    decisões técnicas tomadas (atualizado a cada fase)
├── .env.example             variáveis documentadas, sem valores reais
├── .env                     valores locais (gitignored)
├── .gitattributes           `* text=auto eol=lf`; `*.cmd`/`*.bat` com CRLF; binários marcados
└── README.md                como executar, testar, lintar; resumo da API
```

---

## 4. Backend

### 4.1. Pacotes por camada técnica

Organizar por **camada**, não por feature: todos os controllers juntos, todos os services juntos, etc.

```text
com/<app>/
├── <App>Application.java
├── config/          @ConfigurationProperties, ApplicationRunners de inicialização
├── controller/      endpoints REST
├── exception/       exceções de API (estendem ResponseStatusException)
├── model/
│   ├── dto/         records de request/response
│   ├── entity/      entidades JPA
│   └── enums/       enums de domínio
├── repository/      interfaces Spring Data JPA
├── security/        SecurityFilterChain, UserDetails, UserDetailsService
├── service/         regras de negócio e transações
└── utils/           funções puras e sem estado (classes final com construtor privado)
```

Pastas opcionais (`integration/` para clientes de APIs externas, `infrastructure/`, `job/`) só são criadas quando
tiverem conteúdo.

### 4.2. Nomenclatura

- **Português** em classes, campos, métodos, variáveis, enums, tabelas, colunas, constraints e nomes de migration
  (`Pedido`, `PedidoService.buscarAtual()`, `StatusPedido.ATIVO`, `pedido.criado_em`, `V2__criar_pedido.sql`).
- Sufixos técnicos do framework continuam em inglês: `Controller`, `Service`, `Repository`, `Config`, `Request`,
  `Response`, `Dto`, `Runner`, `Properties`, `Exception`, `Utils`.
- **URLs da API em inglês**, versionadas: `/api/v1/orders`, `/api/v1/auth/login`.
- O JSON usa os mesmos nomes dos campos Java (português, camelCase). **Sem `@JsonProperty`.**
- Colunas são o snake_case dos campos Java, então a naming strategy padrão do Spring resolve o mapeamento:
  **sem `@Table` e sem `@Column(name = …)`**. (Exceção: `@JoinTable`/`@JoinColumn` de relacionamentos.)
- Enums gravados por nome (`@Enumerated(EnumType.STRING)`) e expostos por nome no JSON, sem conversores.
- Dados de catálogo (códigos de registros semeados no banco) são **dados**, não enums Java.

### 4.3. Um tipo por arquivo

Nunca declarar records, classes ou enums aninhados. Cada DTO, enum ou helper tem seu próprio arquivo no pacote
correto (`model/dto/ItemPedidoDto.java`, não um record dentro de `PedidoResponse`).

### 4.4. Lombok

| Onde | Como |
|---|---|
| Entidades JPA | `@Getter` + `@NoArgsConstructor(access = AccessLevel.PROTECTED)`; `@Setter` só nos campos que realmente mudam. **Nunca** `@Data`, `@EqualsAndHashCode` ou `@ToString` gerados (lazy loading e identidade JPA). |
| Beans Spring | `@RequiredArgsConstructor` com campos `private final` (injeção por construtor, sem `@Autowired`). |
| Logs | `@Slf4j`. Nunca logar senha, token, prompt ou dado sensível. |
| DTOs | `record` puro, sem Lombok. |

Configurar o Lombok em `annotationProcessorPaths` do `maven-compiler-plugin`.

### 4.5. Entidades

```java
/** Pedido de um usuário. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID proprietarioId;
    private String titulo;
    private OffsetDateTime criadoEm;
    private OffsetDateTime atualizadoEm;
    private OffsetDateTime arquivadoEm;

    public Pedido(UUID proprietarioId, String titulo) {
        this.proprietarioId = proprietarioId;
        this.titulo = titulo;
        this.criadoEm = agora();
        this.atualizadoEm = this.criadoEm;
    }

    /** Precisão de microssegundos, a mesma do PostgreSQL. */
    private static OffsetDateTime agora() {
        return OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }
}
```

- IDs `UUID`; datas `OffsetDateTime` em UTC truncadas para microssegundos (evita diferenças após o round-trip no banco).
- Construtor público com os campos obrigatórios; o estado inicial é montado no construtor.
- Registros que nunca mudam após gravados (catálogos semeados por migration, históricos/snapshots) recebem
  `@Immutable`. Correção = novo registro.
- Coleções de valor dependentes do pai: `@ElementCollection` de `@Embeddable`, em vez de entidade própria.
- Soft delete com `arquivadoEm` quando fizer sentido.

### 4.6. DTOs

```java
/** Novo pedido. */
public record NovoPedidoRequest(
        @NotBlank @Size(max = 200) String titulo,
        @Size(max = 10000) String descricao,
        @Size(max = 20) List<@NotBlank @Size(max = 40) String> categorias,
        @NotNull @Valid NovoItemRequest item) {}
```

- `XxxRequest` para entrada, `XxxResponse` para a resposta principal, `XxxDto` para partes/listagens (`PedidoResumoDto`).
- Bean Validation nos records (`@NotBlank`, `@Size`, `@NotNull`, `@Valid` em objetos aninhados).
- Validações que dependem do banco (códigos existentes, faixas definidas em catálogo) ficam no service.
- Javadoc curto de uma linha explicando semântica não óbvia (ex.: “`null` = desconhecido”).

### 4.7. Repositories

```java
/** Toda consulta filtra pelo proprietário: pedido de outro usuário é tratado como inexistente. */
public interface PedidoRepository extends JpaRepository<Pedido, UUID> {

    Optional<Pedido> findByIdAndProprietarioId(UUID id, UUID proprietarioId);

    List<Pedido> findByProprietarioIdAndArquivadoEmIsNullOrderByCriadoEmDesc(UUID proprietarioId);
}
```

Preferir métodos derivados do Spring Data; `@Query` só quando o nome ficar ilegível ou a consulta não for expressável.

### 4.8. Services

```java
/** Pedidos do usuário autenticado. O proprietário vem sempre da sessão, nunca do cliente. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class PedidoService {

    private final PedidoRepository pedidoRepository;

    public List<PedidoResumoDto> listar(UUID usuarioId) { … }

    @Transactional
    public PedidoResponse criar(UUID usuarioId, NovoPedidoRequest request) {
        Pedido pedido = pedidoRepository.save(new Pedido(usuarioId, limpar(request.titulo())));
        return paraResposta(pedido);
    }

    public PedidoResponse buscar(UUID usuarioId, UUID id) {
        Pedido pedido = pedidoRepository
                .findByIdAndProprietarioId(id, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pedido não encontrado."));
        return paraResposta(pedido);
    }

    private static PedidoResponse paraResposta(Pedido pedido) { … }
}
```

- `@Transactional(readOnly = true)` na classe; `@Transactional` nos métodos que escrevem.
- Operações compostas (pai + filhos) gravadas na mesma transação.
- Conversão entidade → DTO em métodos privados `paraResposta(...)` no próprio service. Sem MapStruct nem mappers
  separados enquanto não houver duplicação real.
- Textos livres normalizados com um utilitário (`TextoUtils.limpar`: `strip()` e branco → `null`).
- O service recebe o `usuarioId` como parâmetro; nunca lê o `SecurityContext` diretamente.

### 4.9. Controllers

```java
@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class PedidoController {

    private final PedidoService pedidoService;

    @PostMapping
    public ResponseEntity<PedidoResponse> criar(
            @AuthenticationPrincipal UsuarioAutenticado usuario, @Valid @RequestBody NovoPedidoRequest request) {
        PedidoResponse criado = pedidoService.criar(usuario.getId(), request);
        return ResponseEntity.created(URI.create("/api/v1/orders/" + criado.id())).body(criado);
    }

    @GetMapping("/{id}")
    public PedidoResponse buscar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        return pedidoService.buscar(usuario.getId(), id);
    }
}
```

- Controllers finos: extraem o usuário da sessão, validam com `@Valid` e delegam ao service.
- `POST` de criação responde `201 Created` com `Location`.
- Retornar o DTO diretamente quando a resposta é `200`.

### 4.10. Erros (Problem Details, RFC 9457)

- `spring.mvc.problemdetails.enabled: true`; `server.error.include-stacktrace/include-message: never`.
- Exceções de negócio estendem `ResponseStatusException` (uma por arquivo), sem `@ControllerAdvice` enquanto não
  houver necessidade:

```java
/** Recurso inexistente ou não pertencente ao usuário autenticado (ambos respondem 404). */
public class RecursoNaoEncontradoException extends ResponseStatusException {
    public RecursoNaoEncontradoException(String detalhe) {
        super(HttpStatus.NOT_FOUND, detalhe);
    }
}
```

- `RequisicaoInvalidaException` → 400 para violação de regra de negócio.
- Mensagens (`detail`) em português, pensadas para serem exibidas ao usuário.
- **Recurso de outro usuário responde 404**, nunca 403: não revela a existência.

### 4.11. Autenticação e segurança

Modelo para SPA servida na mesma origem da API (o proxy do Vite em dev, o proxy reverso em produção):

- **Sessão + senha** com Spring Security. Cookie de sessão nomeado (`<APP>_SESSION`), `HttpOnly`, `SameSite=Lax`,
  `Secure` fora do perfil local, timeout de inatividade (ex.: 8h).
- **CSRF no padrão SPA**: `csrf(csrf -> csrf.spa())`. O backend emite o cookie `XSRF-TOKEN` (legível pelo JS); o
  frontend reenvia o valor em `X-XSRF-TOKEN` em toda requisição mutável, **inclusive login e logout**.
  `GET /api/v1/auth/csrf` (público) força a emissão do cookie.
- Endpoints de auth:
  - `POST /api/v1/auth/login` (form-urlencoded `username`, `password`) → `204` ou `401` em Problem Details;
  - `POST /api/v1/auth/logout` → `204`, apaga o cookie de sessão;
  - `GET /api/v1/auth/me` → usuário atual.
- API nunca redireciona: sem sessão → `401` (`HttpStatusEntryPoint`); `requestCache` e `httpBasic` desabilitados.
- Senhas com `PasswordEncoderFactories.createDelegatingPasswordEncoder()` (bcrypt). Logins normalizados em minúsculas.
- Liberar explicitamente só o necessário (`/actuator/health/**`, `/api/v1/auth/csrf`); o resto é `authenticated()`.
- `UserDetails` próprio (`UsuarioAutenticado`, `Serializable`, apaga o hash em `eraseCredentials`) expondo o `id`.
  Esse `id` é **a única fonte confiável** para propriedade de recursos.
- **Sem cadastro público**: usuário inicial criado por um `ApplicationRunner` a partir de variáveis de ambiente
  (`<APP>_BOOTSTRAP_USERNAME/PASSWORD/DISPLAY_NAME`), que só cria se não existir, nunca sobrescreve senha e exige
  tamanho mínimo.

### 4.12. Isolamento por usuário

- Toda tabela de recurso do usuário tem `proprietario_id`.
- Todo acesso passa por um método de repository que filtra por `proprietarioId`
  (`findByIdAndProprietarioId`). Recursos filhos são lidos a partir de um pai já autorizado.
- Testes de integração cobrem explicitamente “outro usuário recebe 404”.

### 4.13. Banco de dados e Flyway

- Migrations em `src/main/resources/db/migration`, nomes em português: `V1__criar_usuario.sql`,
  `V2__criar_catalogo.sql`, `V3__semear_catalogo_v0_1.sql`.
- `spring.jpa.hibernate.ddl-auto: validate`: o Hibernate nunca altera o schema. `spring.jpa.open-in-view: false`.
- Convenções SQL:
  - `uuid primary key default gen_random_uuid()`;
  - `timestamptz` para datas; `text` para textos longos; `varchar(n)` com limite igual ao `@Size` do DTO;
  - constraints nomeadas: `<tabela>_<coluna>_uk` (unique), `_ck` (check), `_ux` (unique index), `_fk`, `_ix` (index);
  - `check (length(btrim(coluna)) > 0)` em textos obrigatórios;
  - `check (coluna in ('A', 'B'))` espelhando enums Java;
  - **FKs compostas** quando for preciso garantir no banco que filhos pertencem ao mesmo “escopo” do pai
    (ex.: `(versao_id, item_id)` referenciando `unique (versao_id, id)`);
  - índices pensados para as consultas reais (ex.: `(proprietario_id, criado_em desc)`);
  - comentários SQL explicando regras não óbvias.
- Catálogos e dados de referência entram por migration de seed e são `@Immutable` na aplicação.

### 4.14. Configuração e perfis

| Ambiente | Como conecta |
|---|---|
| `application.yml` | Base = **produção**. Segredos e conexão vêm só do ambiente (`SPRING_DATASOURCE_*`, `<APP>_*`), sem valores padrão. Comentário no topo listando as variáveis. |
| `application-local.yml` | Perfil `local`: aponta para o PostgreSQL do `deploy/compose.dev.yml` (porta 5433 em loopback, credenciais só locais), cookie sem `Secure`. |
| Testes | Testcontainers com `@ServiceConnection`, banco vazio por execução. |

- Propriedades próprias com `@ConfigurationProperties` em records (`<app>.bootstrap.*`), usando `@Name` para mapear
  chaves em inglês a campos em português quando necessário.
- Actuator: expor só `health`, sem detalhes, com probes (`/actuator/health/liveness`, `/readiness`).
- `.env.example` versionado documenta todas as variáveis; `.env` real é gitignored.

### 4.15. Qualidade do código

- **Spotless** com `palantirJavaFormat`, `removeUnusedImports`, `importOrder`, line endings UNIX (também para
  SQL/YAML). `./mvnw spotless:apply` corrige; `./mvnw verify` falha se houver divergência.
- `maven-compiler-plugin` com `-Xlint:all,-processing,-serial` e `failOnWarning=true`.
- Javadoc curto nas classes explicando a responsabilidade e invariantes (não repetir o óbvio).

### 4.16. Testes do backend

- Testes de integração contra **PostgreSQL real** (Testcontainers), sem H2.
- Anotação composta para compartilhar um único contexto (e um único container) entre todos os testes:

```java
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(properties = {
        "<app>.bootstrap.username=" + IntegrationTest.OPERADOR,
        "<app>.bootstrap.password=" + IntegrationTest.SENHA_OPERADOR})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public @interface IntegrationTest {
    String OPERADOR = "operador";
    String SENHA_OPERADOR = "senha-de-teste-123";
}
```

- `TestcontainersConfiguration` com `@Bean @ServiceConnection PostgreSQLContainer` usando a mesma imagem do compose.
- `Test<App>Application` (`SpringApplication.from(...).with(TestcontainersConfiguration.class)`) permite
  `./mvnw spring-boot:test-run` sem compose.
- MockMvc + JSON em text blocks (`"""…"""`) + `jsonPath`; `JdbcTemplate` para conferir o que foi gravado.
- CSRF nos testes: helper próprio que envia cookie `XSRF-TOKEN` + header `X-XSRF-TOKEN` iguais, validado pelo
  filtro real. **Não usar `SecurityMockMvcRequestPostProcessors.csrf()`**: ele troca o `CsrfTokenRepository` do
  contexto compartilhado e quebra os testes seguintes.
- Cobrir: caminho feliz, validações (400), sem sessão (401), recurso de outro usuário (404), migrations aplicadas em
  banco vazio e a semente do catálogo.
- Nomes de teste descrevem o comportamento em português (`loginComSenhaErradaRetornaProblemDetail`).

---

## 5. Frontend

### 5.1. Estrutura

```text
frontend/src/
├── main.tsx                 QueryClient, BrowserRouter, StrictMode
├── App.tsx                  rotas
├── index.css                Tailwind + tokens do tema (variáveis CSS)
├── components/
│   ├── AppShell.tsx         layout autenticado (navegação + <Outlet />)
│   └── ui/                  componentes base no estilo shadcn (button, card, input, label, alert…)
├── features/<feature>/      uma pasta por área funcional
│   ├── api.ts               tipos da API + hooks TanStack Query da feature
│   ├── XxxPage.tsx          páginas
│   ├── Componente.tsx       componentes da feature
│   └── *.test.tsx           testes ao lado do código
├── lib/
│   ├── api.ts               cliente HTTP (CSRF, Problem Details, ApiError)
│   └── utils.ts             cn() e formatadores (Intl pt-BR)
└── test/
    ├── setup.ts             jest-dom, limpeza de mocks e cookies entre testes
    ├── utils.tsx            renderWithProviders, jsonResponse
    └── fixtures.ts          dados de teste compartilhados
```

O frontend é organizado **por feature** (diferente do backend). Alias `@/` → `src/`.

### 5.2. Nomenclatura

- Tipos e campos que espelham a API usam os **mesmos nomes do JSON** (português): `type Pedido = { titulo: string; … }`.
- Componentes, hooks e páginas em português (`NovoPedidoPage`, `usePedidos`, `useCriarPedido`), exceto onde o nome
  técnico é mais claro (`RequireAuth`, `AppShell`).
- Rotas do frontend em português (`/pedidos/novo`, `/pedidos/:id`); rotas da API em inglês.
- Textos da interface em português.

### 5.3. Cliente HTTP (`lib/api.ts`)

- `apiFetch` com `credentials: 'same-origin'` e `Accept: application/json`.
- Em métodos não seguros, lê o cookie `XSRF-TOKEN` (buscando `/api/v1/auth/csrf` se ainda não existir) e envia
  `X-XSRF-TOKEN`.
- Resposta não-ok → `ApiError(status, problem)`, com a mensagem tirada de `problem.detail`.
- Helpers tipados `apiGet<T>` e `apiPost<T>`.

### 5.4. Dados com TanStack Query

Cada feature declara tipos e hooks no seu `api.ts`:

```ts
const pedidosQueryKey = ['pedidos'] as const

export function usePedidos() {
  return useQuery({ queryKey: pedidosQueryKey, queryFn: () => apiGet<PedidoResumo[]>('/api/v1/orders') })
}

export function useCriarPedido() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (novo: NovoPedido) => apiPost<Pedido>('/api/v1/orders', novo),
    onSuccess: async (criado) => {
      queryClient.setQueryData([...pedidosQueryKey, criado.id], criado)
      await queryClient.invalidateQueries({ queryKey: pedidosQueryKey, exact: true })
    },
  })
}
```

Configuração global no `main.tsx`:

- `QueryCache.onError`: em `401`, marca o usuário como deslogado (`setQueryData(meQueryKey, null)`), e o
  `RequireAuth` redireciona para `/login`.
- `retry` desligado para erros 4xx; `refetchOnWindowFocus: false`.
- Logout limpa todo o cache (`queryClient.clear()`) para não vazar dados entre usuários.

### 5.5. Rotas e autenticação

```tsx
<Routes>
  <Route path="/login" element={<LoginPage />} />
  <Route element={<RequireAuth />}>
    <Route element={<AppShell />}>
      <Route index element={<Navigate to="/pedidos" replace />} />
      <Route path="/pedidos" element={<PedidosPage />} />
      <Route path="/pedidos/novo" element={<NovoPedidoPage />} />
      <Route path="/pedidos/:id" element={<DetalhePedidoPage />} />
    </Route>
  </Route>
  <Route path="*" element={<Navigate to="/" replace />} />
</Routes>
```

`RequireAuth` usa `useCurrentUser()` (`GET /auth/me`, `401` → `null`) e trata os estados carregando, erro e sem
sessão.

### 5.6. UI e tema

- Componentes no estilo shadcn/ui escritos à mão em `components/ui/` (Radix + `class-variance-authority` + `cn()`).
  Copiar só o que for usado.
- Tema por variáveis CSS (`--background`, `--foreground`, `--primary`, `--border`…) em `index.css`, expostas ao
  Tailwind via `@theme inline`.
- Cores com significado de domínio vêm da API (dados), não do CSS.
- Gráficos simples e específicos podem ser SVG próprio (controle total, testáveis no jsdom, sem dependência);
  biblioteca de gráficos só quando o ganho justificar.
- Acessibilidade: `label` associado a todo campo, `role="img"` + `aria-label` em gráficos, cor nunca como único
  portador de informação.

### 5.7. Qualidade e testes do frontend

- `npm run check` = `oxlint --deny-warnings` + `vitest run` + `tsc -b && vite build`.
- oxlint com plugins `react`, `typescript`, `oxc`; `react/rules-of-hooks: error`.
- Testes com Vitest + Testing Library + `user-event`, ambiente jsdom:
  - `renderWithProviders(ui, { route })` cria um `QueryClient` sem retry e um `MemoryRouter`;
  - a API é simulada com `vi.stubGlobal('fetch', …)`, roteando por URL e lançando erro em URL inesperada;
  - asserts sobre o corpo enviado ao backend, não só sobre a tela;
  - consultas por papel/label acessível (`getByRole`, `getByLabelText`); `data-testid` só para elementos gráficos.

### 5.8. Desenvolvimento

- `vite.config.ts` faz proxy de `/api` e `/actuator` para o backend (`http://localhost:8080`, sobrescrevível por
  variável), mantendo a mesma origem: cookies e CSRF funcionam sem CORS.

---

## 6. Execução local

```bash
# 1. PostgreSQL descartável (porta 5433 em loopback)
docker compose -f deploy/compose.dev.yml up -d

# 2. Backend em http://localhost:8080 (migrations aplicadas na inicialização)
cd backend
SPRING_PROFILES_ACTIVE=local <APP>_BOOTSTRAP_USERNAME=admin <APP>_BOOTSTRAP_PASSWORD='senha-longa' ./mvnw spring-boot:run

# 3. Frontend em http://localhost:5173 (proxy de /api para o backend)
cd frontend && npm install && npm run dev
```

- Recriar o banco do zero: `docker compose -f deploy/compose.dev.yml down -v`.
- Backend sem compose: `./mvnw spring-boot:test-run` (Testcontainers).
- Verificação completa: `cd backend && ./mvnw verify` e `cd frontend && npm run check`.

---

## 7. Fluxo de trabalho

- Plano em `docs/<app>-plano-de-implementacao.md`, dividido em fases com checkboxes e **critério de aceite**.
- Cada fase em um PR: implementar, rodar `verify` + `check`, atualizar plano e `architecture.md`, commit, PR e merge
  em `main` antes de iniciar a próxima.
- Mensagens de commit em português, no imperativo (“Implementa fase 2: …”, “Registra decisões da fase 3: …”).
- Decisões que ainda não viraram código (ex.: integração com provedor externo) são registradas antes da implementação,
  com alternativas descartadas e motivo.
- Pendências conhecidas ficam listadas no fim de `architecture.md`.

---

## 8. Armadilhas conhecidas

- **CSRF em testes MockMvc:** usar o helper de cookie + header, não `csrf()` do Spring Security Test (ver 4.16).
- **Migrations renomeadas:** rodar `./mvnw clean`; arquivos antigos em `target/` geram versões Flyway duplicadas.
- **Migrations reescritas:** recriar o banco local (`down -v`), senão o Flyway acusa checksum divergente.
- **Windows com Smart App Control:** o binário nativo do oxlint pode ser bloqueado; rodar o lint em um container Node.
- **Git Bash + curl com acentos:** argumentos não-ASCII chegam corrompidos; enviar o corpo de um arquivo UTF-8
  (`--data-binary @arquivo.json`).
- **Datas:** truncar `OffsetDateTime` para microssegundos antes de salvar, ou comparações após reler do banco falham.
- **Processos em segundo plano** (`spring-boot:run`, `vite`) podem sobreviver ao encerramento do terminal; finalizar
  pelo PID dono das portas 8080/5173.
