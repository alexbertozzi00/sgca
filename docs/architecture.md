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
├── mcp/           servidor MCP (ferramentas para agentes de IA): outra porta de entrada, ao lado de controller/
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
- JSON da API usa os mesmos nomes dos campos Java (português), sem `@JsonProperty`.
- **Banco também em português**: tabelas, colunas, constraints e nomes de migration (`nivel_ameaca.versao_metodologia_id`,
  `V4__criar_ameaca_avaliacao.sql`). Como as colunas são o snake_case dos campos Java, a naming strategy padrão do Spring
  faz o mapeamento: entidades não usam `@Table`/`@Column(name = …)`. Só as URLs da API continuam em inglês.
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
Toda consulta de ameaça filtra por `proprietario_id = usuarioAutenticado.getId()` no próprio repositório
(`AmeacaRepository.findByIdAndProprietarioId`); recurso de outro operador responde 404 (`RecursoNaoEncontradoException`),
sem revelar existência. Avaliações são lidas sempre a partir de uma ameaça já autorizada.

## Banco de dados

- Migrations Flyway em `backend/src/main/resources/db/migration`; `ddl-auto=validate` (Hibernate nunca altera o schema).
- UUIDs (`gen_random_uuid()`), `timestamptz`, constraints nomeadas (`_uk`, `_ck`, `_ux`).
- N metodologias (`metodologia`), globais e não personalizáveis por usuário; cada uma com versões em `versao_metodologia` (no máximo uma `ATIVA` por metodologia), `nivel_ameaca`, `atributo` (com `ancora_atributo`: o significado das notas 0, 3, 5, 7 e 10, desde a v0.2), `opcao_metodologia` (contenção, comportamento, estado e, desde a v0.2, natureza e probabilidade) e `dominio` (global).
- Versões vigentes: SGCA **v0.2** (`V8`); a v0.1 (`V3`) fica `DESCONTINUADA`, mas continua servindo as avaliações feitas
  nela (`GET /methodologies/SGCA/versions/0.1`). Na v0.2 a `descricao` de cada classe junta "o que é atingido" e o
  "esforço de recuperação" da tabela da especificação.
- Entidades de metodologia são `@Immutable` na aplicação: o catálogo só muda via migration.
- Projeto ainda não publicado: migrations podem ser reescritas livremente até a fase 7 (recriar o banco local com
  `docker compose -f deploy/compose.dev.yml down -v`). Depois da publicação, apenas novas migrations.

## Ameaças e avaliações (fase 2)

- `ameaca` (dona: `proprietario_id`) + `ameaca_dominio`; `avaliacao` com `avaliacao_classificacao` e `avaliacao_pontuacao`
  (mapeadas como `@ElementCollection` de `@Embeddable`). `POST /threats` grava ameaça e primeira avaliação na mesma transação.
- **FKs compostas** `(versao_metodologia_id, …)` garantem no banco que nível e atributo pertencem à versão da avaliação.
- Toda avaliação grava as **três classificações** e **todos os atributos** da versão; omitidos ficam `null`
  (desconhecido/indeterminado, nunca zero). Faixa de nota e códigos de opções são validados no `AvaliacaoService` (400).
- Avaliação é `@Immutable`: correções e reavaliações (fase 5) serão novos registros. Avaliação atual = mais recente por
  `(criado_em desc, id desc)`; o nível não é duplicado na tabela `ameaca`.
- **Estado da ameaça fica na avaliação** (`estado_ameaca`), junto de contenção e comportamento: o vocabulário pertence à
  versão da metodologia e a ameaça pode ter avaliações em metodologias diferentes.
- **Natureza e probabilidade** (`avaliacao.natureza`, `avaliacao.probabilidade`, migration V9) seguem o mesmo padrão:
  códigos de `opcao_metodologia` da versão, validados no `AvaliacaoService`. Se a versão define natureza, ela é
  obrigatória; probabilidade é obrigatória quando a natureza é `RISK` (`UNDETERMINED` vale) e vazia quando é
  `INCIDENT`. Versões sem essas categorias (v0.1) não aceitam nenhuma das duas, e as avaliações antigas ficam com ambas
  `null`. Quando um risco se materializa, a reavaliação da mesma ameaça muda a natureza e o histórico guarda a passagem.
