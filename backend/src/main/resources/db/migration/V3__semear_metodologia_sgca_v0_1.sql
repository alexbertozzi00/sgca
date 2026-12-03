-- Seed da metodologia SGCA v0.1 (rascunho).
-- Fonte: docs/methodology/sgca-v0.1.md — manter ambos sincronizados.
-- Alterações na metodologia devem gerar uma nova versão, não editar esta.

insert into metodologia (codigo, nome, descricao)
values ('SGCA', 'SGCA', 'Escala de dez classes de ameaça (Rato a Deus) com perfil de oito atributos.');

insert into versao_metodologia (metodologia_id, versao, status, referencia_especificacao)
select id, '0.1', 'ATIVA', 'docs/methodology/sgca-v0.1.md'
from metodologia
where codigo = 'SGCA';

insert into nivel_ameaca (versao_metodologia_id, codigo, ordem, nome, descricao, cor)
select vm.id, v.codigo, v.ordem, v.nome, v.descricao, v.cor
from versao_metodologia vm
join metodologia m on m.id = vm.metodologia_id
cross join (values
    ('RAT',       1,  'Rato',    'Incômodo localizado, consequências insignificantes.',             '#92979F'),
    ('WOLF',      2,  'Lobo',    'Ameaça pontual que exige atenção.',                               '#82949C'),
    ('TIGER',     3,  'Tigre',   'Ameaça relevante, mas administrável.',                            '#4DAA83'),
    ('CHIMERA',   4,  'Quimera', 'Ameaça complexa, com múltiplas frentes de atuação.',              '#91AE45'),
    ('DEMON',     5,  'Demônio', 'Comprometimento grave de uma operação ou estrutura.',             '#C7A13D'),
    ('HYDRA',     6,  'Hidra',   'Ameaça que se multiplica e produz efeitos em cascata.',           '#DA8635'),
    ('DRAGON',    7,  'Dragão',  'Ameaça sistêmica, exigindo mobilização extraordinária.',          '#D65A46'),
    ('TITAN',     8,  'Titã',    'Capacidade de destruir estruturas fundamentais.',                 '#BC3C49'),
    ('LEVIATHAN', 9,  'Leviatã', 'Ameaça existencial com possibilidades restritas de contenção.',   '#943A78'),
    ('GOD',       10, 'Deus',    'Ameaça absoluta à continuidade do sistema.',                      '#7851B5')
) as v (codigo, ordem, nome, descricao, cor)
where m.codigo = 'SGCA' and vm.versao = '0.1';

insert into atributo (versao_metodologia_id, codigo, nome, descricao, ordem_exibicao, nota_minima, nota_maxima)
select vm.id, v.codigo, v.nome, v.descricao, v.ordem_exibicao, 0, 10
from versao_metodologia vm
join metodologia m on m.id = vm.metodologia_id
cross join (values
    ('IMPACT',           'Impacto',           'Magnitude dos danos.',                                           1),
    ('SCOPE',            'Abrangência',       'Quantidade e extensão das estruturas afetadas.',                 2),
    ('COMPLEXITY',       'Complexidade',      'Dificuldade de compreensão e resolução.',                        3),
    ('URGENCY',          'Urgência',          'Quão limitada é a janela de resposta.',                          4),
    ('ESCALATION',       'Escalabilidade',    'Potencial de agravamento e efeitos em cascata.',                 5),
    ('UNPREDICTABILITY', 'Imprevisibilidade', 'Grau de incerteza sobre o comportamento e os desdobramentos.',   6),
    ('IRREVERSIBILITY',  'Irreversibilidade', 'Dificuldade de reparar os danos.',                               7),
    ('RESISTANCE',       'Resistência',       'Dificuldade de neutralização ou contenção.',                     8)
) as v (codigo, nome, descricao, ordem_exibicao)
where m.codigo = 'SGCA' and vm.versao = '0.1';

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
    ('ESTADO_AMEACA', 'NEUTRALIZED',    'Neutralizada',   4)
) as v (categoria, codigo, nome, ordem_exibicao)
where m.codigo = 'SGCA' and vm.versao = '0.1';

insert into dominio (codigo, nome, ordem_exibicao) values
    ('TECHNOLOGY',   'Tecnologia',   1),
    ('OPERATIONAL',  'Operacional',  2),
    ('FINANCIAL',    'Financeiro',   3),
    ('PROFESSIONAL', 'Profissional', 4),
    ('PERSONAL',     'Pessoal',      5),
    ('REPUTATIONAL', 'Reputacional', 6),
    ('SECURITY',     'Segurança',    7),
    ('SOCIAL',       'Social',       8);
