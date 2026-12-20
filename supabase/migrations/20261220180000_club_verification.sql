-- Clube do mês: verificação de quem zerou.
--  * Primeira vez: conquistas da Steam desbloqueadas depois da escolha mostram o selo "verificado pela Steam".
--  * De novo: "Zerei de novo" conta na hora se o PC mediu pelo menos 60% do tempo para zerar desde a escolha;
--    senão fica aguardando a confirmação de outro membro do clube.

alter table public.clt_club_finishes add column if not exists proof text check (proof in ('pc','club'));

create table if not exists public.clt_club_claims (
 club_id uuid not null,
 month date not null,
 round smallint not null,
 user_id uuid not null references auth.users(id) on delete cascade,
 platinum boolean not null default false,
 created_at timestamptz not null default now(),
 primary key (club_id, month, round, user_id),
 foreign key (club_id, month, round) references public.clt_club_rounds(club_id, month, round) on delete cascade
);
create index if not exists clt_club_claims_user_idx on public.clt_club_claims(user_id);
alter table public.clt_club_claims enable row level security;
revoke all on public.clt_club_claims from public, anon, authenticated;

-- Horas medidas pelo PC (não digitadas) no jogo do clube desde a escolha.
create or replace function clt_private.club_pc_hours(p_user uuid, p_titulo jsonb, p_since timestamptz) returns numeric
language sql stable security definer set search_path='' as $$
 select coalesce(sum(ps.elapsed_seconds),0)/3600.0 from public.clt_pc_play_sessions ps join public.itens ii on ii.id=ps.item_id and ii.user_id=p_user
 where ps.user_id=p_user and ps.updated_at>p_since and ii.categoria='jogos'
  and ((nullif(p_titulo->>'steam_appid','') is not null and ii.steam_appid=(p_titulo->>'steam_appid')::bigint) or lower(trim(ii.nome))=lower(trim(p_titulo->>'nome')))
$$;
revoke all on function clt_private.club_pc_hours(uuid,jsonb,timestamptz) from public, anon, authenticated;

-- Meta de horas para o "Zerei de novo" valer sozinho: 60% do tempo para zerar (o da pessoa ou, se não tiver, o maior do clube).
create or replace function clt_private.club_replay_goal(p_club uuid, p_titulo jsonb, p_user uuid) returns numeric
language sql stable security definer set search_path='' as $$
 select round(coalesce(
  (select max(ii.tempo_est) from public.itens ii where ii.user_id=p_user and ii.categoria='jogos' and ii.tempo_est>0
    and ((nullif(p_titulo->>'steam_appid','') is not null and ii.steam_appid=(p_titulo->>'steam_appid')::bigint) or lower(trim(ii.nome))=lower(trim(p_titulo->>'nome')))),
  (select max(ii.tempo_est) from public.clt_club_members m join public.itens ii on ii.user_id=m.user_id and ii.categoria='jogos' and ii.tempo_est>0
    and ((nullif(p_titulo->>'steam_appid','') is not null and ii.steam_appid=(p_titulo->>'steam_appid')::bigint) or lower(trim(ii.nome))=lower(trim(p_titulo->>'nome')))
    where m.club_id=p_club),0)*0.6,1)
$$;
revoke all on function clt_private.club_replay_goal(uuid,jsonb,uuid) from public, anon, authenticated;

-- Conquistas da Steam desbloqueadas a partir do dia da escolha.
create or replace function clt_private.club_steam_since(p_user uuid, p_titulo jsonb, p_since timestamptz) returns boolean
language sql stable security definer set search_path='' as $$
 select exists(select 1 from public.steam_local_progress sp, jsonb_array_elements(sp.achievements) e
  where sp.user_id=p_user and nullif(p_titulo->>'steam_appid','') is not null and sp.steam_appid=(p_titulo->>'steam_appid')::bigint
   and coalesce((e->>'got')::boolean,true) and (e->>'quando') ~ '^\d{4}-\d{2}-\d{2}' and left(e->>'quando',10)>=to_char(p_since at time zone 'America/Sao_Paulo','YYYY-MM-DD'))
