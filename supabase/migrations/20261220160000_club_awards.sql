-- Prêmios do Clube do mês, exibidos no perfil:
--  first    = primeiro membro a zerar o jogo do clube (um por jogo);
--  platinum = zerou e platinou o jogo do clube;
--  top      = quem mais zerou jogos do clube no mês (concedido quando o mês termina; empates dividem o prêmio).
-- O momento em que cada membro zera fica registrado em clt_club_finishes.

create table if not exists public.clt_club_finishes (
 club_id uuid not null,
 month date not null,
 round smallint not null,
 user_id uuid not null references auth.users(id) on delete cascade,
 finished_at timestamptz not null default now(),
 platinum boolean not null default false,
 primary key (club_id, month, round, user_id),
 foreign key (club_id, month, round) references public.clt_club_rounds(club_id, month, round) on delete cascade
);
create index if not exists clt_club_finishes_user_idx on public.clt_club_finishes(user_id);
alter table public.clt_club_finishes enable row level security;
revoke all on public.clt_club_finishes from public, anon, authenticated;

create or replace function clt_private.club_platinum(p_status text) returns boolean
language sql immutable set search_path='' as $$ select coalesce(p_status,'') ~* '(platina|100%)' $$;
revoke all on function clt_private.club_platinum(text) from public, anon, authenticated;

-- Registra (ou atualiza para platina) os jogos do clube que um membro zerou neste mês.
create or replace function clt_private.club_record_finish(p_user uuid, p_nome text, p_appid bigint, p_status text) returns void
language sql security definer set search_path='' as $$
 insert into public.clt_club_finishes(club_id,month,round,user_id,platinum)
 select x.club_id, x.month, x.round, p_user, clt_private.club_platinum(p_status)
 from public.clt_club_rounds x join public.clt_club_members m on m.club_id=x.club_id and m.user_id=p_user
 where x.month=date_trunc('month',current_date)::date and clt_private.club_finished(p_status)
  and ((p_appid is not null and nullif(x.titulo->>'steam_appid','')::bigint=p_appid) or lower(trim(x.titulo->>'nome'))=lower(trim(p_nome)))
 on conflict (club_id,month,round,user_id) do update set platinum=public.clt_club_finishes.platinum or excluded.platinum
$$;
revoke all on function clt_private.club_record_finish(uuid,text,bigint,text) from public, anon, authenticated;

create or replace function clt_private.club_finish_trigger() returns trigger
language plpgsql security definer set search_path='' as $$
begin
 if new.categoria='jogos' and clt_private.club_finished(new.status)
  and (tg_op='INSERT' or old.status is distinct from new.status) then
  perform clt_private.club_record_finish(new.user_id,new.nome,new.steam_appid,new.status);
 end if;
 return null;
end $$;
revoke all on function clt_private.club_finish_trigger() from public, anon, authenticated;
drop trigger if exists clt_club_finish on public.itens;
create trigger clt_club_finish after insert or update of status on public.itens
 for each row execute function clt_private.club_finish_trigger();

-- Quando um jogo vira jogo do clube, quem já tinha zerado entra no registro naquele momento.
create or replace function clt_private.club_round_finishes() returns trigger
language plpgsql security definer set search_path='' as $$
begin
 insert into public.clt_club_finishes(club_id,month,round,user_id,platinum)
 select new.club_id,new.month,new.round,m.user_id,bool_or(clt_private.club_platinum(i.status))
 from public.clt_club_members m join public.itens i on i.user_id=m.user_id and i.categoria='jogos' and clt_private.club_finished(i.status)
  and ((nullif(new.titulo->>'steam_appid','') is not null and i.steam_appid=(new.titulo->>'steam_appid')::bigint) or lower(trim(i.nome))=lower(trim(new.titulo->>'nome')))
 where m.club_id=new.club_id group by m.user_id
 on conflict do nothing;
 return null;
end $$;
revoke all on function clt_private.club_round_finishes() from public, anon, authenticated;
drop trigger if exists clt_club_round_finishes on public.clt_club_rounds;
create trigger clt_club_round_finishes after insert on public.clt_club_rounds
 for each row execute function clt_private.club_round_finishes();

-- Registro dos jogos do clube que já estavam zerados.
insert into public.clt_club_finishes(club_id,month,round,user_id,finished_at,platinum)
select x.club_id,x.month,x.round,m.user_id,greatest(x.closed_at,max(i.updated_at)),bool_or(clt_private.club_platinum(i.status))
from public.clt_club_rounds x join public.clt_club_members m on m.club_id=x.club_id
join public.itens i on i.user_id=m.user_id and i.categoria='jogos' and clt_private.club_finished(i.status)
 and ((nullif(x.titulo->>'steam_appid','') is not null and i.steam_appid=(x.titulo->>'steam_appid')::bigint) or lower(trim(i.nome))=lower(trim(x.titulo->>'nome')))
