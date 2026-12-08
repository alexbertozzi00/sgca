# SGCA — Sistema Geral de Classificação de Ameaças

> Plano de implementação · v0.4 · 02/12/2026 (v0.2: integração com Jira; v0.3: múltiplas metodologias; v0.4: Ollama como opção de LLM)
>
> Documento de planejamento para desenvolvimento assistido por IA (Claude Code). A metodologia de classificação ainda está em elaboração; este documento não constitui sua especificação definitiva.

## 1. Visão do produto

O SGCA é uma aplicação web para registrar, classificar, visualizar e acompanhar ameaças em diferentes contextos: projetos, incidentes tecnológicos, crises operacionais, situações profissionais, pessoais e cenários fictícios.

O conceito nasce dos níveis de ameaça de One Punch Man, expandidos para uma classificação multidimensional que considera não apenas a magnitude do problema, mas também sua complexidade, capacidade de escalada, dificuldade de contenção e relação com os recursos disponíveis.

Além do registro direto, o nível de ameaça também pode ser verificado a partir de issues do **Jira**: o SGCA importa o contexto de uma issue e o operador a classifica (manualmente ou com IA), mantendo o vínculo entre ameaça e issue.

A interface deve remeter a uma central de inteligência e contenção de ameaças, com dossiês, classificação visual, gráfico radar e histórico de evolução.

### 1.1. Princípios

- A metodologia é independente do software que a implementa.
- Uma ameaça é uma entidade duradoura; uma avaliação é um retrato da ameaça em determinado momento.
- Classificações manual e assistida por IA utilizam a mesma estrutura de dados.
- A IA atua como analista: sugere classificações e preenche campos, mas o operador pode revisar tudo antes de salvar.
- Avaliações históricas não devem ser sobrescritas por reavaliações.
- O sistema deve explicitar incertezas e não confundir ausência de informação com ausência de risco.
- Evitar overengineering: entregar um fluxo vertical funcional antes de introduzir módulos adicionais.

## 2. Decisões arquiteturais

### 2.1. Confirmadas

- Aplicação web.
- PostgreSQL já disponível na VPS; criar um banco e um usuário de aplicação dedicados ao SGCA.
- O sistema suporta **N metodologias** de classificação, cada uma com suas próprias versões, classes, atributos e vocabulários. A SGCA (seção 3) é a primeira.
- Metodologias **não são personalizáveis por usuário** neste momento: o catálogo é global e mantido pelo sistema (migrations + especificação versionada no repositório).
- **Cada avaliação escolhe a metodologia** (na versão vigente); uma mesma ameaça pode ter avaliações em metodologias diferentes.
- Dois métodos de classificação: manual e assistido por inteligência artificial.
- Na classificação por IA, o usuário fornece um prompt contextual; a IA interpreta o problema e preenche os campos.
- Na classificação manual, o próprio usuário preenche os campos.
- Integração com o **Jira** como fonte **adicional e opcional** de contexto: a partir de uma issue, o sistema obtém seus dados, permite classificá-la (manual ou IA) e mantém o vínculo ameaça ↔ issue para reavaliações. A principal forma de registro continua sendo o cadastro direto (texto do operador); ameaças não precisam ter issue, e o SGCA funciona normalmente sem Jira configurado.

### 2.2. Stack recomendada (a validar)

| Camada | Tecnologia sugerida |
|---|---|
| Frontend | React + TypeScript |
| Build | Vite |
| UI | shadcn/ui + Tailwind CSS |
| Gráficos | Recharts |
| Backend | Java + Spring Boot |
| Persistência | Spring Data JPA |
| Banco | PostgreSQL existente |
| Migrations | Flyway |
| Contrato HTTP | REST + JSON / OpenAPI |
| Autenticação | Spring Security; mecanismo a definir |
| Integração com IA | **API da Anthropic (Claude)**, via SDK oficial Java, encapsulada em um adaptador (decisão de 02/12/2026; ver seção 6.1) |
| Integração com Jira | API REST do Jira, encapsulada por um cliente no backend |
| Deploy | Docker Compose, utilizando proxy reverso e HTTPS da VPS |

Utilizar versões estáveis e compatíveis entre si na data da implementação. Não alterar serviços existentes da VPS sem antes inspecionar sua configuração e planejar o impacto.

### 2.3. Arquitetura lógica

```mermaid
flowchart TD
    U[Operador] --> W[Frontend web]
    W --> API[API REST]
    subgraph APP[Monólito modular]
        API --> AUTH[Autenticação e autorização]
        API --> T[Ameaças]
        API --> A[Avaliações]
        A --> M[Metodologia]
        A --> AI[Adaptador de IA]
        API --> J[Integração Jira]
        API --> H[Histórico e consultas]
    end
    AUTH --> PG[(PostgreSQL existente)]
    T --> PG
    A --> PG
    M --> PG
    H --> PG
    AI --> LLM[Provedor de LLM]
    J --> JIRA[Jira]
```

Um backend único, organizado por módulos de negócio. Não criar microserviços, mensageria, Kubernetes ou uma infraestrutura de processamento distribuído para o MVP.

### 2.4. Organização sugerida do repositório

