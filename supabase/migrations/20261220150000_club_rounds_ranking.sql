-- Clube do mês: vários jogos por mês (nova votação quando o jogo atual for zerado),
-- ranking entre os membros e limite de 30 pessoas.
-- Compatível com os apps antigos: "open", "suggestions", "winner" e "progress" continuam
-- descrevendo a votação aberta e o jogo mais recente.

alter table public.clt_club_suggestions add column if not exists round smallint not null default 1;
alter table public.clt_club_votes add column if not exists round smallint not null default 1;
alter table public.clt_club_rounds add column if not exists round smallint not null default 1;

alter table public.clt_club_suggestions drop constraint if exists clt_club_suggestions_club_id_month_user_id_key;
alter table public.clt_club_suggestions add constraint clt_club_suggestions_round_user_key unique (club_id, month, round, user_id);
alter table public.clt_club_votes drop constraint if exists clt_club_votes_pkey;
alter table public.clt_club_votes add constraint clt_club_votes_pkey primary key (club_id, month, round, user_id);
alter table public.clt_club_rounds drop constraint if exists clt_club_rounds_pkey;
alter table public.clt_club_rounds add constraint clt_club_rounds_pkey primary key (club_id, month, round);

-- Votações extras do mês (a primeira votação de cada mês abre sozinha e não tem linha aqui).
create table if not exists public.clt_club_polls (
 club_id uuid not null references public.clt_clubs(id) on delete cascade,
 month date not null,
 round smallint not null check (round between 2 and 10),
 opened_by uuid not null references auth.users(id) on delete cascade,
 opened_at timestamptz not null default now(),
 deadline date not null,
 primary key (club_id, month, round)
);
create index if not exists clt_club_polls_opened_by_idx on public.clt_club_polls(opened_by);
alter table public.clt_club_polls enable row level security;
revoke all on public.clt_club_polls from public, anon, authenticated;

-- Rodada com votação aberta neste mês (null quando não há votação aberta).
create or replace function clt_private.club_open_round(p_club uuid, p_month date) returns smallint
language sql stable security definer set search_path='' as $$
 with d as (select coalesce(max(round),0)::smallint n from public.clt_club_rounds where club_id=p_club and month=p_month)
 select case when d.n=0 then 1::smallint
  when exists(select 1 from public.clt_club_polls p where p.club_id=p_club and p.month=p_month and p.round=d.n+1) then (d.n+1)::smallint
  else null end from d
$$;
revoke all on function clt_private.club_open_round(uuid,date) from public, anon, authenticated;

create or replace function clt_private.club_deadline(p_club uuid, p_month date, p_round smallint) returns date
language sql stable security definer set search_path='' as $$
 select case when p_round=1 then (select greatest(p_month+7,k.created_at::date+3) from public.clt_clubs k where k.id=p_club)
  else (select p.deadline from public.clt_club_polls p where p.club_id=p_club and p.month=p_month and p.round=p_round) end
$$;
revoke all on function clt_private.club_deadline(uuid,date,smallint) from public, anon, authenticated;

create or replace function clt_private.club_finished(p_status text) returns boolean
language sql immutable set search_path='' as $$ select coalesce(p_status,'') ~* '(zerad|platina|100%|conclu)' $$;
revoke all on function clt_private.club_finished(text) from public, anon, authenticated;