$$;
revoke all on function clt_private.club_steam_since(uuid,jsonb,timestamptz) from public, anon, authenticated;

-- Progresso no jogo do clube (ver 20261220170000_club_fresh_start.sql), agora com:
--  pending  = "Zerei de novo" aguardando confirmação; proof = 'steam' | 'pc' | 'club' quando há prova;
--  pc_horas / meta_horas = horas medidas no PC desde a escolha e a meta para o "Zerei de novo" valer sozinho.
create or replace function clt_private.club_progress(p_club uuid, p_titulo jsonb) returns jsonb
language sql stable security definer set search_path='' as $$
 with x as (select r.* from public.clt_club_rounds r where r.club_id=p_club and r.titulo=p_titulo order by r.month desc, r.round desc limit 1),
 rows as (
  select p.id, coalesce(p.nome,'Amigo') nome, p.avatar_url, i.id item, i.status, coalesce(i.horas,0) total, coalesce(s.horas,0) base, coalesce(s.finished,false) pre,
   f.user_id is not null done, coalesce(f.platinum,false) plat, f.proof, cl.user_id is not null claimed, coalesce(cl.platinum,false) claim_plat, x.closed_at
  from public.clt_club_members m join public.perfis_publicos_clt p on p.id=m.user_id
  left join x on true
  left join public.clt_club_starts s on s.club_id=x.club_id and s.month=x.month and s.round=x.round and s.user_id=m.user_id
  left join public.clt_club_finishes f on f.club_id=x.club_id and f.month=x.month and f.round=x.round and f.user_id=m.user_id
  left join public.clt_club_claims cl on cl.club_id=x.club_id and cl.month=x.month and cl.round=x.round and cl.user_id=m.user_id
  left join lateral (select ii.id, ii.status, ii.horas from public.itens ii where ii.user_id=m.user_id and ii.categoria='jogos'
    and ((nullif(p_titulo->>'steam_appid','') is not null and ii.steam_appid=(p_titulo->>'steam_appid')::bigint) or lower(trim(ii.nome))=lower(trim(p_titulo->>'nome')))
    order by ii.horas desc nulls last limit 1) i on true
  where m.club_id=p_club)
 select coalesce(jsonb_agg(jsonb_build_object('id',id,'nome',nome,'avatar_url',avatar_url,'has',item is not null,
   'status',case when plat or (done and clt_private.club_platinum(status) and not pre) then '🏆 100% (Platina)' when done then 'Zerado'
     when pre then 'Rejogando' when clt_private.club_finished(status) then 'Jogando' else status end,
   'library_status',status,'horas',round(greatest(total-base,0)::numeric,1),'total_horas',total,'replay',pre and not done,'finished',done,
   'pending',claimed and not done,'claim_platinum',claim_plat,
   'proof',coalesce(proof,case when done and not pre and closed_at is not null and clt_private.club_steam_since(id,p_titulo,closed_at) then 'steam' end),
   'pc_horas',case when pre and not done and closed_at is not null then round(clt_private.club_pc_hours(id,p_titulo,closed_at),1) end,
   'meta_horas',case when pre and not done then clt_private.club_replay_goal(p_club,p_titulo,id) end)
   order by done desc, greatest(total-base,0) desc, nome),'[]'::jsonb)
 from rows