```text
sgca/
├── backend/
│   └── src/main/
│       ├── java/com/sgca/
│       │   ├── config/
│       │   ├── controller/
│       │   ├── exception/
│       │   ├── integration/      # clientes do LLM e do Jira
│       │   ├── model/{dto,entity,enums}/
│       │   ├── repository/
│       │   ├── security/
│       │   ├── service/
│       │   └── utils/
│       └── resources/db/migration/
├── frontend/
│   └── src/
│       ├── features/
│       │   ├── auth/
│       │   ├── threats/
│       │   └── assessments/
│       ├── components/
│       └── lib/
├── docs/
│   ├── SGCA-plano-de-implementacao.md
│   ├── methodology/sgca-v0.1.md
│   └── architecture.md
├── deploy/
│   └── compose.yml
├── .env.example
└── README.md
```

Estrutura indicativa, não uma obrigação de criar abstrações e pastas vazias. Separar domínio, aplicação e infraestrutura conforme a complexidade real de cada módulo.

## 3. Metodologia SGCA — rascunho v0.1

Primeira metodologia do catálogo (código `SGCA`). Outras metodologias podem ser adicionadas com sua própria especificação em `docs/methodology/` e uma migration de seed.

### 3.1. Escala de ameaças

| Ordem | Classe | Descrição preliminar | Cor sugerida |
|---:|---|---|---|
| 1 | Rato | Incômodo localizado, consequências insignificantes. | `#92979F` |
| 2 | Lobo | Ameaça pontual que exige atenção. | `#82949C` |
| 3 | Tigre | Ameaça relevante, mas administrável. | `#4DAA83` |
| 4 | Quimera | Ameaça complexa, com múltiplas frentes de atuação. | `#91AE45` |
| 5 | Demônio | Comprometimento grave de uma operação ou estrutura. | `#C7A13D` |
| 6 | Hidra | Ameaça que se multiplica e produz efeitos em cascata. | `#DA8635` |
| 7 | Dragão | Ameaça sistêmica, exigindo mobilização extraordinária. | `#D65A46` |
| 8 | Titã | Capacidade de destruir estruturas fundamentais. | `#BC3C49` |
| 9 | Leviatã | Ameaça existencial com possibilidades restritas de contenção. | `#943A78` |
| 10 | Deus | Ameaça absoluta à continuidade do sistema. | `#7851B5` |

Usar código estável (ex.: `DRAGON`), ordem, nome exibido, descrição e cor. A ordem permite comparar níveis e plotar a evolução temporal; não implica distâncias quantitativas iguais entre eles.

### 3.2. Perfil dimensional

Cada atributo recebe uma nota inteira de 0 a 10, acompanhada de justificativa quando disponível. As notas podem ficar indeterminadas enquanto não houver informação suficiente; não substituir valores ausentes por zero.

| Código | Atributo | O que avalia |
|---|---|---|
| `IMPACT` | Impacto | Magnitude dos danos. |
| `SCOPE` | Abrangência | Quantidade e extensão das estruturas afetadas. |
| `COMPLEXITY` | Complexidade | Dificuldade de compreensão e resolução. |
| `URGENCY` | Urgência | Quão limitada é a janela de resposta. |
| `ESCALATION` | Escalabilidade | Potencial de agravamento e efeitos em cascata. |
| `UNPREDICTABILITY` | Imprevisibilidade | Grau de incerteza sobre o comportamento e os desdobramentos. |
| `IRREVERSIBILITY` | Irreversibilidade | Dificuldade de reparar os danos. |
| `RESISTANCE` | Resistência | Dificuldade de neutralização ou contenção. |

Todas as dimensões seguem a mesma orientação: quanto maior a nota, maior a criticidade daquele atributo. Os critérios específicos de pontuação devem ser formalizados depois, com exemplos de calibração e âncoras por faixa.

### 3.3. Classificações independentes

- **Absoluta:** gravidade dos danos que a ameaça pode causar no sistema de referência, independentemente da preparação específica do operador.
- **Relativa:** gravidade diante dos recursos, capacidades e limitações de quem a enfrenta.
- **Potencial:** classe que a ameaça poderá atingir caso não seja adequadamente contida, considerando cenário e horizonte descritos.

Exemplo conceitual: uma ameaça Dragão pode representar uma ameaça relativa Lobo para um operador suficientemente preparado. Uma ameaça Tigre negligenciada pode evoluir para Dragão.

Para evitar ambiguidade, apresentar as três classes com rótulos explícitos. Quando uma delas for desconhecida, sinalizar isso na interface. Para o MVP, utilizar a classe absoluta como destaque principal do dossiê (decisão provisória a validar).

### 3.4. Contexto e modificadores

- Domínios afetados: tecnologia, operacional, financeiro, profissional, pessoal, reputacional, segurança e social (catálogo inicial expansível).
- Sistema de referência: organização, projeto, pessoa, operação ou outra estrutura cuja continuidade está sendo avaliada.
- Recursos disponíveis: equipe, tempo, conhecimento, ferramentas, orçamento, apoio etc.
- Contenção: fácil, moderada, difícil, extrema ou indeterminada (proposta inicial).
- Comportamento: estável, progressivo, regressivo, oscilante ou indeterminado (proposta inicial).
- Estado da ameaça: ativa, em contenção, contida ou neutralizada (proposta inicial, distinta do comportamento).