- A API trafega **códigos** do catálogo (`nivel: "DRAGON"`, `atributo: "IMPACT"`); o frontend resolve nome/cor pela
  versão da avaliação (`GET /methodologies/{codigo}/versions/{versao}`), o que já funciona para versões antigas.
- Origem `MANUAL` pela interface e `AGENTE_IA` pelo MCP (`ASSISTIDA_IA` chega na fase 3).
- **Radar em SVG próprio** (`RadarPerfil`), não Recharts: controle total das lacunas (eixo tracejado e traçado interrompido
  para notas indeterminadas), sem dependência extra e testável no jsdom. Recharts fica para o gráfico de evolução (fase 5),
  se fizer sentido.

## Edição, reavaliação, arquivamento e exclusão

Decidido em 04/12/2026 (antecipa itens das fases 4 e 5):

- **Edição** (`PUT /threats/{id}`) altera só a identificação: título, descrição, sistema de referência e domínios.
  Classificações e notas **não** são editadas: mudá-las é **reavaliar** (`POST /threats/{id}/assessments`), que grava
  uma nova avaliação (a atual passa a ser ela) e mantém a anterior intacta. O formulário de reavaliação parte da
  avaliação atual quando a metodologia é a mesma.
- **Arquivar** (`POST …/archive`) tira a ameaça da central sem apagar nada; `POST …/restore` desfaz. Ambos idempotentes.
  `GET /threats?arquivadas=true` lista as arquivadas. Ameaça arquivada não pode ser editada nem reavaliada (409).
- **Excluir definitivamente** (`DELETE /threats/{id}`) só vale para ameaça **arquivada** (409 caso contrário): exige
  dois passos deliberados, e o frontend ainda pede confirmação. Remove a ameaça e todas as avaliações
  (`on delete cascade` em `avaliacao.ameaca_id`, migration V5).
- Conflitos de estado respondem **409** (`ConflitoException`), no formato Problem Details.

## Integração com IA (fase 3) — decisões

Definidas em 02/12/2026, antes da implementação:

- **Provedor:** API da Anthropic (Messages API, `POST /v1/messages`), chamada pelo **SDK oficial Java** (`com.anthropic`)
  dentro de um adaptador no pacote `integration/` (ex.: `ProvedorAnaliseAmeaca` → implementação Anthropic). Apenas um
  provedor no MVP; Ollama fica como alternativa futura atrás do mesmo adaptador.
- **Modelo:** variável de ambiente `SGCA_IA_MODELO`, padrão `claude-opus-5-5`. A escolha final sai da calibração com casos
  de teste; trocar de modelo não exige mudança de código.
- **Autenticação:** chave de API do **Console da Anthropic** em `ANTHROPIC_API_KEY`, só no backend (nunca no frontend,
  em logs ou no repositório). Tokens OAuth de assinatura do Claude Code/claude.ai (`sk-ant-oat…`, `sk-ant-ort…`) **não**
  podem ser usados pela aplicação.
- **Saída estruturada:** `output_config.format` com JSON Schema derivado da versão da metodologia (códigos de níveis,
  atributos e opções como `enum`). O backend revalida tudo com as mesmas regras do `AvaliacaoService` antes de devolver
  o rascunho; nada é salvo sem confirmação do operador.
- **Raciocínio e custo:** thinking adaptativo (padrão do modelo) com `output_config.effort` explícito, começando em
  `medium` e ajustado na calibração. Sem prefill de assistente (não suportado).
- **Recusas e falhas:** verificar `stop_reason` (`refusal`, `max_tokens`) antes de ler o conteúdo; timeout e número de
  tentativas configurados no cliente; qualquer falha devolve erro recuperável sem perder o prompt, com fallback manual.
- **Privacidade:** o texto é processado fora da infraestrutura própria. A tela de análise deve avisar o operador.
  Logs registram duração, status, id da requisição e consumo de tokens, sem o prompt nem a resposta.
- **Segurança do prompt:** o texto do operador (e, na fase 6, o da issue do Jira) vai como conteúdo a analisar,
  separado das instruções do sistema; o modelo não tem ferramentas nem acesso ao banco.
- **Testes:** cliente simulado nos testes automatizados; teste real contra a API apenas opt-in (exige `ANTHROPIC_API_KEY`).

## Acesso por agentes de IA (MCP) — decisões

