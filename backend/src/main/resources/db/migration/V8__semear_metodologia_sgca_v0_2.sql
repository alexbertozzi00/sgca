-- Seed da metodologia SGCA v0.2.
-- Fonte: docs/methodology/sgca-v0.2.md — manter ambos sincronizados.
-- Alterações na metodologia devem gerar uma nova versão, não editar esta.
-- A v0.1 deixa de ser vigente, mas continua valendo para as avaliações já feitas nela.

-- Âncoras de pontuação: o que cada nota-âncora significa em cada atributo.
-- Notas intermediárias são interpoladas pelo avaliador.
create table ancora_atributo (
    id          uuid     primary key default gen_random_uuid(),
    atributo_id uuid     not null references atributo (id),
    nota        smallint not null,
    descricao   text     not null,
    -- null = âncora sem exemplo.
    exemplo     text,

    constraint ancora_atributo_nota_uk unique (atributo_id, nota),
    constraint ancora_atributo_nota_ck check (nota in (0, 3, 5, 7, 10))
);

-- Natureza (risco ou incidente) e probabilidade passam a ser vocabulários da metodologia.
alter table opcao_metodologia
    drop constraint opcao_metodologia_categoria_ck,
    add constraint opcao_metodologia_categoria_ck
        check (categoria in ('CONTENCAO', 'COMPORTAMENTO', 'ESTADO_AMEACA', 'NATUREZA', 'PROBABILIDADE'));

-- No máximo uma versão ativa por metodologia: a v0.1 sai antes de a v0.2 entrar.
update versao_metodologia
set status = 'DESCONTINUADA'
where versao = '0.1' and metodologia_id = (select id from metodologia where codigo = 'SGCA');

insert into versao_metodologia (metodologia_id, versao, status, referencia_especificacao)
select id, '0.2', 'ATIVA', 'docs/methodology/sgca-v0.2.md'
from metodologia
where codigo = 'SGCA';

-- Descrição = o que é atingido + esforço de recuperação (tabela da seção 2).
insert into nivel_ameaca (versao_metodologia_id, codigo, ordem, nome, descricao, cor)
select vm.id, v.codigo, v.ordem, v.nome, v.descricao, v.cor
from versao_metodologia vm
join metodologia m on m.id = vm.metodologia_id
cross join (values
    ('RAT',       1,  'Rato',    'Algo imperceptível ou cosmético: quem depende do sistema não nota. Recuperação: rotina, quase nenhum esforço.', '#92979F'),
    ('WOLF',      2,  'Lobo',    'Um ponto específico que quem depende do sistema percebe. Recuperação: esforço pontual; uma ação simples resolve.', '#82949C'),
    ('TIGER',     3,  'Tigre',   'Uma parte importante para, funciona mal ou fica comprometida (inclui expectativas e reputação). Recuperação: esforço dedicado; exige preparação ou trabalho planejado.', '#4DAA83'),
    ('CHIMERA',   4,  'Quimera', 'Várias partes não centrais. Recuperação: esforço dedicado e prolongado.', '#91AE45'),
    ('DEMON',     5,  'Demônio', 'Uma função central. Recuperação: esforço extraordinário; algumas perdas ficam.', '#C7A13D'),
    ('HYDRA',     6,  'Hidra',   'Várias funções centrais; o sistema opera degradado. Recuperação: esforço extraordinário e prolongado; perdas permanentes relevantes.', '#DA8635'),
    ('DRAGON',    7,  'Dragão',  'O sistema como um todo. Recuperação: mobilização total; recuperação incompleta.', '#D65A46'),
    ('TITAN',     8,  'Titã',    'Estruturas fundamentais destruídas. Recuperação: só reconstruindo partes essenciais.', '#BC3C49'),
    ('LEVIATHAN', 9,  'Leviatã', 'A continuidade do sistema. Recuperação: sobrevivência improvável; se sobreviver, vira outro sistema.', '#943A78'),
    ('GOD',       10, 'Deus',    'O sistema deixa de existir. Recuperação: impossível.', '#7851B5')
) as v (codigo, ordem, nome, descricao, cor)
where m.codigo = 'SGCA' and vm.versao = '0.2';