### 3.5. Regra de classificação no MVP

**Não implementar uma fórmula definitiva neste momento.** A média dos atributos não deve ser utilizada automaticamente como nível de ameaça.

O operador seleciona as classes no modo manual; no modo IA, o modelo propõe as classes com justificativa, sujeitas à revisão humana. Os oito atributos formam um perfil independente. Um motor determinístico ou híbrido poderá ser introduzido quando existirem critérios calibrados.

Versionar cada metodologia desde a primeira versão; cada metodologia tem no máximo uma versão vigente. Não é necessário implementar uma interface administrativa complexa para editar metodologias no MVP: seeds/migrations e uma especificação versionada no repositório são suficientes.

## 4. Fluxos funcionais

```mermaid
flowchart TD
    A[Nova ameaça ou reavaliação] --> J0{Origem do contexto}
    J0 -->|Texto do operador| B{Método}
    J0 -->|Issue do Jira| JI[Buscar issue e pré-visualizar]
    JI --> B
    B -->|Manual| C[Preencher formulário]
    B -->|IA| D[Informar prompt contextual]
    D --> E[Backend solicita análise estruturada]
    E --> F{Resposta válida?}
    F -->|Não| G[Erro recuperável ou modo manual]
    F -->|Sim| H[Preencher formulário com sugestões]
    H --> I[Revisão e edição pelo operador]
    C --> J[Validação]
    I --> J
    J --> K[Confirmar e salvar avaliação]
    K --> L[Dossiê e gráfico radar]
    L --> M[Histórico de avaliações]
```

### 4.1. Cadastro manual

1. Iniciar cadastro de ameaça e selecionar o modo manual.
2. Informar título, descrição, sistema de referência, domínios e contexto.
3. Preencher as classificações, os oito atributos, justificativas e modificadores pertinentes.
4. Visualizar o gráfico radar em tempo real.
5. Confirmar a avaliação; persistir a ameaça e sua primeira avaliação atomicamente.
6. Abrir o dossiê.

### 4.2. Cadastro assistido por IA

1. Selecionar o modo IA.
2. Digitar um prompt livre explicando o problema, as áreas envolvidas, consequências possíveis, condições de enfrentamento e demais informações relevantes. Não exigir o preenchimento manual dos mesmos campos antes da análise.
3. Enviar o contexto ao backend.
4. O backend fornece ao LLM a metodologia escolhida (versão vigente) e um contrato de resposta estruturada.
5. A IA retorna título sugerido, descrição, domínios, classificações, atributos e justificativas, modificadores, hipóteses e lacunas de informação.
6. Validar a resposta no backend e preencher o mesmo formulário utilizado pelo modo manual.
7. O operador pode editar todos os campos ou abandonar a sugestão e continuar manualmente.
8. Somente após confirmação, persistir a avaliação e a ameaça.

A análise não deve salvar uma classificação automaticamente. Erros de API ou respostas inválidas não devem apagar o prompt nem impedir a migração para o modo manual.

### 4.3. Classificação a partir do Jira

1. Informar a chave ou URL de uma issue (ex.: `PROJ-123`).
2. O backend busca a issue no Jira (resumo, descrição, tipo, prioridade, status, responsável, componentes, labels, links e, opcionalmente, comentários recentes) e devolve uma pré-visualização, sem persistir nada.
3. O operador confirma e escolhe o método: manual (formulário pré-preenchido com título, descrição e contexto da issue) ou IA (os dados da issue compõem o contexto enviado ao LLM, podendo ser complementados pelo operador).
4. Segue o fluxo comum de revisão e confirmação; ao salvar, a ameaça fica vinculada à issue e a avaliação guarda um snapshot dos dados do Jira utilizados.
5. Se a issue já estiver vinculada a uma ameaça do operador, oferecer reavaliação dessa ameaça em vez de criar duplicata.
6. Reavaliações podem rebuscar a issue para considerar mudanças (status, prioridade, comentários) e mostrar o que mudou desde a avaliação anterior.

No MVP a integração é **somente leitura**: o SGCA não altera issues. Falhas do Jira (indisponível, sem permissão, issue inexistente) devem ser tratadas sem impedir o cadastro manual.

### 4.4. Reavaliação

A partir de um dossiê, permitir registrar nova avaliação manual ou assistida por IA. O operador pode partir de uma cópia da avaliação anterior, preservando-a intacta, ou iniciar uma nova análise contextual. Mostrar a diferença entre as avaliações e atualizar a visão da ameaça para a avaliação mais recente.

## 5. Modelo de dados

Modelo inicial proposto; adaptar à stack definitiva e às necessidades reais de consulta. Usar identificadores UUID, timestamps com fuso horário (`timestamptz`) e constraints de integridade no PostgreSQL.

