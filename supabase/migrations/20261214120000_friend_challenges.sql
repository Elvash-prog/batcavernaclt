-- Desafios entre amigos e resumo para o widget do Android.
-- Um desafio é criado por um amigo, aceito pelo outro e dura 7, 14, 30 ou 90 dias.
-- Tipos: 'finish' (zerar jogos), 'platinum' (platinar jogos) e 'hours' (horas medidas no PC).
-- Termina quando alguém atinge a meta ou o prazo acaba; vence quem tiver mais.

create table if not exists public.clt_challenges (
  id uuid primary key default gen_random_uuid(),
  creator uuid not null references auth.users(id) on delete cascade,
  opponent uuid not null references auth.users(id) on delete cascade,
  kind text not null check (kind in ('finish','platinum','hours')),
  target integer not null check (target between 1 and 500),
  days integer not null check (days in (7,14,30,90)),
  status text not null default 'pending' check (status in ('pending','active','declined','cancelled','finished')),
  starts_at timestamptz,
  ends_at timestamptz,
  creator_score numeric,
  opponent_score numeric,
  finished_at timestamptz,
  created_at timestamptz not null default now(),
  check (creator <> opponent)
);
create index if not exists clt_challenges_creator_idx on public.clt_challenges(creator, status);
create index if not exists clt_challenges_opponent_idx on public.clt_challenges(opponent, status);
alter table public.clt_challenges enable row level security;
drop policy if exists clt_challenges_select on public.clt_challenges;
create policy clt_challenges_select on public.clt_challenges for select to authenticated
  using ((select auth.uid()) in (creator, opponent));
revoke insert, update, delete on public.clt_challenges from anon, authenticated;

-- Progresso de uma pessoa num período (uso interno).
create or replace function public.clt_challenge_score(p_user uuid, p_kind text, p_start timestamptz, p_end timestamptz)
returns numeric
language sql
stable
security definer
set search_path = ''
as $$
  select case p_kind
    when 'hours' then coalesce((
      select round(sum(s.elapsed_seconds)::numeric / 3600, 1)
      from public.clt_pc_play_sessions s
      where s.user_id = p_user and s.updated_at >= p_start and s.updated_at <= p_end), 0)
    else (
      select count(*)::numeric
      from public.itens i
      where i.user_id = p_user and i.categoria = 'jogos'
        and i.data between (p_start at time zone 'America/Sao_Paulo')::date and (p_end at time zone 'America/Sao_Paulo')::date
        and case when p_kind = 'platinum' then i.status ~* '(platin|100%)' else i.status ~* '(zerad|platin|100%)' end)
  end;
$$;
revoke all on function public.clt_challenge_score(uuid, text, timestamptz, timestamptz) from public, anon, authenticated;

create or replace function public.clt_challenge_label(p_kind text, p_target integer, p_days integer)
returns text
language sql
immutable
set search_path = ''
as $$
  select case p_kind
    when 'finish' then 'zerar ' || p_target || case when p_target = 1 then ' jogo' else ' jogos' end
    when 'platinum' then 'platinar ' || p_target || case when p_target = 1 then ' jogo' else ' jogos' end
    else 'jogar ' || p_target || ' h no PC' end
    || ' em ' || p_days || ' dias';
$$;

create or replace function public.clt_create_challenge(p_friend uuid, p_kind text, p_target integer, p_days integer)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
  me uuid := (select auth.uid());
  new_id uuid;
  who text;
  max_target integer := 100;
begin
  if me is null then raise exception 'Sessão expirada.'; end if;
  if p_kind = 'hours' then max_target := 500; end if;
  if p_kind not in ('finish','platinum','hours') or p_days not in (7,14,30,90)
     or p_target < 1 or p_target > max_target then
    raise exception using errcode = 'CH005', message = 'Desafio inválido.';
  end if;
  if not exists (select 1 from public.amigos a where a.user_id = me and a.amigo_id = p_friend) then
    raise exception using errcode = 'CH001', message = 'Só é possível desafiar amigos.';
  end if;
  if (select count(*) from public.clt_challenges c where me in (c.creator, c.opponent) and c.status in ('pending','active')) >= 10 then
    raise exception using errcode = 'CH002', message = 'Você já tem 10 desafios em aberto.';
  end if;
  if exists (select 1 from public.clt_challenges c where c.status in ('pending','active') and c.kind = p_kind
             and ((c.creator = me and c.opponent = p_friend) or (c.creator = p_friend and c.opponent = me))) then
    raise exception using errcode = 'CH003', message = 'Já existe um desafio desse tipo em aberto com este amigo.';
  end if;
  insert into public.clt_challenges(creator, opponent, kind, target, days)
  values (me, p_friend, p_kind, p_target, p_days) returning id into new_id;
  select coalesce(nullif(btrim(p.nome), ''), 'Um amigo') into who from public.perfis p where p.id = me;
  insert into public.notificacoes(destinatario_id, actor_id, tipo, mensagem, referencia_id)
  values (p_friend, me, 'desafio', coalesce(who, 'Um amigo') || ' desafiou você: ' || public.clt_challenge_label(p_kind, p_target, p_days) || '.', new_id);
  return new_id;
