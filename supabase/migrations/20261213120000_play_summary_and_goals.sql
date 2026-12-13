-- Resumo das sessões de jogo no PC (horas por semana e por ano) e metas pessoais.
create table if not exists public.clt_user_goals (
  user_id uuid primary key references auth.users(id) on delete cascade,
  year int not null,
  finish_goal int check (finish_goal between 1 and 1000),
  backlog_goal int check (backlog_goal between 0 and 100000),
  updated_at timestamptz not null default now()
);
alter table public.clt_user_goals enable row level security;
create policy own_goals_select on public.clt_user_goals for select to authenticated using (user_id = (select auth.uid()));
revoke all on public.clt_user_goals from anon;
grant select on public.clt_user_goals to authenticated;

create or replace function public.clt_save_goals(p_year int, p_finish int, p_backlog int)
returns jsonb language plpgsql security definer set search_path = '' as $$
declare uid uuid := (select auth.uid());
begin
  if uid is null then raise exception 'not authenticated'; end if;
  insert into public.clt_user_goals(user_id, year, finish_goal, backlog_goal, updated_at)
  values (uid, p_year, nullif(p_finish, 0), p_backlog, now())
  on conflict (user_id) do update set year = excluded.year, finish_goal = excluded.finish_goal,
    backlog_goal = excluded.backlog_goal, updated_at = now();
  return (select to_jsonb(g) - 'user_id' from public.clt_user_goals g where user_id = uid);
end $$;
revoke all on function public.clt_save_goals(int,int,int) from public, anon;
grant execute on function public.clt_save_goals(int,int,int) to authenticated;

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
    'goals', (select to_jsonb(g) - 'user_id' from public.clt_user_goals g, me where g.user_id = me.id)
  );
$$;
revoke all on function public.clt_play_summary() from public, anon;
grant execute on function public.clt_play_summary() to authenticated;