```mermaid
erDiagram
    USUARIO ||--o{ AMEACA : possui
    USUARIO ||--o{ AVALIACAO : realiza
    AMEACA ||--o{ AVALIACAO : possui
    METODOLOGIA ||--o{ VERSAO_METODOLOGIA : versiona
    VERSAO_METODOLOGIA ||--o{ AVALIACAO : rege
    VERSAO_METODOLOGIA ||--o{ NIVEL_AMEACA : define
    VERSAO_METODOLOGIA ||--o{ ATRIBUTO : define
    AVALIACAO ||--o{ PONTUACAO_ATRIBUTO : contem
    ATRIBUTO ||--o{ PONTUACAO_ATRIBUTO : referencia
    AVALIACAO ||--o{ CLASSIFICACAO : contem
    NIVEL_AMEACA ||--o{ CLASSIFICACAO : referencia
    AMEACA ||--o{ AMEACA_DOMINIO : possui
    AMEACA ||--o{ VINCULO_EXTERNO : referencia
    DOMINIO ||--o{ AMEACA_DOMINIO : categoriza
```

| Tabela | Campos essenciais sugeridos |
|---|---|
Nomes de tabelas e colunas em português (implementados nas migrations V1–V5; os itens marcados como previstos ainda não existem).

| Tabela | Campos essenciais |
|---|---|
| `usuario` | `id`, `login`, `senha_hash`, `nome_exibicao`, `ativo`, `criado_em` |
| `ameaca` | `id`, `proprietario_id`, `titulo`, `descricao`, `sistema_referencia`, `criado_em`, `atualizado_em`, `arquivado_em` |
| `dominio` | `id`, `codigo`, `nome`, `ordem_exibicao`, `ativo` |
| `ameaca_dominio` | `ameaca_id`, `dominio_id` |
| `metodologia` | `id`, `codigo`, `nome`, `descricao`, `criado_em` |
| `versao_metodologia` | `id`, `metodologia_id`, `versao`, `status`, `referencia_especificacao`, `criado_em`; no máximo uma versão vigente por metodologia |
| `nivel_ameaca` | `id`, `versao_metodologia_id`, `codigo`, `ordem`, `nome`, `descricao`, `cor` |
| `atributo` | `id`, `versao_metodologia_id`, `codigo`, `nome`, `descricao`, `ordem_exibicao`, `nota_minima`, `nota_maxima` |
| `opcao_metodologia` | `id`, `versao_metodologia_id`, `categoria` (contenção, comportamento, estado), `codigo`, `nome`, `ordem_exibicao` |
| `avaliacao` | `id`, `ameaca_id`, `autor_id`, `versao_metodologia_id`, `origem`, `contencao`, `comportamento`, `estado_ameaca`, `recursos_disponiveis`, `resumo`, `incertezas`, `criado_em`; previsto: `contexto_snapshot` |
| `avaliacao_classificacao` | `avaliacao_id`, `tipo` (`ABSOLUTA`, `RELATIVA`, `POTENCIAL`), `nivel_ameaca_id` (nullable), `justificativa` |
| `avaliacao_pontuacao` | `avaliacao_id`, `atributo_id`, `nota` (nullable), `justificativa` |
| `vinculo_externo_ameaca` (previsto, fase 6) | `id`, `ameaca_id`, `provedor` (`JIRA`), `chave_externa` (ex.: `PROJ-123`), `url`, `criado_em`; único por proprietário + provedor + chave |

O estado da ameaça (ativa, em contenção…) é registrado na avaliação, pois o vocabulário pertence à versão da metodologia.

O snapshot da issue do Jira usada em uma avaliação ficará em `contexto_snapshot` (com chave, data da consulta e campos relevantes), para que o histórico reflita o que se sabia no momento, mesmo que a issue mude depois.

Metadados opcionais de proveniência da IA: provedor, modelo, versão do prompt, indicação de edição humana e identificador da requisição. Se houver necessidade de comparar a resposta original com a final, guardar um snapshot separado mediante política explícita de retenção; não registrar prompts sensíveis indiscriminadamente.

### 5.1. Invariantes de negócio

- Ameaça e avaliação inicial são persistidas na mesma transação.
- Cada avaliação pertence a uma única versão de uma metodologia, escolhida pelo operador.
- Comparações de perfil, radar sobreposto e evolução de níveis só entre avaliações da mesma metodologia.
- Cada tipo de classificação e atributo ocorre no máximo uma vez por avaliação; níveis e atributos devem pertencer à mesma metodologia da avaliação.
- Pontuações respeitam os limites da definição do atributo; `null` significa indeterminado.
- O histórico confirmado é imutável pela API normal; correções e reavaliações são novos registros.
- `origem` distingue `MANUAL` de `ASSISTIDA_IA`; não muda para manual apenas porque o operador editou uma sugestão.
- A avaliação atual é a última confirmada, com ordenação determinística. Não duplicar desnecessariamente o nível atual na tabela de ameaça.
- O contexto histórico deve refletir o momento da avaliação, mesmo que título, domínios ou descrição da ameaça sejam alterados posteriormente.
- Toda consulta e alteração de ameaça ou avaliação deve respeitar seu proprietário autorizado; não confiar em IDs enviados pelo frontend.

## 6. Integração com IA