Definidas em 08/12/2026, antes da implementação. O SGCA também será usado por um Claude externo (claude.ai, Claude
Desktop, Claude Code), que cadastra ameaças e as classifica pela metodologia.

**Prioridade:** o MCP vem antes da fase 3. A fase 3 (análise assistida dentro da UI) continua no plano, para depois.

- **Protocolo:** servidor **MCP** remoto, no pacote `mcp/`, como mais uma porta de entrada ao lado de `controller/`.
  As ferramentas chamam os mesmos services; nenhuma regra de validação é duplicada.
- **Ferramentas por tarefa, não por tabela:** `obter_metodologia`, `buscar_ameacas` (evitar duplicatas),
  `consultar_ameaca`, `registrar_ameaca` (ameaça + primeira avaliação) e `reavaliar_ameaca`. **Exclusão fica fora do
  MCP.** Um prompt MCP `classificar_ameaca` traz o roteiro: ler a metodologia → buscar duplicatas → propor → confirmar
  com o usuário → registrar.
- **Metodologia vem do servidor:** schemas das ferramentas gerados da versão ativa (códigos como `enum`), com o mesmo
  gerador previsto para o `output_config.format` da fase 3. `obter_metodologia` inclui as âncoras de cada atributo e as
  regras de natureza/probabilidade: são o critério de pontuação que o agente precisa seguir.
- **Origem:** novo valor `OrigemAvaliacao.AGENTE_IA`. O agente grava direto, sem rascunho; o dossiê mostra um selo para
  distinguir de `ASSISTIDA_IA` (sugestão revisada pelo operador).
- **Autenticação:** **token de acesso pessoal** por usuário, enviado em `Authorization: Bearer`. O `proprietario_id`
  continua valendo. OAuth 2.1 (exigido pelo conector remoto do claude.ai) fica para depois. Implementação:
  - Token `sgca_` + 256 bits aleatórios (base64url). A tabela `token_acesso` guarda só o SHA-256, um prefixo para
    reconhecimento, `criado_em` e `ultimo_uso_em`. O valor em claro aparece uma única vez, na resposta da criação.
  - Revogar apaga a linha. Sem expiração por enquanto. Operador inativo não autentica.
  - Gestão em `/api/v1/access-tokens`, **só com sessão**: um token não cria nem revoga outros tokens.
  - Cadeia própria do Spring Security para `/mcp/**` (`@Order(1)`): stateless, sem CSRF (não há cookie), contexto
    apenas no atributo da requisição, 401 com `WWW-Authenticate: Bearer`. Cookie de sessão não autentica no MCP e
    token não autentica no resto da API. O `FiltroTokenAcesso` não é bean, para não ser registrado fora dessa cadeia.
- **Erros acionáveis:** mensagens dizem o valor inválido e os aceitos, para o agente se corrigir sozinho.
- **Respostas:** código + rótulo (`DRAGON (Dragão, 7/10)`) e o link do dossiê na UI.

### Implementação (entrega 2: `obter_metodologia` e `registrar_ameaca`)

- **Biblioteca:** Spring AI **2.1.0** (`spring-ai-starter-mcp-server-webmvc`, BOM `spring-ai-bom`), sobre o MCP Java
  SDK 2.2.0. É GA e construída exatamente sobre Spring Boot 4.2.0 / Spring Framework 7.1.0 / Jackson 3 (as mesmas
  versões do projeto), então dispensa registrar servlet e transporte à mão. Não usamos as anotações `@McpTool`: o
  schema de entrada vem do banco, então as ferramentas são beans `SyncToolSpecification` montados em `mcp/`.
- **Transporte:** `spring.ai.mcp.server.protocol=STATELESS`: Streamable HTTP sem sessão em `POST /mcp` (respostas
  JSON; `GET` responde 405), compatível com o fluxo `initialize` → `tools/list` → `tools/call` das revisões
  2025-03-26 a 2025-11-25 do protocolo. O modo `MODERN` (revisão 2026-07-28, sem `initialize`) fica para quando os
  clientes o adotarem. Fica dentro da cadeia `/mcp/**` (token pessoal).
- **Usuário até a ferramenta:** um `McpServerCustomizer` registra no transporte um extrator de contexto
  (`ContextoMcp.extrair`) que lê o `SecurityContext` do atributo da requisição (gravado pelo `FiltroTokenAcesso`)
  na thread do servlet e põe o `UsuarioAutenticado` no `McpTransportContext`. A ferramenta lê o usuário desse
  contexto, nunca do `SecurityContextHolder`; um teste chama o handler em outra thread para garantir isso.
