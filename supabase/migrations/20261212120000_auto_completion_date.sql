-- Data de conclusão automática: ao marcar um título como zerado/platinado/concluído sem data,
-- grava o dia (horário de Brasília). A data salva é mantida mesmo se o status mudar depois.
-- Títulos antigos sem data não são alterados: só vale para inserções e mudanças de status.
create or replace function clt_private.keep_completion_date()
returns trigger
language plpgsql
set search_path = ''
as $$
declare
  finished constant text := '(zerad|platina|100%|conclu|assistid|finaliz)';
begin
  if tg_op = 'UPDATE' and new.data is null and old.data is not null then
    new.data := old.data;
  end if;
  if new.data is null and coalesce(new.status, '') ~* finished
     and (tg_op = 'INSERT' or coalesce(old.status, '') !~* finished) then
    new.data := (now() at time zone 'America/Sao_Paulo')::date;
  end if;
  return new;
end;
$$;

drop trigger if exists clt_keep_completion_date on public.itens;
create trigger clt_keep_completion_date
  before insert or update of status, data on public.itens
  for each row execute function clt_private.keep_completion_date();