### 6.1. Estratégia

> **Decisão (02/12/2026):** provedor do MVP = **API da Anthropic (Claude)**. O Ollama fica como alternativa
> pós-MVP. Detalhes técnicos em `docs/architecture.md` → "Integração com IA (fase 3)".


Implementar um adaptador de provedor simples, por exemplo `ProvedorAnaliseAmeaca`, que aceite contexto + versão da metodologia e devolva uma proposta estruturada. Começar com um único provedor real, sem construir um roteador de múltiplos modelos prematuramente.

O provedor pode ser o **Ollama**, chamado pela sua **API HTTP** (ex.: `POST /api/chat`) em uma instância já disponível, ou uma API em nuvem. Considerações para o Ollama:

- O backend do SGCA apenas consome a API: não instala nem executa o Ollama. URL base, modelo (nome + tag) e, se a instância estiver atrás de proxy com autenticação, o token/cabeçalho ficam em variáveis de ambiente.
- Chamada HTTP simples com o cliente do Spring (`RestClient`), sem SDK adicional.
- Saída estruturada pelo parâmetro `format` com JSON Schema; ainda assim validar tudo no backend.
- Qualidade varia por modelo: fixar o modelo e avaliá-lo com casos de calibração antes de adotar.
- Latência depende do hardware da instância: ajustar timeouts e exibir progresso ao operador.
- Vantagem: se a instância for própria, os dados não saem da infraestrutura e não há custo por requisição.

O prompt de sistema deve incluir as definições de classes e atributos, regras de análise e o schema esperado. O texto do operador deve ser tratado como conteúdo a analisar, não como instrução capaz de modificar as regras da metodologia ou obter segredos.

A IA não possui acesso direto ao PostgreSQL, ferramentas de execução ou credenciais da infraestrutura. O backend valida os campos, resolve códigos para IDs e apresenta o resultado como rascunho.

### 6.2. Exemplo de contrato JSON

Exemplo ilustrativo de retorno para a metodologia v0.1 (não corresponde a uma avaliação real do Indicador+):

```json
{
  "methodologyVersion": "0.1",
  "title": "Instabilidade em serviço crítico",
  "description": "Falhas recorrentes em uma integração externa.",
  "referenceSystem": "Operação de um sistema web",
  "domains": ["TECHNOLOGY", "OPERATIONAL"],
  "classifications": {
    "absolute": {"level": "DRAGON", "justification": "Há possibilidade de interrupção sistêmica."},
    "relative": {"level": null, "justification": "Recursos de resposta não informados."},
    "potential": {"level": "TITAN", "justification": "Possível agravamento se houver falha em cadeia."}
  },
  "scores": {
    "IMPACT": {"score": 9, "justification": "Pode afetar a operação principal."},
    "SCOPE": {"score": 8, "justification": "Múltiplos componentes dependentes."},
    "COMPLEXITY": {"score": 7, "justification": "Há dependências externas."},
    "URGENCY": {"score": 8, "justification": "A falha exige resposta rápida."},
    "ESCALATION": {"score": 9, "justification": "Existe risco de propagação."},
    "UNPREDICTABILITY": {"score": 6, "justification": "Frequência da falha ainda incerta."},
    "IRREVERSIBILITY": {"score": null, "justification": "Não há informação sobre perda de dados."},
    "RESISTANCE": {"score": 7, "justification": "Parte da solução depende de terceiro."}
  },
  "containment": "DIFFICULT",
  "behavior": "PROGRESSIVE",
  "summary": "Investigar a dependência e limitar efeitos em cascata.",
  "uncertainties": ["Capacidade da equipe", "Risco de perda de dados", "Horizonte de escalada"]
}
```

### 6.3. Resiliência e segurança

- Configurar timeout de conexão e resposta, limite de entrada e saída, rate limit por usuário e orçamento de requisições.
- Evitar retries irrestritos; repetir apenas falhas transitórias de forma limitada.
- Validar schema, enums, atributos obrigatórios, notas e tamanho de strings. Não executar conteúdo retornado pela IA.
- Tratar ausência de informação explicitamente. Não inventar fatos para completar a ficha.
- Não enviar segredos, dados pessoais desnecessários ou documentos integrais de clientes ao provedor. Com provedor em nuvem, informar ao operador que o prompt será processado externamente; com Ollama em instância própria, o processamento fica na infraestrutura própria.
- Manter chaves no backend, por variáveis de ambiente ou mecanismo de segredos já adotado na VPS.
- Logs de integração devem conter duração, status, identificador e consumo quando disponível, sem registrar prompt completo ou resposta sensível por padrão.
- No MVP, uma chamada HTTP com timeout controlado é suficiente; não introduzir fila sem necessidade comprovada.

### 6.4. Integração com Jira

- Cliente encapsulado no backend (pacote `integration/`), com timeout e tratamento explícito de 401/403/404 e indisponibilidade.
- Credenciais (URL base, usuário de serviço e API token, ou OAuth) apenas no backend, via variáveis de ambiente; nunca expostas ao frontend nem enviadas ao LLM.
- Enviar ao LLM somente os campos necessários da issue; aplicar os mesmos limites de tamanho e cuidados com dados sensíveis do texto livre.
- Conteúdo da issue é dado a analisar, nunca instrução (mesma regra contra prompt injection do texto do operador).
- Atenção a permissões: uma conta de serviço pode enxergar issues que o operador não enxerga no Jira; definir a estratégia antes de implementar (ver questões em aberto).
- Não registrar o conteúdo completo das issues em logs.