create or replace function clt_private.club_close(p_club uuid, p_month date, p_round smallint, p_actor uuid) returns jsonb
language plpgsql security definer set search_path='' as $$
declare s record; c public.clt_clubs;
begin
 if p_round is null or exists(select 1 from public.clt_club_rounds where club_id=p_club and month=p_month and round=p_round) then return null; end if;
 select g.id, g.titulo into s from public.clt_club_suggestions g left join public.clt_club_votes v on v.suggestion_id=g.id
  where g.club_id=p_club and g.month=p_month and g.round=p_round group by g.id order by count(v.user_id) desc, g.created_at limit 1;
 if s.id is null then return null; end if;
 insert into public.clt_club_rounds(club_id,month,round,suggestion_id,titulo) values(p_club,p_month,p_round,s.id,s.titulo) on conflict do nothing;
 if not found then return null; end if;
 select * into c from public.clt_clubs where id=p_club;
 insert into public.notificacoes(destinatario_id,actor_id,tipo,mensagem,referencia_id)
 select m.user_id, coalesce(p_actor,c.owner_id), 'social_club',
  case when p_round=1 then 'O clube "'||c.nome||'" escolheu '||coalesce(s.titulo->>'nome','um jogo')||' como jogo do mês.'
   else 'Novo jogo no clube "'||c.nome||'": '||coalesce(s.titulo->>'nome','um jogo')||'.' end, p_club
 from public.clt_club_members m where m.club_id=p_club and m.user_id is distinct from p_actor;
 return s.titulo;
end $$;
revoke all on function clt_private.club_close(uuid,date,smallint,uuid) from public, anon, authenticated;

-- Progresso de cada membro em um jogo do clube.
create or replace function clt_private.club_progress(p_club uuid, p_titulo jsonb) returns jsonb
language sql stable security definer set search_path='' as $$
 select coalesce(jsonb_agg(jsonb_build_object('id',p.id,'nome',coalesce(p.nome,'Amigo'),'avatar_url',p.avatar_url,'has',i.id is not null,
   'status',i.status,'horas',i.horas,'finished',clt_private.club_finished(i.status)) order by clt_private.club_finished(i.status) desc, i.horas desc nulls last, p.nome),'[]'::jsonb)
 from public.clt_club_members m join public.perfis_publicos_clt p on p.id=m.user_id
 left join lateral (select ii.id, ii.status, ii.horas from public.itens ii where ii.user_id=m.user_id and ii.categoria='jogos'
   and ((nullif(p_titulo->>'steam_appid','') is not null and ii.steam_appid=(p_titulo->>'steam_appid')::bigint) or lower(trim(ii.nome))=lower(trim(p_titulo->>'nome')))
   order by ii.horas desc nulls last limit 1) i on true
 where m.club_id=p_club
$$;
revoke all on function clt_private.club_progress(uuid,jsonb) from public, anon, authenticated;

-- Ranking: 3 pontos por jogo do clube zerado e +2 se platinou; desempate por horas.
create or replace function clt_private.club_ranking(p_club uuid) returns jsonb
language sql stable security definer set search_path='' as $$
 with r as (
  select m.user_id, coalesce(p.nome,'Amigo') nome, p.avatar_url,
   count(*) filter (where clt_private.club_finished(i.status)) zerados,
   count(*) filter (where coalesce(i.status,'') ~* '(platina|100%)') platinas,
   coalesce(sum(i.horas),0) horas
  from public.clt_club_members m join public.perfis_publicos_clt p on p.id=m.user_id
  left join public.clt_club_rounds x on x.club_id=m.club_id
  left join lateral (select ii.status, ii.horas from public.itens ii where ii.user_id=m.user_id and ii.categoria='jogos'
    and ((nullif(x.titulo->>'steam_appid','') is not null and ii.steam_appid=(x.titulo->>'steam_appid')::bigint) or lower(trim(ii.nome))=lower(trim(x.titulo->>'nome')))
    order by ii.horas desc nulls last limit 1) i on x.club_id is not null
  where m.club_id=p_club group by m.user_id, p.nome, p.avatar_url)
 select coalesce(jsonb_agg(jsonb_build_object('id',user_id,'nome',nome,'avatar_url',avatar_url,'zerados',zerados,'platinas',platinas,
   'horas',round(horas::numeric,1),'pontos',zerados*3+platinas*2) order by zerados*3+platinas*2 desc, horas desc, nome),'[]'::jsonb) from r
$$;
revoke all on function clt_private.club_ranking(uuid) from public, anon, authenticated;

create or replace function public.clt_clubs(p_action text, p_data jsonb default '{}'::jsonb) returns jsonb
language plpgsql security definer set search_path='' as $$
declare me uuid:=auth.uid(); c public.clt_clubs; mon date:=date_trunc('month',current_date)::date; friend uuid; who text; nm text; it public.itens; sid uuid; r record;
 rnd smallint; decided smallint; latest jsonb; lim constant int:=30;
