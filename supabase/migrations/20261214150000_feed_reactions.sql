-- Reações no feed de jogos: até 6 emojis por atividade (uma reação por pessoa).
-- O "curtir" antigo continua funcionando como ❤️.
alter table public.clt_game_activity_likes add column if not exists emoji text not null default '❤️';
alter table public.clt_game_activity_likes drop constraint if exists clt_game_activity_likes_emoji_check;
alter table public.clt_game_activity_likes add constraint clt_game_activity_likes_emoji_check
 check (emoji in ('❤️','🔥','👏','🎉','😮','😂'));

-- Aviso ao dono da atividade (uma vez por pessoa e atividade, nunca para si mesmo).
create or replace function public.clt_notify_feed_reaction(p_event bigint) returns void
language plpgsql security definer set search_path='' as $$
declare me uuid:=auth.uid(); owner uuid; game text; who text; mark text;
begin
 if me is null then return; end if;
 select l.emoji into mark from public.clt_game_activity_likes l where l.event_id=p_event and l.user_id=me;
 if mark is null then return; end if;
 select e.user_id, e.nome into owner, game from public.clt_activity_events e where e.id=p_event;
 if owner is null or owner=me then return; end if;
 if exists(select 1 from public.notificacoes n where n.destinatario_id=owner and n.actor_id=me and n.tipo='social_feed_reaction'
   and n.mensagem like '%"'||coalesce(game,'')||'"%' and n.created_at>now()-interval '1 day') then return; end if;
 select p.nome into who from public.perfis_publicos_clt p where p.id=me;
 insert into public.notificacoes(destinatario_id, actor_id, tipo, mensagem)
 values (owner, me, 'social_feed_reaction', coalesce(who,'Um amigo')||' reagiu com '||mark||' à sua atividade em "'||coalesce(game,'um jogo')||'".');
end $$;
revoke all on function public.clt_notify_feed_reaction(bigint) from public, anon;
grant execute on function public.clt_notify_feed_reaction(bigint) to authenticated;

create or replace function public.clt_game_feed(p_action text default 'list', p_data jsonb default '{}'::jsonb) returns jsonb
language plpgsql set search_path='' as $$
declare
 uid uuid:=auth.uid(); result jsonb; game public.itens%rowtype; v_event bigint; action text; cursor_time timestamptz; cursor_id bigint; mark text; had boolean;