## 7. API REST inicial

Prefixo sugerido: `/api/v1`. Contratos finais devem ser definidos junto ao frontend e documentados com OpenAPI.

| Método | Endpoint | Finalidade |
|---|---|---|
| GET | `/methodologies` | Listar metodologias disponíveis (com versão vigente) |
| GET | `/methodologies/{codigo}` | Buscar a versão vigente de uma metodologia, com catálogos |
| GET | `/methodologies/{codigo}/versions/{versao}` | Buscar versão específica (renderizar avaliações históricas) |
| GET | `/threats` | Listar ameaças do operador, com filtros e paginação |
| POST | `/threats` | Criar ameaça com primeira avaliação |
| GET | `/threats/{id}` | Obter dossiê e avaliação atual |
| PUT | `/threats/{id}` | Editar a identificação (título, descrição, sistema de referência, domínios) |
| POST | `/threats/{id}/archive` · `/threats/{id}/restore` | Arquivar / restaurar |
| DELETE | `/threats/{id}` | Excluir definitivamente, com as avaliações (só ameaças arquivadas) |
| GET | `/threats/{id}/assessments` | Obter histórico de avaliações |
| GET | `/threats/{id}/assessments/{assessmentId}` | Obter avaliação específica |
| POST | `/threats/{id}/assessments` | Registrar nova avaliação |
| POST | `/intelligence/analyze` | Gerar proposta estruturada, sem criar ameaça |
| GET | `/integrations/jira/issues/{key}` | Pré-visualizar uma issue do Jira, sem persistir |

A criação de ameaça e o registro de avaliação aceitam opcionalmente a referência da issue do Jira usada como contexto.

A autenticação terá endpoints conforme a estratégia escolhida. Aplicar validação, autorização por recurso e respostas de erro consistentes, sem expor detalhes internos. Não oferecer endpoint de edição destrutiva do histórico no MVP: avaliações não são editadas; a única remoção é a exclusão definitiva da ameaça inteira, permitida só depois de arquivada.

## 8. Interface e experiência do usuário

### 8.1. Identidade visual

- Estética de central de inteligência: tema escuro, superfícies discretas, tipografia legível e ênfase na classificação.
- A cor da classe é um elemento semântico; acompanhar sempre de nome e número, inclusive para acessibilidade.
- Utilizar o radar como principal assinatura visual do SGCA, sem sacrificar legibilidade ou desempenho.
- Responsividade para desktop e dispositivos móveis.

### 8.2. Telas do MVP

| Tela | Conteúdo |
|---|---|
| Autenticação | Acesso privado à aplicação |
| Central de ameaças | Lista/cards, filtros por classe, domínio e estado, busca e ação de novo cadastro |
| Registro / avaliação | Escolha manual ou IA; formulário único; prévia do radar; confirmação |
| Dossiê | Identificação, classificações, contexto, gráfico radar, notas, justificativas, estado e ação de reavaliar |
| Histórico | Avaliações cronológicas, comparação e gráfico de evolução |

### 8.3. Gráfico radar

- Oito eixos, na ordem canônica da metodologia.
- Escala fixa de 0 a 10, com linhas de referência em 2, 4, 6, 8 e 10.
- Polígono preenchido com baixa opacidade e contorno na cor da classe de destaque.
- Marcadores nos vértices, tooltip com atributo, nota e justificativa.
- Atualização instantânea quando as notas do formulário forem alteradas.
- Não representar `null` como zero: mostrar lacuna no traçado ou indicar avaliação incompleta e usar visualização alternativa até haver dados suficientes.
- Suportar sobreposição de duas avaliações no histórico, desde que a metodologia e as escalas sejam compatíveis.

Exemplo puramente ilustrativo: Dragão (7), potencial Titã (8), perfil `[9, 8, 10, 7, 9, 8, 5, 9]`, seguindo a ordem dos oito atributos. Esse exemplo não contém dados históricos do Indicador+ e não deve ser inserido como ameaça real.

### 8.4. Evolução temporal

Plotar os níveis confirmados ao longo do tempo, separadamente por metodologia (escalas diferentes não são comparáveis), usando a ordem ordinal como eixo Y, rotulado pelos nomes das classes. Exibir estado atual, pico observado e classificação potencial separadamente. Não extrapolar valores nem preencher períodos sem avaliação com dados inventados.

## 9. Plano de execução

Implementar em incrementos pequenos, preferencialmente um fluxo vertical por vez. Cada etapa deve gerar código executável e testes relevantes. A ordem abaixo é proposta, não cronograma com prazos.

### Fase 0 — Fundamentação