begin
 if me is null then raise exception 'Entre na sua conta.' using errcode='42501'; end if;
 if jsonb_typeof(p_data) is distinct from 'object' then raise exception 'Dados inválidos.'; end if;
 if p_action='mine' then
  -- Votações encerram sozinhas no prazo (a primeira do mês no dia 8; as extras 3 dias depois de abertas).
  for r in select m.club_id, clt_private.club_open_round(m.club_id,mon) rr from public.clt_club_members m where m.user_id=me loop
   if r.rr is not null and current_date>=clt_private.club_deadline(r.club_id,mon,r.rr) then perform clt_private.club_close(r.club_id,mon,r.rr,null); end if;
  end loop;
  return (select coalesce(jsonb_agg(club order by club->>'nome'),'[]'::jsonb) from (
   select jsonb_build_object(
    'id',k.id,'nome',k.nome,'owner',k.owner_id=me,'owner_id',k.owner_id,'month',to_char(mon,'YYYY-MM'),'max_members',lim,
    'round',o.rr,'open',o.rr is not null,
    'deadline',to_char(clt_private.club_deadline(k.id,mon,coalesce(o.rr,1::smallint)),'YYYY-MM-DD'),
    'members',(select coalesce(jsonb_agg(jsonb_build_object('id',p.id,'nome',coalesce(p.nome,'Amigo'),'avatar_url',p.avatar_url,'owner',p.id=k.owner_id) order by p.id<>k.owner_id, p.nome),'[]'::jsonb)
      from public.clt_club_members m join public.perfis_publicos_clt p on p.id=m.user_id where m.club_id=k.id),
    'suggestions',(select coalesce(jsonb_agg(jsonb_build_object('id',g.id,'user_id',g.user_id,'user_name',coalesce(p.nome,'Amigo'),'titulo',g.titulo,
       'votes',(select count(*) from public.clt_club_votes v where v.suggestion_id=g.id),
       'my_vote',exists(select 1 from public.clt_club_votes v where v.suggestion_id=g.id and v.user_id=me),'mine',g.user_id=me) order by g.created_at),'[]'::jsonb)
      from public.clt_club_suggestions g left join public.perfis_publicos_clt p on p.id=g.user_id
      where g.club_id=k.id and g.month=mon and g.round=coalesce(o.rr,(select max(x.round) from public.clt_club_rounds x where x.club_id=k.id and x.month=mon))),
    'pending',(case when k.owner_id=me then (select coalesce(jsonb_agg(jsonb_build_object('id',p.id,'nome',coalesce(p.nome,'Amigo'),'avatar_url',p.avatar_url) order by p.nome),'[]'::jsonb)
      from public.clt_club_invites iv join public.perfis_publicos_clt p on p.id=iv.user_id where iv.club_id=k.id) else '[]'::jsonb end),
    'winner',(select x.titulo from public.clt_club_rounds x where x.club_id=k.id and x.month=mon order by x.round desc limit 1),
    'progress',coalesce((select clt_private.club_progress(k.id,x.titulo) from public.clt_club_rounds x where x.club_id=k.id and x.month=mon order by x.round desc limit 1),'[]'::jsonb),
    'games',(select coalesce(jsonb_agg(jsonb_build_object('round',x.round,'titulo',x.titulo,'progress',clt_private.club_progress(k.id,x.titulo)) order by x.round),'[]'::jsonb)
      from public.clt_club_rounds x where x.club_id=k.id and x.month=mon),
    'can_open_vote',(o.rr is null and exists(select 1 from public.clt_club_rounds x where x.club_id=k.id and x.month=mon)
      and (select max(x.round) from public.clt_club_rounds x where x.club_id=k.id and x.month=mon)<10
      and (k.owner_id=me or exists(select 1 from public.clt_club_rounds x cross join lateral (select ii.status from public.itens ii where ii.user_id=me and ii.categoria='jogos'
        and ((nullif(x.titulo->>'steam_appid','') is not null and ii.steam_appid=(x.titulo->>'steam_appid')::bigint) or lower(trim(ii.nome))=lower(trim(x.titulo->>'nome'))) limit 1) i
        where x.club_id=k.id and x.month=mon and x.round=(select max(y.round) from public.clt_club_rounds y where y.club_id=k.id and y.month=mon) and clt_private.club_finished(i.status)))),
    'ranking',clt_private.club_ranking(k.id),
    'history',(select coalesce(jsonb_agg(jsonb_build_object('month',to_char(x.month,'YYYY-MM'),'round',x.round,'titulo',x.titulo) order by x.month desc, x.round desc),'[]'::jsonb)
      from (select * from public.clt_club_rounds x where x.club_id=k.id and x.month<mon order by x.month desc, x.round desc limit 12) x)
   ) club
   from public.clt_clubs k cross join lateral (select clt_private.club_open_round(k.id,mon) rr) o
   where exists(select 1 from public.clt_club_members m where m.club_id=k.id and m.user_id=me)) q);
 elsif p_action='invites' then
  return (select coalesce(jsonb_agg(jsonb_build_object('club_id',k.id,'nome',k.nome,'invited_by',coalesce(p.nome,'Um amigo'),'avatar_url',p.avatar_url,
    'members',(select count(*) from public.clt_club_members m where m.club_id=k.id),'created_at',iv.created_at) order by iv.created_at desc),'[]'::jsonb)
   from public.clt_club_invites iv join public.clt_clubs k on k.id=iv.club_id left join public.perfis_publicos_clt p on p.id=iv.invited_by where iv.user_id=me);
 elsif p_action in ('accept','decline') then
  select k.* into c from public.clt_clubs k join public.clt_club_invites iv on iv.club_id=k.id and iv.user_id=me where k.id=(p_data->>'club_id')::uuid;
  if c.id is null then raise exception 'Este convite não está mais disponível.'; end if;
  delete from public.clt_club_invites where club_id=c.id and user_id=me;
  if p_action='accept' then
   if (select count(*) from public.clt_club_members where club_id=c.id)>=lim then raise exception 'O clube já está cheio (% pessoas).', lim; end if;
   insert into public.clt_club_members(club_id,user_id) values(c.id,me) on conflict do nothing;
   if found then
    select p.nome into who from public.perfis_publicos_clt p where p.id=me;
    insert into public.notificacoes(destinatario_id,actor_id,tipo,mensagem,referencia_id)
    values(c.owner_id,me,'social_club',coalesce(who,'Um amigo')||' entrou no clube "'||c.nome||'".',c.id);
   end if;
  end if;
  return jsonb_build_array(jsonb_build_object('ok',true,'id',c.id));
 elsif p_action='create' then
  nm:=btrim(coalesce(p_data->>'nome',''));
  if char_length(nm) not between 2 and 40 then raise exception 'Dê um nome de 2 a 40 letras ao clube.'; end if;
  if (select count(*) from public.clt_clubs where owner_id=me)>=5 then raise exception 'Você já criou o máximo de 5 clubes.'; end if;
  insert into public.clt_clubs(owner_id,nome) values(me,nm) returning * into c;
  insert into public.clt_club_members(club_id,user_id) values(c.id,me);
  return jsonb_build_array(jsonb_build_object('ok',true,'id',c.id));
 end if;
 select * into c from public.clt_clubs where id=(p_data->>'club_id')::uuid;
 if c.id is null or not exists(select 1 from public.clt_club_members where club_id=c.id and user_id=me) then raise exception 'Clube indisponível.'; end if;
 rnd:=clt_private.club_open_round(c.id,mon);
 if p_action='rename' then
  if c.owner_id<>me then raise exception 'Só quem criou o clube pode renomear.'; end if;
  nm:=btrim(coalesce(p_data->>'nome',''));
  if char_length(nm) not between 2 and 40 then raise exception 'Dê um nome de 2 a 40 letras ao clube.'; end if;
  update public.clt_clubs set nome=nm where id=c.id;
 elsif p_action='invite' then
  if c.owner_id<>me then raise exception 'Só quem criou o clube pode convidar.'; end if;
  friend:=(p_data->>'friend_id')::uuid;
  if friend is null or friend=me or not public.clt_feature_friend(me,friend) then raise exception 'Convide um amigo atual.'; end if;
  if exists(select 1 from public.clt_club_members where club_id=c.id and user_id=friend) then raise exception 'Essa pessoa já está no clube.'; end if;
  if (select count(*) from public.clt_club_members where club_id=c.id)+(select count(*) from public.clt_club_invites where club_id=c.id)>=lim then
   raise exception 'Limite de % pessoas por clube (contando convites pendentes).', lim; end if;
  insert into public.clt_club_invites(club_id,user_id,invited_by) values(c.id,friend,me) on conflict do nothing;
  if found then
   select p.nome into who from public.perfis_publicos_clt p where p.id=me;
   insert into public.notificacoes(destinatario_id,actor_id,tipo,mensagem,referencia_id)
   values(friend,me,'social_club',coalesce(who,'Um amigo')||' convidou você para o clube "'||c.nome||'". Abra Clubes para aceitar ou recusar.',c.id);
  end if;
 elsif p_action='cancel_invite' then
  if c.owner_id<>me then raise exception 'Só quem criou o clube pode cancelar convites.'; end if;
  delete from public.clt_club_invites where club_id=c.id and user_id=(p_data->>'user_id')::uuid;
 elsif p_action='leave' then
  friend:=coalesce((p_data->>'user_id')::uuid,me);
  if friend<>me and c.owner_id<>me then raise exception 'Só quem criou o clube pode remover pessoas.'; end if;
  if friend=c.owner_id then delete from public.clt_clubs where id=c.id;
  else delete from public.clt_club_members where club_id=c.id and user_id=friend; delete from public.clt_club_votes where club_id=c.id and user_id=friend and month=mon; end if;
 elsif p_action='suggest' then
  if rnd is null then raise exception 'Não há votação aberta no clube agora.'; end if;
  select * into it from public.itens where id=(p_data->>'item_id')::bigint and user_id=me and categoria='jogos';
  if it.id is null then raise exception 'Escolha um jogo da sua biblioteca.'; end if;
  if exists(select 1 from public.clt_club_rounds x where x.club_id=c.id and x.month=mon
    and ((it.steam_appid is not null and nullif(x.titulo->>'steam_appid','')::bigint=it.steam_appid) or lower(trim(x.titulo->>'nome'))=lower(trim(it.nome)))) then
   raise exception 'Esse jogo já foi escolhido neste mês.'; end if;
  delete from public.clt_club_suggestions where club_id=c.id and month=mon and round=rnd and user_id=me;
  insert into public.clt_club_suggestions(club_id,month,round,user_id,titulo)
  values(c.id,mon,rnd,me,jsonb_strip_nulls(jsonb_build_object('nome',it.nome,'capa',it.capa,'steam_appid',it.steam_appid,'capa_adulta',it.capa_adulta,'ano',it.ano,'generos',to_jsonb(it.generos),'categoria','jogos')));
 elsif p_action='vote' then
  if rnd is null then raise exception 'Não há votação aberta no clube agora.'; end if;
  sid:=(p_data->>'suggestion_id')::uuid;
  if not exists(select 1 from public.clt_club_suggestions where id=sid and club_id=c.id and month=mon and round=rnd) then raise exception 'Sugestão indisponível.'; end if;
  insert into public.clt_club_votes(club_id,month,round,user_id,suggestion_id) values(c.id,mon,rnd,me,sid)
  on conflict (club_id,month,round,user_id) do update set suggestion_id=excluded.suggestion_id, created_at=now();
 elsif p_action='close_vote' then
  if c.owner_id<>me then raise exception 'Só quem criou o clube pode encerrar a votação.'; end if;
  if clt_private.club_close(c.id,mon,rnd,me) is null then raise exception 'Ainda não há sugestões para escolher.'; end if;
 elsif p_action='open_vote' then
  if rnd is not null then raise exception 'Já existe uma votação aberta.'; end if;
  select coalesce(max(round),0), (array_agg(titulo order by round desc))[1] into decided, latest from public.clt_club_rounds where club_id=c.id and month=mon;
  if decided=0 then raise exception 'O clube ainda não escolheu o jogo deste mês.'; end if;
  if decided>=10 then raise exception 'Limite de 10 jogos por mês.'; end if;
  if c.owner_id<>me and not exists(select 1 from public.itens ii where ii.user_id=me and ii.categoria='jogos' and clt_private.club_finished(ii.status)
    and ((nullif(latest->>'steam_appid','') is not null and ii.steam_appid=(latest->>'steam_appid')::bigint) or lower(trim(ii.nome))=lower(trim(latest->>'nome')))) then
   raise exception 'Zere o jogo atual do clube para abrir uma nova votação.'; end if;
  insert into public.clt_club_polls(club_id,month,round,opened_by,deadline) values(c.id,mon,decided+1,me,current_date+3);
  select p.nome into who from public.perfis_publicos_clt p where p.id=me;
  insert into public.notificacoes(destinatario_id,actor_id,tipo,mensagem,referencia_id)
  select m.user_id, me, 'social_club', coalesce(who,'Um amigo')||' abriu uma votação para o próximo jogo do clube "'||c.nome||'".', c.id
  from public.clt_club_members m where m.club_id=c.id and m.user_id<>me;
 elsif p_action='cancel_vote' then
  if c.owner_id<>me then raise exception 'Só quem criou o clube pode cancelar a votação.'; end if;
  if rnd is null or rnd=1 then raise exception 'Não há votação extra aberta.'; end if;
  delete from public.clt_club_suggestions where club_id=c.id and month=mon and round=rnd;
  delete from public.clt_club_polls where club_id=c.id and month=mon and round=rnd;
 else
  raise exception 'Ação inválida.';
 end if;
 return '[{"ok":true}]'::jsonb;
