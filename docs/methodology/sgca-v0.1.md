# Metodologia SGCA — v0.1 (rascunho)

> Código da metodologia no sistema: `SGCA`. É a primeira de um catálogo que pode ter N metodologias.

> Estado: **rascunho em elaboração**. Esta versão define apenas o vocabulário
> (classes, atributos e modificadores). Não há fórmula de classificação: as classes
> são escolhidas pelo operador (ou propostas pela IA e revisadas por ele).
>
> Fonte de verdade para o seed `backend/src/main/resources/db/migration/V3__semear_metodologia_sgca_v0_1.sql`.
> Mudanças de conteúdo geram uma **nova versão** (nova migration), nunca edição desta.

## 1. Escala de ameaças

| Ordem | Código | Classe | Descrição | Cor |
|---:|---|---|---|---|
| 1 | `RAT` | Rato | Incômodo localizado, consequências insignificantes. | `#92979F` |
| 2 | `WOLF` | Lobo | Ameaça pontual que exige atenção. | `#82949C` |
| 3 | `TIGER` | Tigre | Ameaça relevante, mas administrável. | `#4DAA83` |
| 4 | `CHIMERA` | Quimera | Ameaça complexa, com múltiplas frentes de atuação. | `#91AE45` |
| 5 | `DEMON` | Demônio | Comprometimento grave de uma operação ou estrutura. | `#C7A13D` |
| 6 | `HYDRA` | Hidra | Ameaça que se multiplica e produz efeitos em cascata. | `#DA8635` |
| 7 | `DRAGON` | Dragão | Ameaça sistêmica, exigindo mobilização extraordinária. | `#D65A46` |
| 8 | `TITAN` | Titã | Capacidade de destruir estruturas fundamentais. | `#BC3C49` |
| 9 | `LEVIATHAN` | Leviatã | Ameaça existencial com possibilidades restritas de contenção. | `#943A78` |
| 10 | `GOD` | Deus | Ameaça absoluta à continuidade do sistema. | `#7851B5` |

A ordem permite comparar níveis e plotar evolução; **não** implica distâncias iguais entre eles.
A cor é semântica, mas a interface sempre a acompanha de nome e número.

## 2. Perfil dimensional

Notas inteiras de 0 a 10; maior nota = maior criticidade. `null` = indeterminado (nunca tratado como zero).

| Ordem | Código | Atributo | O que avalia |
|---:|---|---|---|
| 1 | `IMPACT` | Impacto | Magnitude dos danos. |
| 2 | `SCOPE` | Abrangência | Quantidade e extensão das estruturas afetadas. |
| 3 | `COMPLEXITY` | Complexidade | Dificuldade de compreensão e resolução. |
| 4 | `URGENCY` | Urgência | Quão limitada é a janela de resposta. |
| 5 | `ESCALATION` | Escalabilidade | Potencial de agravamento e efeitos em cascata. |
| 6 | `UNPREDICTABILITY` | Imprevisibilidade | Grau de incerteza sobre o comportamento e os desdobramentos. |
| 7 | `IRREVERSIBILITY` | Irreversibilidade | Dificuldade de reparar os danos. |
| 8 | `RESISTANCE` | Resistência | Dificuldade de neutralização ou contenção. |

Âncoras de pontuação por faixa e exemplos de calibração: **pendentes**.

## 3. Classificações independentes

| Código | Rótulo | Definição |
|---|---|---|
| `ABSOLUTA` | Absoluta | Gravidade dos danos no sistema de referência, independentemente da preparação do operador. |
| `RELATIVA` | Relativa | Gravidade diante dos recursos, capacidades e limitações de quem a enfrenta. |
| `POTENCIAL` | Potencial | Classe que a ameaça pode atingir se não for contida, no cenário e horizonte descritos. |

Cada uma pode ser desconhecida (`null`). Destaque provisório do dossiê: classificação absoluta.

## 4. Contexto e modificadores

- **Domínios** (catálogo global, expansível): `TECHNOLOGY` Tecnologia, `OPERATIONAL` Operacional,
  `FINANCIAL` Financeiro, `PROFESSIONAL` Profissional, `PERSONAL` Pessoal, `REPUTATIONAL` Reputacional,
  `SECURITY` Segurança, `SOCIAL` Social.
- **Contenção**: `EASY` Fácil, `MODERATE` Moderada, `DIFFICULT` Difícil, `EXTREME` Extrema, `UNDETERMINED` Indeterminada.
- **Comportamento**: `STABLE` Estável, `PROGRESSIVE` Progressivo, `REGRESSIVE` Regressivo,
  `OSCILLATING` Oscilante, `UNDETERMINED` Indeterminado.
- **Estado da ameaça**: `ACTIVE` Ativa, `IN_CONTAINMENT` Em contenção, `CONTAINED` Contida, `NEUTRALIZED` Neutralizada.

## 5. Regra de classificação

Nenhuma fórmula nesta versão. A média dos atributos **não** determina a classe.

## 6. Questões em aberto

Ver seção 12 do [plano de implementação](../SGCA-plano-de-implementacao.md) (critérios das classes, âncoras dos atributos,
horizonte da classificação potencial, vocabulário de estados).