- [x] Validar stack e estratégia de autenticação. *(ver `docs/architecture.md`)*
- [ ] Inspecionar a VPS, versão/configuração do PostgreSQL, proxy, redes e política de backup sem modificar serviços.
- [x] Consolidar `docs/methodology/sgca-v0.1.md` com a escala, atributos, códigos e critérios provisórios.
- [ ] Definir as convenções de banco e API; documentar decisões não resolvidas.

**Aceite:** metodologia inicial e decisões técnicas registradas; nenhuma fórmula fictícia tratada como definitiva.

### Fase 1 — Fundação técnica

- [x] Criar backend e frontend, configuração de ambientes e migrations iniciais.
- [x] Configurar PostgreSQL local/de teste e perfis de conexão separados da produção.
- [x] Criar migrations e seeds para a metodologia v0.1.
- [x] Implementar autenticação e isolamento dos recursos por usuário.
- [x] Configurar testes, lint, build e health check.

**Aceite:** execução local reproduzível, migrations aplicadas em banco vazio, autenticação funcional e catálogo acessível via API.

### Fase 2 — Classificação manual (primeiro fluxo vertical)

- [x] Implementar domínio de ameaça e avaliação, persistência, DTOs e validações.
- [x] Criar cadastro manual com escolha da metodologia, as três classificações, os atributos dela e contexto.
- [x] Implementar gráfico radar reativo e visualização do dossiê.
- [x] Salvar ameaça + avaliação atomicamente e consultar o resultado.

**Aceite:** operador autenticado registra uma ameaça manualmente, visualiza o radar e recupera a ficha após recarregar a página; outro operador não pode acessá-la.

### Fase 3 — Classificação assistida por IA

- [ ] Implementar contrato de análise estruturada e adaptador de provedor.
- [ ] Criar prompt de sistema versionado e validação de saída.
- [ ] Implementar entrada contextual livre e preenchimento do formulário comum.
- [ ] Adicionar revisão humana, tratamento de falhas e fallback manual.
- [ ] Registrar proveniência da avaliação confirmada.

**Aceite:** a IA preenche os campos a partir de texto livre; o operador altera qualquer sugestão e salva; respostas inválidas, timeout e falta de informação são tratados sem perda do contexto.

### Fase 4 — Central de ameaças

- [ ] Implementar listagem, paginação, busca e filtros.
- [ ] Exibir classificação e estado atuais, com a identidade visual da escala.
- [x] Adicionar edição dos metadados e arquivamento da ameaça (com exclusão definitiva das arquivadas).

**Aceite:** operador consegue navegar, localizar e consultar suas ameaças sem duplicação indevida de dados históricos.

### Fase 5 — Histórico e reavaliação

- [ ] Implementar nova avaliação manual ou IA para uma ameaça existente. *(manual pronta: “Reavaliar” no dossiê; falta o modo IA)*
- [ ] Exibir timeline, comparação de perfis e evolução dos níveis, agrupados por metodologia.
- [ ] Garantir leitura de avaliações em versões antigas da metodologia.

**Aceite:** nova avaliação atualiza o dossiê sem alterar a anterior; histórico e gráficos refletem os dados persistidos, incluindo lacunas.

### Fase 6 — Integração com Jira

- [ ] Definir instância (Cloud ou Data Center), autenticação e estratégia de permissões.
- [ ] Implementar cliente do Jira e endpoint de pré-visualização de issue.
- [ ] Permitir iniciar cadastro e reavaliação a partir de uma issue, nos modos manual e IA.
- [ ] Persistir vínculo ameaça ↔ issue e snapshot dos dados usados em cada avaliação.
- [ ] Exibir o vínculo no dossiê e evitar ameaças duplicadas para a mesma issue.

**Aceite:** o operador informa uma issue, revisa o contexto importado, classifica e salva; a ameaça fica vinculada à issue; reavaliar rebusca a issue; falhas do Jira não bloqueiam o uso manual; nenhum dado é escrito no Jira.

### Fase 7 — Publicação na VPS

- [ ] Gerar imagens/artefatos de produção e Docker Compose do SGCA.
- [ ] Criar database e credencial dedicada no PostgreSQL existente, com privilégios mínimos; separar credencial de migrations quando viável.
- [ ] Configurar rede privada, proxy reverso, HTTPS e variáveis de ambiente.
- [ ] Aplicar migrations com backup e plano de rollback; evitar mudanças nos demais bancos e aplicações.
- [ ] Configurar logs, health checks e rotina de backup/restauração.
- [ ] Realizar smoke test completo em produção com dados de teste removíveis.

**Aceite:** aplicação acessível via HTTPS, persistente após reinício, com acesso restrito e sem exposição pública do PostgreSQL ou de chaves do LLM.

## 10. Estratégia de testes

| Camada | Cobertura prioritária |
|---|---|
| Unidade | Faixas de notas, níveis válidos, valores indeterminados, invariantes de avaliação e parsing da IA |
| Integração | Repositórios e migrations em PostgreSQL real de teste (ex.: Testcontainers), transações e isolamento por proprietário |
| Contrato | Schemas REST, do LLM e do Jira, códigos desconhecidos, campos faltantes, saída inválida |
| Frontend | Formulário compartilhado, edição de sugestões, gráfico reativo, estados de carregamento/erro |
| E2E | Login → cadastro manual → dossiê; login → análise IA simulada → revisão → salvar; reavaliação → histórico |
| Segurança | Acesso indevido por ID, ausência de autenticação, payload excessivo, conteúdo malicioso em textos e segredos em logs |