end;
$$;

create or replace function public.clt_respond_challenge(p_id uuid, p_accept boolean)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  me uuid := (select auth.uid());
  c public.clt_challenges;
  who text;
begin
  select * into c from public.clt_challenges where id = p_id for update;
  if not found or c.opponent <> me or c.status <> 'pending' then raise exception using errcode = 'CH004', message = 'Desafio indisponível.'; end if;
  if p_accept then
    update public.clt_challenges set status = 'active', starts_at = now(), ends_at = now() + make_interval(days => c.days) where id = p_id;
  else
    update public.clt_challenges set status = 'declined', finished_at = now() where id = p_id;
  end if;
  select coalesce(nullif(btrim(p.nome), ''), 'Seu amigo') into who from public.perfis p where p.id = me;
  insert into public.notificacoes(destinatario_id, actor_id, tipo, mensagem, referencia_id)
  values (c.creator, me, 'desafio', coalesce(who, 'Seu amigo') || case when p_accept then ' aceitou' else ' recusou' end
    || ' o desafio: ' || public.clt_challenge_label(c.kind, c.target, c.days) || '.', p_id);
end;
$$;

-- Quem criou pode cancelar enquanto está pendente; qualquer um pode desistir de um ativo.
create or replace function public.clt_cancel_challenge(p_id uuid)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  me uuid := (select auth.uid());
  c public.clt_challenges;
begin
  select * into c from public.clt_challenges where id = p_id for update;
  if not found or me not in (c.creator, c.opponent)
     or not ((c.status = 'pending' and c.creator = me) or c.status = 'active') then
    raise exception using errcode = 'CH004', message = 'Desafio indisponível.';
  end if;
  update public.clt_challenges set status = 'cancelled', finished_at = now() where id = p_id;
end;
$$;

-- Lista os desafios em aberto e os encerrados nos últimos 30 dias, com o placar.
-- Desafios ativos que já terminaram são fechados aqui, com o placar congelado.
create or replace function public.clt_my_challenges()
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  me uuid := (select auth.uid());
  c public.clt_challenges;
  a numeric;
  b numeric;
  stop timestamptz;
  who text;
  rows_out jsonb := '[]'::jsonb;
  mine numeric;
  theirs numeric;
  friend uuid;
begin
  if me is null then return '[]'::jsonb; end if;
  for c in
    select * from public.clt_challenges x
    where me in (x.creator, x.opponent)
      and (x.status in ('pending','active') or coalesce(x.finished_at, x.created_at) > now() - interval '30 days')
    order by case x.status when 'active' then 0 when 'pending' then 1 else 2 end, x.created_at desc
    limit 30
  loop
    if c.status = 'active' then
      a := public.clt_challenge_score(c.creator, c.kind, c.starts_at, least(now(), c.ends_at));
      b := public.clt_challenge_score(c.opponent, c.kind, c.starts_at, least(now(), c.ends_at));
      if now() >= c.ends_at or greatest(a, b) >= c.target then
        stop := least(now(), c.ends_at);
        update public.clt_challenges set status = 'finished', creator_score = a, opponent_score = b, finished_at = stop
        where id = c.id and status = 'active';
        if found then
          select coalesce(nullif(btrim(p.nome), ''), 'Seu amigo') into who from public.perfis p where p.id = me;
          insert into public.notificacoes(destinatario_id, actor_id, tipo, mensagem, referencia_id)
          values (case when c.creator = me then c.opponent else c.creator end, me, 'desafio',
            'Desafio encerrado com ' || coalesce(who, 'seu amigo') || ': '
            || case when a = b then 'empate' when (a > b) = (c.creator = me) then 'você perdeu' else 'você venceu' end
            || ' (' || public.clt_challenge_label(c.kind, c.target, c.days) || ').', c.id);
        end if;
        c.status := 'finished'; c.creator_score := a; c.opponent_score := b; c.finished_at := stop;
      else
        c.creator_score := a; c.opponent_score := b;
      end if;
    end if;
    friend := case when c.creator = me then c.opponent else c.creator end;
    mine := case when c.creator = me then c.creator_score else c.opponent_score end;
    theirs := case when c.creator = me then c.opponent_score else c.creator_score end;
    rows_out := rows_out || jsonb_build_array(jsonb_build_object(
      'id', c.id, 'kind', c.kind, 'target', c.target, 'days', c.days, 'status', c.status,
      'role', case when c.creator = me then 'creator' else 'opponent' end,
      'starts_at', c.starts_at, 'ends_at', c.ends_at, 'finished_at', c.finished_at, 'created_at', c.created_at,
      'label', public.clt_challenge_label(c.kind, c.target, c.days),
      'me', mine, 'friend', theirs,
      'result', case when c.status <> 'finished' then null when mine = theirs then 'tie' when mine > theirs then 'won' else 'lost' end,
      'friend_profile', (select jsonb_build_object('id', p.id, 'nome', p.nome, 'avatar_url', p.avatar_url) from public.perfis p where p.id = friend)
    ));
  end loop;
  return rows_out;