- **Schema:** `SchemaMetodologiaUtils` gera o JSON Schema da versão vigente na inicialização (códigos como `enum`,
  notas como `enum` de inteiros da faixa, `null` via `anyOf`, `additionalProperties: false`). Usa só o subconjunto
  aceito pelas saídas estruturadas da Anthropic, para servir também ao `output_config.format` da fase 3
  (`schemaAvaliacao`). Tamanhos e regras entre campos ficam no backend.
- **Validação:** a do SDK está desligada (`validateToolInputs(false)`; mensagens em inglês do validador). Vale a do
  backend: conversão estrita dos argumentos (campo desconhecido e nota fracionária são rejeitados), Bean Validation
  do `NovaAmeacaRequest` com mensagens em português por campo, e as regras do `AvaliacaoService`/`AmeacaService`,
  cujas mensagens de código desconhecido (nível, atributo, domínio, opções) agora listam os aceitos também na API
  REST. Falhas voltam como resultado de ferramenta com `isError: true`, sem gravar nada.
- **Regras da metodologia:** `obter_metodologia` devolve o catálogo do `MetodologiaService` (JSON) e o markdown da
  especificação. O arquivo é o apontado por `versao_metodologia.referencia_especificacao`; o build copia
  `docs/methodology/*.md` para o classpath no mesmo caminho, de modo que o documento do repositório é a fonte
  única. O texto é lido na inicialização: especificação ausente impede a aplicação de subir.
- **Link do dossiê:** `sgca.url-publica` (`SGCA_URL_PUBLICA`, padrão `http://localhost:5173`) + `/ameacas/{id}`.

### Interface (entrega 4) — decisões

Definidas em 08/12/2026.

- **Tela de tokens** no menu do usuário ("Acesso por IA"): lista com nome, prefixo, criação e último uso; criação
  mostra o token uma única vez, com botão de copiar e o comando `claude mcp add` pronto; revogação com confirmação.
- **Tokens não expiram.**
- **Selo "Agente de IA"** (ícone + tooltip que o distingue de "Assistida por IA") no dossiê **e na lista de ameaças**;
  a lista passa a trazer a origem da avaliação mais recente.
- **Rastreio do token:** a avaliação guarda o token que a criou (FK anulada quando o token é revogado); o dossiê
  mostra "Agente de IA · via *nome do token*". Token revogado deixa só "Agente de IA".
- **Implementado** (08/12/2026): migration `V10__adicionar_token_acesso_avaliacao.sql` (`avaliacao.token_acesso_id`,
  FK `on delete set null`, check: só em `AGENTE_IA`). O `TokenAcessoService.autenticar` devolve o dono e o id do
  token; o `FiltroTokenAcesso` grava o id nos `details` da autenticação e o `ContextoMcp` o põe no
  `McpTransportContext` junto do usuário (a ferramenta continua sem ler o thread-local). O nome do token só aparece
  no dossiê (`tokenAcessoNome`) se o token ainda existir e for do autor; a central traz `origemUltimaAvaliacao` numa
  única consulta (`distinct on`). Tela em `/acesso-por-ia`; o Vite passa a encaminhar `/mcp` ao backend, para o
  comando gerado (`<origem do frontend>/mcp`) funcionar também em dev.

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
- OpenAPI ainda não gerado; contratos da fase 2 documentados no README e nos DTOs.
- Snapshot do contexto na avaliação (título, descrição, domínios) ainda não gravado. Agora que a identificação pode
  ser editada, uma avaliação antiga passa a ser exibida com a identificação atual; gravar o snapshot quando o
  histórico (fase 5) for exibido.
- Erros de Bean Validation (campos obrigatórios/tamanhos) respondem 400 com a mensagem padrão do Spring, em inglês;
  o frontend valida antes de enviar.
- Versão do PostgreSQL da VPS não verificada (fase 0).
- Critérios entre classes da [metodologia v0.2](methodology/sgca-v0.2.md) (ajuste de ±1 da absoluta, tabelas de
  calibração) ficam só no documento, que o MCP serve como texto (`obter_metodologia`); as âncoras e os descritores
  de classe estão no catálogo (seed V8).