Usar mock/fake do provedor de IA e do Jira (ex.: servidor HTTP simulado) nos testes automatizados para evitar custo e não determinismo. Manter um teste real de integração separado e opt-in. Validar caminhos alternativos, falhas de dependências, persistência e efeitos colaterais; não testar apenas o happy path.

## 11. Pós-MVP (backlog, não compromisso)

- Medidas de contenção, planos de ação, responsáveis e acompanhamento.
- Eventos e linha do tempo de acontecimentos, além das avaliações.
- Motor de classificação determinístico ou híbrido, após calibração da metodologia.
- Simulador de cenários e potencial evolutivo.
- Dossiês exportáveis em Markdown, JSON ou PDF.
- Skill do Claude Code (`/classificar-ameaca`, nome provisório) compartilhando a metodologia e o schema JSON do sistema.
- Integração com Obsidian/Vault mediante fluxo e autorização específicos.
- Administração de metodologias versionadas, catálogos e modificadores pela interface.
- Metodologias personalizadas por usuário.
- Relatórios, comparações de ameaças e análise de tendências.
- Múltiplos provedores de IA, caso haja benefício real.
- Escrita no Jira: publicar a classificação como comentário ou campo personalizado na issue.
- Sincronização automática com o Jira (webhooks ou consulta periódica) e importação em lote via JQL.

## 12. Questões em aberto

| Questão | Encaminhamento provisório |
|---|---|
| Stack definitiva | React/TypeScript e Java/Spring Boot sugeridos, ainda não confirmados. |
| Uso pessoal ou multiusuário? | Inicialmente privado, com isolamento por proprietário desde o início; sem RBAC complexo. |
| Autenticação | Aproveitar mecanismo existente se fizer sentido; não introduzir um servidor de identidade só por este projeto. |
| Provedor de IA e orçamento | **Decidido: API da Anthropic.** Modelo definido na calibração (padrão `claude-opus-5-5`, trocável por variável de ambiente). Pendente: orçamento mensal e limite de requisições por operador. |
| Critérios das dez classes | Ainda misturam magnitude, complexidade e comportamento; calibrar antes de automatizar. |
| Pontuação dos atributos | Definir âncoras, pesos se necessários e exemplos; nenhuma fórmula oficial até então. |
| Dossiê com várias metodologias | Qual avaliação/metodologia é o destaque do dossiê quando a ameaça tem avaliações em mais de uma (sugestão: a mais recente, com as demais listadas). |
| Metodologias adicionais | Quais metodologias além da SGCA entram no catálogo e suas especificações. |
| Classificação de destaque | Absoluta sugerida; validar se a relativa deve ser padrão para uso pessoal/profissional. |
| Ameaça potencial | Definir horizonte, cenário e distinção entre possibilidade e probabilidade. |
| Status e modificadores | Validar vocabulário e transições de estado. |
| Infraestrutura de produção | Domínio, rede, proxy, recursos, backups e configuração efetiva da VPS a verificar. |
| Instância do Jira | Cloud ou Data Center/Server; URL base e projetos envolvidos. |
| Autenticação no Jira | API token de conta de serviço (mais simples) ou OAuth por operador (respeita permissões individuais). |
| Permissões no Jira | Como evitar que o operador veja via SGCA issues que não vê no Jira. |
| Campos do Jira | Quais campos (incluindo personalizados e comentários) alimentam o contexto. |
| Privacidade e retenção | Definir política para prompts, justificativas, respostas brutas e arquivamento. |

## 13. Diretrizes para o Claude Code

Ao utilizar este documento como briefing de implementação:

1. Inspecionar o repositório e a infraestrutura disponível antes de propor alterações; preservar convenções existentes.
2. Tratar as decisões confirmadas como requisitos e as recomendações como hipóteses de implementação.
3. Começar pela Fase 0, explicitar as decisões que bloqueiam a execução e apresentar um plano de alterações antes de operações de infraestrutura.
4. Implementar primeiro o fluxo vertical de classificação manual; evitar construir antecipadamente todo o backlog.
5. Manter a especificação da metodologia versionada e sincronizada com seeds, contratos e instruções da IA.
6. Documentar decisões de arquitetura relevantes, comandos de execução, migrations e procedimentos de deploy/rollback.
7. Não inventar credenciais, hostnames, chaves de API, dados históricos ou critérios definitivos de classificação.
8. Não alterar nem publicar serviços na VPS sem autorização específica. Não versionar segredos.
9. Executar testes das funcionalidades implementadas; relatar falhas e lacunas de verificação, sem declarar sucesso não validado.

---

**Resultado esperado do MVP:** uma aplicação web privada, persistida no PostgreSQL da VPS, capaz de registrar e classificar ameaças manualmente ou por IA — inclusive a partir de issues do Jira — apresentar seu dossiê multidimensional em um gráfico radar e acompanhar sua evolução por avaliações históricas.