-- Ordem dos eixos do radar: dano (1–3), dificuldade (4–6), dinâmica (7–8).
insert into atributo (versao_metodologia_id, codigo, nome, descricao, ordem_exibicao, nota_minima, nota_maxima)
select vm.id, v.codigo, v.nome, v.descricao, v.ordem_exibicao, 0, 10
from versao_metodologia vm
join metodologia m on m.id = vm.metodologia_id
cross join (values
    ('IMPACT',           'Impacto',           'Quão essencial é o que é atingido, do detalhe periférico à continuidade do sistema.',                     1),
    ('SCOPE',            'Abrangência',       'Quanto do sistema é atingido, de um ponto ao sistema todo.',                                              2),
    ('IRREVERSIBILITY',  'Irreversibilidade', 'Esforço para recuperar o que foi atingido, da rotina ao impossível.',                                      3),
    ('COMPLEXITY',       'Complexidade',      'Dificuldade de entender a ameaça e montar a resposta.',                                                   4),
    ('RESISTANCE',       'Resistência',       'Dificuldade de neutralizar ou conter a ameaça em si.',                                                    5),
    ('UNPREDICTABILITY', 'Imprevisibilidade', 'Quanto a ameaça age de forma errática ou muda de comportamento.',                                         6),
    ('ESCALATION',       'Escalabilidade',    'Até onde a ameaça pode se agravar ou se espalhar se não for contida. Sustenta a classe potencial.',        7),
    ('URGENCY',          'Urgência',          'Quão curta é a janela de resposta.',                                                                      8)
) as v (codigo, nome, descricao, ordem_exibicao)
where m.codigo = 'SGCA' and vm.versao = '0.2';

insert into ancora_atributo (atributo_id, nota, descricao, exemplo)
select a.id, v.nota, v.descricao, v.exemplo
from atributo a
join versao_metodologia vm on vm.id = a.versao_metodologia_id
join metodologia m on m.id = vm.metodologia_id
join (values
    ('IMPACT',           0,  'Nada é atingido.',                                                    null),
    ('IMPACT',           3,  'Uma parte importante, inclusive expectativas ou reputação.',          'Reprovar na certificação pedida pelo chefe.'),
    ('IMPACT',           5,  'Uma função central.',                                                 'Perder o cliente que traz 40% da receita.'),
    ('IMPACT',           7,  'A capacidade de o sistema cumprir seu propósito.',                    'Demissão por justa causa noticiada no setor.'),
    ('IMPACT',           10, 'A existência do sistema.',                                            'Produto descontinuado.'),
    ('SCOPE',            0,  'Nada é atingido.',                                                    null),
    ('SCOPE',            3,  'Uma parte.',                                                          'A área de relatórios de um produto.'),
    ('SCOPE',            5,  'Várias partes.',                                                      'Quatro telas secundárias quebradas.'),
    ('SCOPE',            7,  'A maior parte do sistema.',                                           'ERP fora; só as vendas seguem, no papel.'),
    ('SCOPE',            10, 'O sistema inteiro.',                                                  'Site inacessível para todos.'),
    ('IRREVERSIBILITY',  0,  'Nada a recuperar; se desfaz sozinho.',                                null),
    ('IRREVERSIBILITY',  3,  'Esforço dedicado; recuperação completa.',                             'Estudar e refazer a prova.'),
    ('IRREVERSIBILITY',  5,  'Esforço extraordinário; algumas perdas ficam.',                       'Substituir o cliente principal.'),
    ('IRREVERSIBILITY',  7,  'Recuperação longa e incompleta.',                                     'Reconstruir a reputação no setor.'),
    ('IRREVERSIBILITY',  10, 'Impossível.',                                                         'Produto desligado.'),
    ('COMPLEXITY',       0,  'Causa e resposta óbvias.',                                            null),
    ('COMPLEXITY',       3,  'Causa clara; a resposta exige planejamento.',                         'Certificado TLS sem renovação automática.'),
    ('COMPLEXITY',       5,  'A causa exige investigação.',                                         'Bug intermitente em produção.'),
    ('COMPLEXITY',       7,  'Várias causas interligadas; exige várias especialidades.',            'Queda de vendas com causas comerciais, de produto e de mercado.'),
    ('COMPLEXITY',       10, 'Não se sabe a causa nem por onde começar.',                           null),
    ('RESISTANCE',       0,  'Some sozinha.',                                                       'Pico de acessos passageiro.'),
    ('RESISTANCE',       3,  'Uma ação conhecida resolve.',                                         'Renovar o certificado TLS.'),
    ('RESISTANCE',       5,  'Exige especialista ou esforço coordenado.',                           'Restaurar o ERP após um ataque.'),
    ('RESISTANCE',       7,  'Só se neutraliza em parte, com recursos extraordinários.',            'Reverter um escândalo de reputação.'),
    ('RESISTANCE',       10, 'Não há meio conhecido; só conviver.',                                 'Doença crônica sem cura.'),
    ('UNPREDICTABILITY', 0,  'Comportamento constante.',                                            null),
    ('UNPREDICTABILITY', 3,  'Varia dentro de um padrão conhecido.',                                'Picos sazonais de acesso.'),
    ('UNPREDICTABILITY', 5,  'Muda às vezes, sem aviso.',                                           'Fornecedor instável.'),
    ('UNPREDICTABILITY', 7,  'Muda com frequência; padrões não se sustentam.',                      'Mercado em crise.'),
    ('UNPREDICTABILITY', 10, 'Adversarial: reage e se adapta à resposta.',                          'Atacante humano.'),
    ('ESCALATION',       0,  'Não piora: potencial = absoluta.',                                    'Erro de digitação na interface.'),
    ('ESCALATION',       3,  'Pode subir 1 classe.',                                                'Lobo que pode virar Tigre.'),
    ('ESCALATION',       5,  'Pode subir 2 classes.',                                               'Infiltração: Tigre hoje, Demônio sem resposta.'),
    ('ESCALATION',       7,  'Pode subir 3 ou 4 classes.',                                          'Tigre que pode virar Dragão.'),
    ('ESCALATION',       10, 'Pode subir 5 classes ou mais, ou chegar a Deus.',                     'Vazamento de dados que pode encerrar a empresa.'),
    ('URGENCY',          0,  'Não há janela: pode esperar indefinidamente.',                        'Ícone com a cor errada.'),
    ('URGENCY',          3,  'Janela muitas vezes maior que o tempo da resposta.',                  'Certificado expira em 10 dias; renovar leva minutos.'),
    ('URGENCY',          5,  'Janela algumas vezes maior; dá para planejar, sem folga para adiar.', 'Prova refeita em 30 dias; preparar-se leva duas semanas.'),
    ('URGENCY',          7,  'Janela do tamanho da resposta; qualquer atraso estoura.',             'Contrato acaba em 3 meses; conquistar outro cliente leva 3 meses.'),
    ('URGENCY',          10, 'Janela fechada ou menor que a resposta: o dano chega antes.',         'Ransomware criptografando agora.')
) as v (atributo, nota, descricao, exemplo) on v.atributo = a.codigo
where m.codigo = 'SGCA' and vm.versao = '0.2';