end $$;
revoke all on function public.clt_clubs(text,jsonb) from public, anon;
grant execute on function public.clt_clubs(text,jsonb) to authenticated;

-- Rotina diária: fecha votações vencidas (inclusive as extras) e lembra quem ainda não votou na véspera.
create or replace function clt_private.club_daily() returns void
language plpgsql security definer set search_path='' as $$
declare mon date := date_trunc('month',(now() at time zone 'America/Sao_Paulo'))::date; today date := (now() at time zone 'America/Sao_Paulo')::date; r record;
begin
 for r in select k.id, o.rr from public.clt_clubs k cross join lateral (select clt_private.club_open_round(k.id,mon) rr) o
  where o.rr is not null and today>=clt_private.club_deadline(k.id,mon,o.rr) loop
  perform clt_private.club_close(r.id,mon,r.rr,null);
 end loop;
 insert into public.notificacoes(destinatario_id,tipo,mensagem,referencia_id)
 select m.user_id,'social_club','⏳ A votação do clube "'||k.nome||'" termina amanhã. Vote no próximo jogo!',k.id
 from public.clt_clubs k cross join lateral (select clt_private.club_open_round(k.id,mon) rr) o
 join public.clt_club_members m on m.club_id=k.id
 where o.rr is not null and today=clt_private.club_deadline(k.id,mon,o.rr)-1
  and exists(select 1 from public.clt_club_suggestions s where s.club_id=k.id and s.month=mon and s.round=o.rr)
  and not exists(select 1 from public.clt_club_votes v where v.club_id=k.id and v.month=mon and v.round=o.rr and v.user_id=m.user_id)
  and not exists(select 1 from public.notificacoes n where n.destinatario_id=m.user_id and n.tipo='social_club' and n.referencia_id=k.id
   and n.mensagem like '⏳%' and n.created_at>now()-interval '20 hours');
end $$;
revoke all on function clt_private.club_daily() from public, anon, authenticated;

-- A versão antiga (sem rodada) não é mais usada.
drop function if exists clt_private.club_close(uuid,date,uuid);