begin
 if uid is null then raise exception 'Não autenticado' using errcode='42501'; end if;
 if jsonb_typeof(p_data) is distinct from 'object' or octet_length(p_data::text)>2048 then raise exception 'Dados inválidos'; end if;
 if p_action='list' then
  cursor_time:=(p_data->>'before_time')::timestamptz;
  cursor_id:=(p_data->>'before_id')::bigint;
  if (cursor_time is null)<>(cursor_id is null) then raise exception 'Página inválida';end if;
  with page as materialized (
   select e.*,jsonb_build_object('nome',i.nome,'categoria','jogos','capa',i.capa,'capa_adulta',i.capa_adulta,'ano',i.ano,'generos',i.generos,'plataforma',i.plataforma,'steam_appid',i.steam_appid) as title,
    jsonb_build_object('id',p.id,'nome',p.nome,'avatar_url',p.avatar_url) as author
   from public.clt_activity_events e
   join public.itens i on i.id=e.item_id and i.user_id=e.user_id and i.categoria='jogos'
   join public.perfis_publicos_clt p on p.id=e.user_id
   where e.categoria='jogos' and e.tipo in ('item','game_share')
    and (cursor_time is null or (e.created_at,e.id)<(cursor_time,cursor_id))
    and (e.meta->>'acao' is distinct from 'atualizou' or e.status is distinct from e.meta->>'status_anterior')
   order by e.created_at desc,e.id desc limit 20
  )
  select coalesce(jsonb_agg(jsonb_build_object('id',e.id::text,'user_id',e.user_id,'created_at',e.created_at,'status',e.status,'meta',e.meta,'title',e.title,'author',e.author,
   'liked',exists(select 1 from public.clt_game_activity_likes l where l.event_id=e.id and l.user_id=uid),
   'like_count',(select count(*) from public.clt_game_activity_likes l where l.event_id=e.id),
   'my_reaction',(select l.emoji from public.clt_game_activity_likes l where l.event_id=e.id and l.user_id=uid),
   'reactions',coalesce((select jsonb_object_agg(r.emoji,r.n) from (select l.emoji,count(*) n from public.clt_game_activity_likes l where l.event_id=e.id group by l.emoji) r),'{}'::jsonb))
   order by e.created_at desc,e.id desc),'[]'::jsonb)
  into result from page e;
  return result;
 elsif p_action='share' then
  action:=p_data->>'action';
  if action is null or action not in ('started','recommend','finished') then raise exception 'Escolha uma atividade';end if;
  select * into game from public.itens where id=(p_data->>'item_id')::bigint and user_id=uid and categoria='jogos';
  if not found then raise exception 'Escolha um jogo da sua biblioteca' using errcode='42501';end if;
  perform pg_catalog.pg_advisory_xact_lock(pg_catalog.hashtextextended(uid::text,37));
  select id into v_event from public.clt_activity_events where user_id=uid and tipo='game_share' and item_id=game.id and meta->>'acao'=action and created_at>now()-interval '30 seconds' order by id desc limit 1;
  if v_event is null then
   if (select count(*) from public.clt_activity_events where user_id=uid and tipo='game_share' and created_at>now()-interval '1 hour')>=30 then raise exception 'Aguarde antes de compartilhar mais jogos';end if;
   insert into public.clt_activity_events(user_id,tipo,item_id,categoria,nome,status,meta)
   values(uid,'game_share',game.id,'jogos',game.nome,game.status,jsonb_build_object('acao',action)) returning id into v_event;
  end if;
  return jsonb_build_array(jsonb_build_object('id',v_event::text));
 elsif p_action in ('like','react') then
  v_event:=(p_data->>'id')::bigint;
  if p_action='like' then
   if jsonb_typeof(p_data->'liked') is distinct from 'boolean' then raise exception 'Curtida inválida';end if;
   mark:=case when (p_data->>'liked')::boolean then '❤️' end;
  else
   if jsonb_typeof(p_data->'emoji') not in ('string','null') then raise exception 'Reação inválida';end if;
   mark:=nullif(p_data->>'emoji','');
   if mark is not null and mark not in ('❤️','🔥','👏','🎉','😮','😂') then raise exception 'Reação inválida';end if;
  end if;
  if not exists(select 1 from public.clt_activity_events e join public.itens i on i.id=e.item_id and i.user_id=e.user_id where e.id=v_event and e.categoria='jogos' and i.categoria='jogos') then raise exception 'Atividade indisponível' using errcode='42501';end if;
  had:=exists(select 1 from public.clt_game_activity_likes l where l.event_id=v_event and l.user_id=uid);
  if mark is null then
   delete from public.clt_game_activity_likes l where l.event_id=v_event and l.user_id=uid;
  elsif p_action='like' and had then
   null; -- já reagiu: o curtir antigo não troca a reação escolhida
  else
   delete from public.clt_game_activity_likes l where l.event_id=v_event and l.user_id=uid;
   insert into public.clt_game_activity_likes(event_id,user_id,emoji) values(v_event,uid,mark);
   if not had then perform public.clt_notify_feed_reaction(v_event); end if;
  end if;
  return jsonb_build_array(jsonb_build_object(
   'liked',exists(select 1 from public.clt_game_activity_likes l where l.event_id=v_event and l.user_id=uid),
   'like_count',(select count(*) from public.clt_game_activity_likes l where l.event_id=v_event),
   'my_reaction',(select l.emoji from public.clt_game_activity_likes l where l.event_id=v_event and l.user_id=uid),
   'reactions',coalesce((select jsonb_object_agg(r.emoji,r.n) from (select l.emoji,count(*) n from public.clt_game_activity_likes l where l.event_id=v_event group by l.emoji) r),'{}'::jsonb)));
 elsif p_action='delete' then
  delete from public.clt_activity_events where id=(p_data->>'id')::bigint and user_id=uid and tipo='game_share';
  if not found then raise exception 'Publicação indisponível' using errcode='42501';end if;
  return '[]'::jsonb;
 end if;
 raise exception 'Ação inválida';
end $$;
