# Metodologia SGCA — v0.2 (rascunho)

> Código da metodologia no sistema: `SGCA`.

> Estado: **vigente**. Fonte de verdade para o seed
> `backend/src/main/resources/db/migration/V8__semear_metodologia_sgca_v0_2.sql`. A [v0.1](sgca-v0.1.md) continua
> valendo para as avaliações já feitas nela. Mudanças de conteúdo geram uma **nova versão** (nova migration), nunca
> edição desta.

## 1. Sistema de referência

É a estrutura que a ameaça pode atingir e cuja continuidade está em jogo: um produto, um time, uma empresa, uma
pessoa, uma família, uma obra, um evento. Não precisa ser software. Toda estrutura assim tem:

- um **propósito** (algo que faz ou mantém);
- **partes**, algumas delas **funções centrais**, sem as quais o propósito deixa de ser cumprido;
- uma **continuidade** que pode ser interrompida.

Regras:

- **Obrigatório.** Sem sistema de referência não há classificação.
- **Escolha livre.** A metodologia não impõe granularidade, mas a escolha pesa mais que qualquer nota: a mesma
  ameaça muda de classe quando muda o sistema (a saída do líder técnico pode ser Demônio para o time e Rato para
  o grupo econômico).
- **Pertence à ameaça.** Avaliar a mesma ameaça contra outro sistema é cadastrar outra ameaça.

## 2. Escala de ameaças

A classe mede o **poder geral** da ameaça **em relação ao sistema de referência**. Os nomes são só rótulos dos
degraus: Hidra não precisa se multiplicar, Quimera não precisa ter várias frentes.

| Ordem | Código | Classe | O que é atingido | Esforço de recuperação | Cor |
|---:|---|---|---|---|---|
| 1 | `RAT` | Rato | Algo imperceptível ou cosmético: quem depende do sistema não nota | Rotina, quase nenhum | `#92979F` |
| 2 | `WOLF` | Lobo | Um ponto específico que quem depende do sistema percebe | Pontual: uma ação simples resolve | `#82949C` |
| 3 | `TIGER` | Tigre | Uma parte importante para, funciona mal ou fica comprometida (inclui expectativas e reputação) | Dedicado: exige preparação ou trabalho planejado | `#4DAA83` |
| 4 | `CHIMERA` | Quimera | Várias partes não centrais | Dedicado e prolongado | `#91AE45` |
| 5 | `DEMON` | Demônio | Uma função central | Extraordinário; algumas perdas ficam | `#C7A13D` |
| 6 | `HYDRA` | Hidra | Várias funções centrais; o sistema opera degradado | Extraordinário e prolongado; perdas permanentes relevantes | `#DA8635` |
| 7 | `DRAGON` | Dragão | O sistema como um todo | Mobilização total; recuperação incompleta | `#D65A46` |
| 8 | `TITAN` | Titã | Estruturas fundamentais destruídas | Só reconstruindo partes essenciais | `#BC3C49` |
| 9 | `LEVIATHAN` | Leviatã | A continuidade do sistema | Sobrevivência improvável; se sobreviver, vira outro sistema | `#943A78` |
| 10 | `GOD` | Deus | O sistema deixa de existir | Impossível | `#7851B5` |

- **Função central pesa mais que partes não centrais**, em qualquer quantidade (Demônio > Quimera).
- **Leviatã × Deus:** no Leviatã o sistema provavelmente acaba e, se sobreviver, é outro (a empresa só se salva
  vendendo o negócio principal); no Deus ele acaba (falência).
- A ordem permite comparar níveis e plotar evolução; **não** implica distâncias iguais entre eles.
- A cor é semântica, mas a interface sempre a acompanha de nome e número.

## 3. Como classificar

As três classificações usam a mesma tabela. Cada uma pode ser desconhecida (`null`). Destaque provisório do
dossiê: classificação absoluta.

### 3.1. Absoluta

Ignora quem enfrenta a ameaça.

1. **Classe-base pelo dano plausível agora:** a linha da tabela que descreve o que a ameaça, no estado atual,
   atinge e quanto esforço custaria recuperar (atributos de **dano**). Para um **risco**, é o dano se ele se
   materializasse hoje.
2. **Ajuste de no máximo ±1 classe**, pesando nesta ordem:
   1. **dificuldade intrínseca de vencer** (atributos de **dificuldade**, sem considerar os recursos de ninguém);
   2. **crescimento já em curso** (comportamento `PROGRESSIVE`: a ameaça está piorando agora);
   3. **urgência** (atributo `URGENCY`).

A ponderação é um guia para o julgamento, não um cálculo. A média das notas dos atributos **não** determina a
classe.

