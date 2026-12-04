-- Desenho do mapa do corpo (web#84): preferencia da conta, nao genero; vale em qualquer aparelho, como o tema.
alter table usuario add column modelo_corpo varchar(10) not null default 'MASCULINO';