insert into opcao_metodologia (versao_metodologia_id, categoria, codigo, nome, ordem_exibicao)
select vm.id, v.categoria, v.codigo, v.nome, v.ordem_exibicao
from versao_metodologia vm
join metodologia m on m.id = vm.metodologia_id
cross join (values
    ('CONTENCAO',     'EASY',           'Fácil',          1),
    ('CONTENCAO',     'MODERATE',       'Moderada',       2),
    ('CONTENCAO',     'DIFFICULT',      'Difícil',        3),
    ('CONTENCAO',     'EXTREME',        'Extrema',        4),
    ('CONTENCAO',     'UNDETERMINED',   'Indeterminada',  5),
    ('COMPORTAMENTO', 'STABLE',         'Estável',        1),
    ('COMPORTAMENTO', 'PROGRESSIVE',    'Progressivo',    2),
    ('COMPORTAMENTO', 'REGRESSIVE',     'Regressivo',     3),
    ('COMPORTAMENTO', 'OSCILLATING',    'Oscilante',      4),
    ('COMPORTAMENTO', 'UNDETERMINED',   'Indeterminado',  5),
    ('ESTADO_AMEACA', 'ACTIVE',         'Ativa',          1),
    ('ESTADO_AMEACA', 'IN_CONTAINMENT', 'Em contenção',   2),
    ('ESTADO_AMEACA', 'CONTAINED',      'Contida',        3),
    ('ESTADO_AMEACA', 'NEUTRALIZED',    'Neutralizada',   4),
    ('NATUREZA',      'RISK',           'Risco',          1),
    ('NATUREZA',      'INCIDENT',       'Incidente',      2),
    ('PROBABILIDADE', 'RARE',           'Rara',           1),
    ('PROBABILIDADE', 'UNLIKELY',       'Improvável',     2),
    ('PROBABILIDADE', 'POSSIBLE',       'Possível',       3),
    ('PROBABILIDADE', 'LIKELY',         'Provável',       4),
    ('PROBABILIDADE', 'ALMOST_CERTAIN', 'Quase certa',    5),
    ('PROBABILIDADE', 'UNDETERMINED',   'Indeterminada',  6)
) as v (categoria, codigo, nome, ordem_exibicao)
where m.codigo = 'SGCA' and vm.versao = '0.2';