### 3.2. Relativa

Considera os recursos de quem enfrenta (equipe, dinheiro, conhecimento, preparo). Mesma tabela, outra pergunta:
*considerando o que você tem, que dano vai de fato acontecer e quanto esforço custará recuperar?* Pode diferir da
absoluta em várias classes, para cima ou para baixo; não há limite de ajuste.

### 3.3. Potencial

O **teto** da ameaça: a classe do **pior desfecho plausível** (não o pior imaginável) se **nenhuma resposta**
for dada, ignorando o que já foi feito.

- **Sem prazo.** Não importa quando o teto é atingido; a velocidade aparece em `URGENCY` e no comportamento.
- **Intrínseca**, como as notas: o efeito das respostas aparece no estado e na classificação relativa.
- Trata de possibilidade, não de probabilidade (seção 6).

### 3.4. Exemplos

- **Infiltração no teto que piora a cada chuva** (sistema: a casa). Hoje mancha a parede (base Lobo); como está
  crescendo, absoluta **Tigre**. O balde e a lona não contam para a potencial: sem nenhuma resposta, o pior
  desfecho plausível é apodrecer a viga, potencial **Demônio**.
- **Ransomware criptografa todos os servidores** (sistema: a empresa). Absoluta **Dragão**. Relativa **Tigre** para
  quem tem backup offline testado e plano de resposta; **Dragão** ou pior para quem não tem.

### 3.5. Calibração da classe absoluta

| Sistema | Caso | Absoluta | Por quê |
|---|---|---|---|
| Produto de software | Log poluído, ícone com cor errada, erro de digitação; erro que o cliente não percebeu | Rato | Imperceptível ou cosmético. Em software, se é ameaça, quase sempre já é Lobo. |
| Produto de software | Exportar em PDF quebrou; exportar em CSV funciona | Lobo | Ponto específico que o usuário percebe, mesmo com alternativa. |
| Carreira | Reprovado na certificação pedida pelo chefe para o semestre; refazer em 30 dias | Tigre | Atinge expectativa e avaliação (parte importante) e exige preparação para recuperar. |
| Empresa | Cliente com 40% da receita não renova; contrato acaba em 3 meses | Demônio | Função central (principal fonte de receita); recuperação extraordinária. |
| Família | Quem provê a renda principal perdeu o emprego | Demônio | Função central (a renda). A reserva financeira só conta na relativa. |
| Produto de software | Atualização de biblioteca quebrou 4 telas secundárias; login, cadastro e pagamento funcionam | Quimera | Várias partes não centrais ao mesmo tempo. |
| Empresa | Ataque derrubou o ERP: faturamento, estoque e folha param; vendas seguem no papel | Hidra | Várias funções centrais; a empresa opera degradada. |
| Carreira | Demissão por justa causa noticiada na imprensa do setor | Dragão | A carreira como um todo; recuperação longa e incompleta. |
| Empresa | Incêndio destruiu a única fábrica; equipe, marca e clientes intactos | Titã | Estrutura fundamental destruída; só se recupera reconstruindo. |
| Empresa | Regulador cassou a licença no único mercado em que atua | Leviatã | Sobrevivência improvável; se sobreviver, será outra empresa. |
| Produto de software | Produto será descontinuado em 6 meses, sem substituto | Deus | O sistema deixa de existir. |

### 3.6. Calibração da relativa e da potencial

| Sistema | Caso | Classe | Por quê |
|---|---|---|---|
| Família | Renda principal perdida (absoluta Demônio), com reserva de 12 meses e profissão muito procurada | Relativa **Tigre** | Com esses recursos, recolocar-se exige esforço dedicado, mas a renda não falta. |
| Produto de software (risco) | Certificado TLS expira em 10 dias, sem renovação automática | Potencial **Dragão** | Sem nenhuma resposta, o produto inteiro fica inacessível indefinidamente. |

## 4. Perfil dimensional

Notas inteiras de 0 a 10; maior nota = maior criticidade. `null` = indeterminado (nunca tratado como zero).
As notas são **intrínsecas**: descrevem a ameaça em si, sem considerar os recursos de quem a enfrenta (o que muda
com os recursos aparece na classificação relativa, na contenção e em recursos disponíveis).

Os atributos são agrupados pelo papel que têm na classificação (seção 3.1); a ordem abaixo é a dos eixos do radar.