$$;
revoke all on function clt_private.club_progress(uuid,jsonb) from public, anon, authenticated;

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
      and (k.owner_id=me or exists(select 1 from public.clt_club_finishes f where f.club_id=k.id and f.month=mon and f.user_id=me
        and f.round=(select max(y.round) from public.clt_club_rounds y where y.club_id=k.id and y.month=mon)))),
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
  if c.owner_id<>me and not exists(select 1 from public.clt_club_finishes f where f.club_id=c.id and f.month=mon and f.round=decided and f.user_id=me) then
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
 elsif p_action='replay_finish' then
  -- Quem já tinha zerado antes da escolha registra aqui quando zerar (ou platinar) de novo.
  -- Conta na hora se o PC mediu pelo menos 60% do tempo para zerar desde a escolha; senão, outro membro confirma.
  rnd:=coalesce((p_data->>'round')::smallint,(select max(x.round) from public.clt_club_rounds x where x.club_id=c.id and x.month=mon));
  select * into r from public.clt_club_rounds x where x.club_id=c.id and x.month=mon and x.round=rnd;
  if r.club_id is null then raise exception 'Jogo do clube indisponível.'; end if;
  if not exists(select 1 from public.clt_club_starts s where s.club_id=c.id and s.month=mon and s.round=rnd and s.user_id=me and s.finished) then
   raise exception 'Marque o jogo como zerado na sua biblioteca.'; end if;
  if exists(select 1 from public.clt_club_finishes f where f.club_id=c.id and f.month=mon and f.round=rnd and f.user_id=me and (f.platinum or not coalesce((p_data->>'platinum')::boolean,false))) then
   return '[{"ok":true,"pending":false}]'::jsonb; end if;
  if clt_private.club_replay_goal(c.id,r.titulo,me)>0 and clt_private.club_pc_hours(me,r.titulo,r.closed_at)>=clt_private.club_replay_goal(c.id,r.titulo,me) then
   insert into public.clt_club_finishes(club_id,month,round,user_id,platinum,proof) values(c.id,mon,rnd,me,coalesce((p_data->>'platinum')::boolean,false),'pc')
   on conflict (club_id,month,round,user_id) do update set platinum=public.clt_club_finishes.platinum or excluded.platinum;
   delete from public.clt_club_claims where club_id=c.id and month=mon and round=rnd and user_id=me;
   return '[{"ok":true,"pending":false}]'::jsonb;
  end if;
  insert into public.clt_club_claims(club_id,month,round,user_id,platinum) values(c.id,mon,rnd,me,coalesce((p_data->>'platinum')::boolean,false))
  on conflict (club_id,month,round,user_id) do update set platinum=public.clt_club_claims.platinum or excluded.platinum;
  select p.nome into who from public.perfis_publicos_clt p where p.id=me;
  insert into public.notificacoes(destinatario_id,actor_id,tipo,mensagem,referencia_id)
  select m.user_id, me, 'social_club', coalesce(who,'Um amigo')||' diz que zerou '||coalesce(r.titulo->>'nome','o jogo')||' de novo. Confirme no clube "'||c.nome||'".', c.id
  from public.clt_club_members m where m.club_id=c.id and m.user_id<>me;
  return '[{"ok":true,"pending":true}]'::jsonb;
 elsif p_action='confirm_finish' then
  friend:=(p_data->>'user_id')::uuid;
  rnd:=coalesce((p_data->>'round')::smallint,(select max(x.round) from public.clt_club_rounds x where x.club_id=c.id and x.month=mon));
  if friend is null or friend=me then raise exception 'Outra pessoa do clube precisa confirmar.'; end if;
  select * into r from public.clt_club_claims cl where cl.club_id=c.id and cl.month=mon and cl.round=rnd and cl.user_id=friend;
  if r.club_id is null then raise exception 'Não há nada para confirmar.'; end if;
  insert into public.clt_club_finishes(club_id,month,round,user_id,platinum,proof) values(c.id,mon,rnd,friend,r.platinum,'club')
  on conflict (club_id,month,round,user_id) do update set platinum=public.clt_club_finishes.platinum or excluded.platinum;
  delete from public.clt_club_claims where club_id=c.id and month=mon and round=rnd and user_id=friend;
  select p.nome into who from public.perfis_publicos_clt p where p.id=me;
  insert into public.notificacoes(destinatario_id,actor_id,tipo,mensagem,referencia_id)
  values(friend,me,'social_club',coalesce(who,'Um amigo')||' confirmou que você zerou o jogo do clube "'||c.nome||'".',c.id);
 else
  raise exception 'Ação inválida.';
 end if;
 return '[{"ok":true}]'::jsonb;
end $$;
revoke all on function public.clt_clubs(text,jsonb) from public, anon;
grant execute on function public.clt_clubs(text,jsonb) to authenticated;