end;
$$;

-- Resumo pequeno para o widget: fila, meta do ano, horas da semana e desafio ativo.
create or replace function public.clt_widget_summary()
returns jsonb
language plpgsql
security invoker
set search_path = ''
as $$
declare
  me uuid := (select auth.uid());
  y integer := extract(year from now() at time zone 'America/Sao_Paulo')::integer;
  challenges jsonb;
begin
  if me is null then return null; end if;
  challenges := public.clt_my_challenges();
  return jsonb_build_object(
    'year', y,
    'queue', coalesce((
      select jsonb_agg(i.nome order by q.ord)
      from public.clt_play_queue pq, unnest(pq.items) with ordinality as q(id, ord), public.itens i
      where pq.user_id = me and i.id = q.id and i.user_id = me and q.ord <= 3), '[]'::jsonb),
    'finished', (select count(*) from public.itens i where i.user_id = me and i.categoria = 'jogos'
      and i.status ~* '(zerad|platin|100%)' and extract(year from i.data) = y),
    'goal', (select g.finish_goal from public.clt_user_goals g where g.user_id = me and g.year = y),
    'week_hours', coalesce((select round(sum(s.elapsed_seconds)::numeric / 3600, 1) from public.clt_pc_play_sessions s
      where s.user_id = me and s.updated_at > now() - interval '7 days'), 0),
    'challenge', (select e from jsonb_array_elements(challenges) e where e->>'status' = 'active' limit 1),
    'pending', (select count(*) from jsonb_array_elements(challenges) e where e->>'status' = 'pending' and e->>'role' = 'opponent')
  );
end;
$$;

revoke all on function public.clt_create_challenge(uuid, text, integer, integer) from public, anon;
revoke all on function public.clt_respond_challenge(uuid, boolean) from public, anon;
revoke all on function public.clt_cancel_challenge(uuid) from public, anon;
revoke all on function public.clt_my_challenges() from public, anon;
revoke all on function public.clt_widget_summary() from public, anon;
grant execute on function public.clt_create_challenge(uuid, text, integer, integer) to authenticated;
grant execute on function public.clt_respond_challenge(uuid, boolean) to authenticated;
grant execute on function public.clt_cancel_challenge(uuid) to authenticated;
grant execute on function public.clt_my_challenges() to authenticated;
grant execute on function public.clt_widget_summary() to authenticated;

-- Notificações de desafio seguem a preferência "social".
create or replace function public.clt_filter_notification_preferences()
returns trigger
language plpgsql
security definer
set search_path to 'pg_catalog', 'public', 'pg_temp'
as $function$
declare p public.clt_notification_preferences;
begin
 select * into p from public.clt_notification_preferences where user_id=new.destinatario_id;
 if not found then return new; end if;
 if (new.tipo in ('chat_message','chat_group_message') and not p.mensagens)
 or ((new.tipo like 'social_%' or new.tipo='desafio') and not p.social)
 or (new.tipo in ('convite','amizade_aceita','group_invite','chat_group_invite','convite_grupo') and not p.amizades)
 or (new.tipo='friend_recommendation' and not p.indicacoes)
 or (new.tipo in ('conquista','nivel','level','missao','missao_concluida') and not p.progresso) then return null; end if;
 return new;
end; $function$;