| Ordem | Grupo | Código | Atributo | O que avalia |
|---:|---|---|---|---|
| 1 | Dano | `IMPACT` | Impacto | Quão essencial é o que é atingido, do detalhe periférico à continuidade do sistema. |
| 2 | Dano | `SCOPE` | Abrangência | Quanto do sistema é atingido, de um ponto ao sistema todo. |
| 3 | Dano | `IRREVERSIBILITY` | Irreversibilidade | Esforço para recuperar o que foi atingido, da rotina ao impossível. |
| 4 | Dificuldade | `COMPLEXITY` | Complexidade | Dificuldade de entender a ameaça e montar a resposta. |
| 5 | Dificuldade | `RESISTANCE` | Resistência | Dificuldade de neutralizar ou conter a ameaça em si. |
| 6 | Dificuldade | `UNPREDICTABILITY` | Imprevisibilidade | Quanto a ameaça age de forma errática ou muda de comportamento. |
| 7 | Dinâmica | `ESCALATION` | Escalabilidade | Até onde a ameaça pode se agravar ou se espalhar se não for contida. Sustenta a classe potencial. |
| 8 | Dinâmica | `URGENCY` | Urgência | Quão curta é a janela de resposta. |

- **Imprevisibilidade ≠ incerteza de quem avalia.** Falta de informação vai no campo de texto *incertezas*.

### 4.1. Âncoras

Âncoras em 0, 3, 5, 7 e 10; notas intermediárias por interpolação. **0 = ausência** da característica (vazio
continua sendo indeterminado). Nos atributos de dano, a nota acompanha a ordem da classe: 3, 5, 7 e 10
correspondem a Tigre, Demônio, Dragão e Deus.

**Impacto** — quão essencial é o que é atingido.

| Nota | Âncora | Exemplo |
|---:|---|---|
| 0 | Nada é atingido. | — |
| 3 | Uma parte importante, inclusive expectativas ou reputação. | Reprovar na certificação pedida pelo chefe. |
| 5 | Uma função central. | Perder o cliente que traz 40% da receita. |
| 7 | A capacidade de o sistema cumprir seu propósito. | Demissão por justa causa noticiada no setor. |
| 10 | A existência do sistema. | Produto descontinuado. |

**Abrangência** — quanto do sistema é atingido.

| Nota | Âncora | Exemplo |
|---:|---|---|
| 0 | Nada é atingido. | — |
| 3 | Uma parte. | A área de relatórios de um produto. |
| 5 | Várias partes. | Quatro telas secundárias quebradas. |
| 7 | A maior parte do sistema. | ERP fora; só as vendas seguem, no papel. |
| 10 | O sistema inteiro. | Site inacessível para todos. |

**Irreversibilidade** — esforço para recuperar o que foi atingido.

| Nota | Âncora | Exemplo |
|---:|---|---|
| 0 | Nada a recuperar; se desfaz sozinho. | — |
| 3 | Esforço dedicado; recuperação completa. | Estudar e refazer a prova. |
| 5 | Esforço extraordinário; algumas perdas ficam. | Substituir o cliente principal. |
| 7 | Recuperação longa e incompleta. | Reconstruir a reputação no setor. |
| 10 | Impossível. | Produto desligado. |

**Complexidade** — dificuldade de entender a ameaça e montar a resposta.

| Nota | Âncora | Exemplo |
|---:|---|---|
| 0 | Causa e resposta óbvias. | — |
| 3 | Causa clara; a resposta exige planejamento. | Certificado TLS sem renovação automática. |
| 5 | A causa exige investigação. | Bug intermitente em produção. |
| 7 | Várias causas interligadas; exige várias especialidades. | Queda de vendas com causas comerciais, de produto e de mercado. |
| 10 | Não se sabe a causa nem por onde começar. | — |

**Resistência** — o que é preciso para neutralizar a ameaça em si.

| Nota | Âncora | Exemplo |
|---:|---|---|
| 0 | Some sozinha. | Pico de acessos passageiro. |
| 3 | Uma ação conhecida resolve. | Renovar o certificado TLS. |
| 5 | Exige especialista ou esforço coordenado. | Restaurar o ERP após um ataque. |
| 7 | Só se neutraliza em parte, com recursos extraordinários. | Reverter um escândalo de reputação. |
| 10 | Não há meio conhecido; só conviver. | Doença crônica sem cura. |

**Imprevisibilidade** — quanto a ameaça age de forma errática.

| Nota | Âncora | Exemplo |
|---:|---|---|
| 0 | Comportamento constante. | — |
| 3 | Varia dentro de um padrão conhecido. | Picos sazonais de acesso. |
| 5 | Muda às vezes, sem aviso. | Fornecedor instável. |
| 7 | Muda com frequência; padrões não se sustentam. | Mercado em crise. |
| 10 | Adversarial: reage e se adapta à resposta. | Atacante humano. |

**Escalabilidade** — até onde a ameaça pode se agravar, medida pela distância entre a classe absoluta e a
potencial.

