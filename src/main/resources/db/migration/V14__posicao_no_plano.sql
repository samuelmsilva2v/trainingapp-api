-- De qual item do dia do plano veio cada exercicio da sessao (0, 1, 2...); nula = adicionado durante o treino.
-- O app compara a sessao concluida com o plano por ela para oferecer "Mudancas no plano" (adicionar, remover, reordenar).
alter table exercicio_sessao add column posicao_plano integer;
