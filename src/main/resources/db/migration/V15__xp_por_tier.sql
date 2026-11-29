-- XP por esforco: a serie vale uma base fixa pelo tier do exercicio (1 a 3 estrelas: 6, 9 ou 12 XP), mais um bonus
-- de progresso contra o ultimo treino do exercicio (evento PROGRESSO). O fator de XP do peso corporal (V9) sai.
-- O importador preenche o tier do catalogo pelo slug; exercicio proprio fica com 2.

alter table exercicio add column tier integer not null default 2;
alter table exercicio drop column fator_xp;

alter table xp_event drop constraint xp_event_tipo_check;
alter table xp_event add constraint xp_event_tipo_check check (tipo in ('SERIES', 'RECORDE', 'STREAK', 'CONQUISTA', 'DESAFIO', 'PROGRESSO'));