group by x.club_id,x.month,x.round,x.closed_at,m.user_id
on conflict do nothing;

-- Prêmios de um clube (null = todos). "top" só existe para meses encerrados.
create or replace function clt_private.club_awards(p_club uuid, p_user uuid) returns table(club_id uuid, month date, round smallint, user_id uuid, kind text, total int)
language sql stable security definer set search_path='' as $$
 select f.club_id, f.month, f.round, f.user_id, 'first', 1 from public.clt_club_finishes f
  where (p_club is null or f.club_id=p_club) and (p_user is null or f.user_id=p_user)
   and f.finished_at=(select min(g.finished_at) from public.clt_club_finishes g where g.club_id=f.club_id and g.month=f.month and g.round=f.round)
 union all
 select f.club_id, f.month, f.round, f.user_id, 'platinum', 1 from public.clt_club_finishes f
  where f.platinum and (p_club is null or f.club_id=p_club) and (p_user is null or f.user_id=p_user)
 union all
 select t.club_id, t.month, null::smallint, t.user_id, 'top', t.n::int from (
  select f.club_id, f.month, f.user_id, count(*) n, max(count(*)) over (partition by f.club_id, f.month) best
  from public.clt_club_finishes f where f.month<date_trunc('month',current_date)::date and (p_club is null or f.club_id=p_club)
  group by f.club_id, f.month, f.user_id) t
  where t.n=t.best and (p_user is null or t.user_id=p_user)
$$;
revoke all on function clt_private.club_awards(uuid,uuid) from public, anon, authenticated;

-- Prêmios de uma pessoa para o perfil. Só a própria pessoa, amigos e colegas de clube veem.
create or replace function public.clt_club_awards(p_user uuid default null) returns jsonb
language plpgsql stable security definer set search_path='' as $$
declare me uuid:=auth.uid(); target uuid:=coalesce(p_user,auth.uid());
begin
 if me is null then raise exception 'Entre na sua conta.' using errcode='42501'; end if;
 if target<>me and not public.clt_feature_friend(me,target)
  and not exists(select 1 from public.clt_club_members a join public.clt_club_members b on b.club_id=a.club_id where a.user_id=me and b.user_id=target) then
  return jsonb_build_object('totals',jsonb_build_object('first',0,'platinum',0,'top',0),'items','[]'::jsonb);
 end if;
 return (with a as (select w.*, k.nome club_nome, x.titulo from clt_private.club_awards(null,target) w
   join public.clt_clubs k on k.id=w.club_id left join public.clt_club_rounds x on x.club_id=w.club_id and x.month=w.month and x.round=w.round)
  select jsonb_build_object(
   'totals',jsonb_build_object('first',count(*) filter (where kind='first'),'platinum',count(*) filter (where kind='platinum'),'top',count(*) filter (where kind='top')),
   'items',coalesce((select jsonb_agg(jsonb_build_object('kind',b.kind,'club',b.club_nome,'month',to_char(b.month,'YYYY-MM'),'round',b.round,'titulo',b.titulo,'total',b.total)
     order by b.month desc, b.round desc nulls first, b.kind) from (select * from a order by month desc, round desc nulls first limit 30) b),'[]'::jsonb))
  from a);
end $$;
revoke all on function public.clt_club_awards(uuid) from public, anon;
grant execute on function public.clt_club_awards(uuid) to authenticated;

-- Prêmios do mês atual de um clube (para a tela do clube). "top" aqui é quem lidera o mês até agora.
create or replace function public.clt_club_month_awards(p_club uuid) returns jsonb
language sql stable security definer set search_path='' as $$
 with ok as (select 1 from public.clt_club_members where club_id=p_club and user_id=auth.uid()),
 mon as (select date_trunc('month',current_date)::date d),
 f as (select f.* from public.clt_club_finishes f, mon where f.club_id=p_club and f.month=mon.d and exists(select 1 from ok)),
 a as (
  select f.round, f.user_id, 'first' kind, 1 total from f where f.finished_at=(select min(g.finished_at) from f g where g.round=f.round)
  union all select f.round, f.user_id, 'platinum', 1 from f where f.platinum
  union all select null, t.user_id, 'top', t.n::int from (select user_id, count(*) n, max(count(*)) over () best from f group by user_id) t where t.n=t.best)
 select coalesce(jsonb_agg(jsonb_build_object('kind',a.kind,'round',a.round,'user_id',a.user_id,'nome',coalesce(p.nome,'Amigo'),'avatar_url',p.avatar_url,'total',a.total,
   'titulo',(select x.titulo from public.clt_club_rounds x, mon where x.club_id=p_club and x.month=mon.d and x.round=a.round)) order by a.kind='top' desc, a.round, p.nome),'[]'::jsonb)
 from a join public.perfis_publicos_clt p on p.id=a.user_id
$$;
revoke all on function public.clt_club_month_awards(uuid) from public, anon;
grant execute on function public.clt_club_month_awards(uuid) to authenticated;
