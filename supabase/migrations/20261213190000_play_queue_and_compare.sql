-- Fila do que jogar a seguir e comparação de bibliotecas entre amigos.
create table if not exists public.clt_play_queue (
  user_id uuid primary key references auth.users(id) on delete cascade,
  items bigint[] not null default '{}',
  updated_at timestamptz not null default now(),
  constraint clt_play_queue_size check (cardinality(items) <= 20)
);
alter table public.clt_play_queue enable row level security;
create policy own_queue_select on public.clt_play_queue for select to authenticated using (user_id = (select auth.uid()));
revoke all on public.clt_play_queue from anon;
grant select on public.clt_play_queue to authenticated;

-- Salva a fila na ordem dada; ignora ids repetidos ou que não sejam jogos do próprio usuário.
create or replace function public.clt_save_queue(p_items bigint[])
returns bigint[] language plpgsql security definer set search_path = '' as $$
declare uid uuid := (select auth.uid()); clean bigint[];
begin
  if uid is null then raise exception 'not authenticated'; end if;
  select coalesce(array_agg(id order by ord), '{}') into clean from (
    select distinct on (q.id) q.id, q.ord
    from unnest(coalesce(p_items, '{}')) with ordinality as q(id, ord)
    join public.itens i on i.id = q.id and i.user_id = uid and i.categoria = 'jogos'
    order by q.id, q.ord) s;
  if cardinality(clean) > 20 then clean := clean[1:20]; end if;
  insert into public.clt_play_queue(user_id, items, updated_at) values (uid, clean, now())
  on conflict (user_id) do update set items = excluded.items, updated_at = now();
  return clean;
end $$;
revoke all on function public.clt_save_queue(bigint[]) from public, anon;
grant execute on function public.clt_save_queue(bigint[]) to authenticated;

-- Jogos em comum com um amigo (por App ID da Steam ou nome), com status, horas e data de cada lado.
create or replace function public.clt_compare_library(p_friend uuid)
returns jsonb language sql stable security invoker set search_path = '' as $$
  with me as (select (select auth.uid()) as id),
  ok as (select 1 from public.amigos a, me where a.user_id = me.id and a.amigo_id = p_friend),
  norm as (
    select i.user_id, i.id, i.nome, i.status, i.horas, i.data, i.capa, i.steam_appid, i.capa_adulta,
      regexp_replace(lower(i.nome), '[^a-z0-9]+', '', 'g') as k
    from public.itens i, me
    where i.categoria = 'jogos' and (i.user_id = me.id or (i.user_id = p_friend and exists (select 1 from ok)))
  ),
  mine as (select n.* from norm n, me where n.user_id = me.id),
  theirs as (select n.* from norm n where n.user_id = p_friend),
  common as (
    select distinct on (m.id) m.nome, m.capa, m.steam_appid, m.capa_adulta,
      jsonb_build_object('id', m.id, 'status', m.status, 'horas', m.horas, 'data', m.data) as me,
      jsonb_build_object('status', t.status, 'horas', t.horas, 'data', t.data) as friend
    from mine m join theirs t on (m.steam_appid is not null and m.steam_appid = t.steam_appid) or (m.k <> '' and m.k = t.k)
    order by m.id, (m.steam_appid = t.steam_appid) desc nulls last
  )
  select case when not exists (select 1 from ok) then null else jsonb_build_object(
    'mine', (select count(*) from mine),
    'theirs', (select count(*) from theirs),
    'common', coalesce((select jsonb_agg(to_jsonb(c) order by c.nome) from common c), '[]'::jsonb)
  ) end;
$$;
revoke all on function public.clt_compare_library(uuid) from public, anon;
grant execute on function public.clt_compare_library(uuid) to authenticated;

create or replace function public.clt_play_summary()
returns jsonb
language sql
stable
security invoker
set search_path = ''
as $$
  with me as (select (select auth.uid()) as id),
  s as (
    select item_id, (updated_at at time zone 'America/Sao_Paulo') as local_at, elapsed_seconds
    from public.clt_pc_play_sessions, me
    where user_id = me.id and elapsed_seconds > 0
  ),
  per_item as (
    select extract(year from local_at)::int as y, item_id, sum(elapsed_seconds) as sec from s group by 1, 2
  ),
  years as (
    select y, round(sum(sec) / 3600.0, 1) as hours,
           jsonb_object_agg(item_id::text, round(sec / 3600.0, 2)) as items
    from per_item group by y
  ),
  weeks as (
    select gs::date as week,
           round(coalesce((select sum(elapsed_seconds) from s where date_trunc('week', s.local_at)::date = gs::date), 0) / 3600.0, 1) as hours
    from generate_series(date_trunc('week', now() at time zone 'America/Sao_Paulo') - interval '11 weeks',
                         date_trunc('week', now() at time zone 'America/Sao_Paulo'), interval '1 week') gs
  )
  select jsonb_build_object(
    'weeks', (select coalesce(jsonb_agg(jsonb_build_object('week', week, 'hours', hours) order by week), '[]'::jsonb) from weeks),
    'years', (select coalesce(jsonb_object_agg(y::text, jsonb_build_object('hours', hours, 'items', items)), '{}'::jsonb) from years),
    'goals', (select to_jsonb(g) - 'user_id' from public.clt_user_goals g, me where g.user_id = me.id),
    'queue', coalesce((select to_jsonb(q.items) from public.clt_play_queue q, me where q.user_id = me.id), '[]'::jsonb)
  );
$$;
revoke all on function public.clt_play_summary() from public, anon;
grant execute on function public.clt_play_summary() to authenticated;