| Nota | Âncora | Exemplo |
|---:|---|---|
| 0 | Não piora: potencial = absoluta. | Erro de digitação na interface. |
| 3 | Pode subir 1 classe. | Lobo que pode virar Tigre. |
| 5 | Pode subir 2 classes. | Infiltração: Tigre hoje, Demônio sem resposta. |
| 7 | Pode subir 3 ou 4 classes. | Tigre que pode virar Dragão. |
| 10 | Pode subir 5 classes ou mais, ou chegar a Deus. | Vazamento de dados que pode encerrar a empresa. |

**Urgência** — janela de resposta comparada ao tempo que a resposta exige.

| Nota | Âncora | Exemplo |
|---:|---|---|
| 0 | Não há janela: pode esperar indefinidamente. | Ícone com a cor errada. |
| 3 | Janela muitas vezes maior que o tempo da resposta. | Certificado expira em 10 dias; renovar leva minutos. |
| 5 | Janela algumas vezes maior; dá para planejar, sem folga para adiar. | Prova refeita em 30 dias; preparar-se leva duas semanas. |
| 7 | Janela do tamanho da resposta; qualquer atraso estoura. | Contrato acaba em 3 meses; conquistar outro cliente leva 3 meses. |
| 10 | Janela fechada ou menor que a resposta: o dano chega antes. | Ransomware criptografando agora. |

## 5. Contexto e modificadores

- **Domínios** (catálogo global, expansível): `TECHNOLOGY` Tecnologia, `OPERATIONAL` Operacional,
  `FINANCIAL` Financeiro, `PROFESSIONAL` Profissional, `PERSONAL` Pessoal, `REPUTATIONAL` Reputacional,
  `SECURITY` Segurança, `SOCIAL` Social.
- **Contenção** — dificuldade de conter a ameaça **com os recursos de quem a enfrenta**; é a contrapartida
  relativa da Resistência. Ex.: ransomware tem Resistência 8, mas Contenção Fácil para quem tem backup offline
  testado. `EASY` Fácil, `MODERATE` Moderada, `DIFFICULT` Difícil, `EXTREME` Extrema, `UNDETERMINED` Indeterminada.
- **Comportamento** — trajetória **observada agora** (a Escalabilidade é o que *pode* acontecer). `PROGRESSIVE`
  é o "crescimento já em curso" do ajuste da absoluta. `STABLE` Estável, `PROGRESSIVE` Progressivo,
  `REGRESSIVE` Regressivo, `OSCILLATING` Oscilante, `UNDETERMINED` Indeterminado.
- **Estado da ameaça** — o mesmo vocabulário para incidentes e riscos:

  | Código | Estado | Incidente | Risco |
  |---|---|---|---|
  | `ACTIVE` | Ativa | Acontecendo, sem resposta efetiva | Aberto, monitorado |
  | `IN_CONTAINMENT` | Em contenção | Resposta em andamento | Mitigação em andamento |
  | `CONTAINED` | Contida | Sob controle, ainda presente | Mitigado, ainda possível |
  | `NEUTRALIZED` | Neutralizada | Encerrado | Eliminado |

## 6. Natureza e probabilidade

O SGCA serve para **incidentes** (já está acontecendo) e **riscos** (pode acontecer). Cada **avaliação** registra
a natureza naquele momento; quando um risco se materializa, uma reavaliação da **mesma ameaça** muda a natureza
para incidente, e o histórico mostra a passagem.

- **Natureza** (obrigatória): `RISK` Risco, `INCIDENT` Incidente.
- **Probabilidade** — chance de o risco se materializar; só para riscos (vazia em incidentes):
  `RARE` Rara, `UNLIKELY` Improvável, `POSSIBLE` Possível, `LIKELY` Provável, `ALMOST_CERTAIN` Quase certa,
  `UNDETERMINED` Indeterminada.

A probabilidade **não altera a classe**: a classe mede o poder da ameaça se ela acontecer, e a probabilidade fica
ao lado. Para priorizar, a interface mostra as duas juntas (ex.: matriz classe × probabilidade). A classificação
potencial trata de possibilidade (até onde pode chegar), não de probabilidade.

Exemplo — *o único dev que conhece a cobrança pode sair* (sistema: o produto):

| Quando | Natureza | Probabilidade | Absoluta | Estado |
|---|---|---|---|---|
| Março | Risco | Improvável | Demônio (função central sem dono, se acontecesse hoje) | Ativa |
| Maio, pediu demissão | Incidente | — | Demônio | Em contenção |

## 7. Questões em aberto

- Mais casos de calibração (meta: 2 ou 3 por classe, de domínios variados).
