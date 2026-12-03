-- Grupos secundarios do exercicio (api#53, web#84): ate 2 alem do principal (exercicio.grupo_muscular), em ordem de
-- exibicao, com o peso da serie para a maestria (0.50 = sinergista com papel grande, 0.25 = sinergista menor).
-- O importador preenche os do catalogo pelo slug a cada subida; exercicio proprio vem do cadastro.

create table exercicio_grupo (
    exercicio_id uuid not null references exercicio (id) on delete cascade,
    ordem integer not null,
    grupo varchar(30) not null,
    peso numeric(3,2) not null,
    primary key (exercicio_id, ordem)
);
