-- Notificações sociais: amigo zerou/platinou, lembrete da votação do clube e fechamento automático,
-- com três novas chaves de preferência (amigos_jogos, clube, desafios).

alter table public.clt_notification_preferences
 add column if not exists amigos_jogos boolean not null default true,
 add column if not exists clube boolean not null default true,
 add column if not exists desafios boolean not null default true;

-- Salvar preferências: as chaves novas são opcionais (versões antigas dos apps não as enviam).
do $do$
declare def text; old text := 'progresso=(p_data->>''progresso'')::boolean,updated_at=now()';
begin
 def := pg_get_functiondef('public.clt_features(text,jsonb)'::regprocedure);
 if position('amigos_jogos=' in def)=0 then
  if position(old in def)=0 then raise exception 'clt_features: trecho de preferências não encontrado'; end if;
  execute replace(def, old, 'progresso=(p_data->>''progresso'')::boolean,amigos_jogos=coalesce((p_data->>''amigos_jogos'')::boolean,amigos_jogos),clube=coalesce((p_data->>''clube'')::boolean,clube),desafios=coalesce((p_data->>''desafios'')::boolean,desafios),updated_at=now()');
 end if;
end $do$;

create or replace function public.clt_filter_notification_preferences()
returns trigger language plpgsql security definer set search_path to 'pg_catalog','public','pg_temp' as $function$
declare p public.clt_notification_preferences;
begin
 select * into p from public.clt_notification_preferences where user_id=new.destinatario_id;
 if not found then return new; end if;
 if (new.tipo in ('chat_message','chat_group_message') and not p.mensagens)
 or (new.tipo='social_friend_game' and not p.amigos_jogos)
 or (new.tipo='social_club' and not p.clube)
 or (new.tipo='desafio' and not p.desafios)
 or (new.tipo like 'social_%' and new.tipo not in ('social_friend_game','social_club') and not p.social)
 or (new.tipo in ('convite','amizade_aceita','group_invite','chat_group_invite','convite_grupo') and not p.amizades)
 or (new.tipo='friend_recommendation' and not p.indicacoes)
 or (new.tipo in ('conquista','nivel','level','missao','missao_concluida') and not p.progresso) then return null; end if;
 return new;
end; $function$;

-- Amigo zerou ou platinou: avisa os amigos (sem bloqueados, no máximo 1 aviso por jogo e pessoa em 7 dias).
create or replace function clt_private.notify_friend_game() returns trigger
language plpgsql security definer set search_path='' as $$
declare verb text; who text; prev text := coalesce(new.meta->>'status_anterior','');
begin
 if new.categoria is distinct from 'jogos' or new.tipo not in ('item','game_share') or new.nome is null then return null; end if;
 if new.tipo='game_share' then
  if new.meta->>'acao'='finished' then verb:='zerou'; else return null; end if;
 elsif coalesce(new.status,'') ~* '(platina|100%)' and prev !~* '(platina|100%)' then verb:='platinou';
 elsif coalesce(new.status,'') ~* 'zerad' and prev !~* '(zerad|platina|100%)' then verb:='zerou';
 else return null; end if;
 select coalesce(nullif(btrim(p.nome),''),'Um amigo') into who from public.perfis_publicos_clt p where p.id=new.user_id;
 insert into public.notificacoes(destinatario_id,actor_id,tipo,mensagem)
 select a.user_id,new.user_id,'social_friend_game',
  case when verb='platinou' then '🏆 ' else '✅ ' end||coalesce(who,'Um amigo')||' '||verb||' "'||new.nome||'"!'
 from public.amigos a
 where a.amigo_id=new.user_id and a.user_id<>new.user_id
  and not exists(select 1 from public.bloqueios_clt b where (b.bloqueador_id=a.user_id and b.bloqueado_id=new.user_id) or (b.bloqueador_id=new.user_id and b.bloqueado_id=a.user_id))
  and not exists(select 1 from public.notificacoes n where n.destinatario_id=a.user_id and n.actor_id=new.user_id and n.tipo='social_friend_game'
   and n.mensagem like '%"'||new.nome||'"%' and n.created_at>now()-interval '7 days');
 return null;
end $$;
revoke all on function clt_private.notify_friend_game() from public, anon, authenticated;
drop trigger if exists clt_notify_friend_game on public.clt_activity_events;
create trigger clt_notify_friend_game after insert on public.clt_activity_events
 for each row execute function clt_private.notify_friend_game();

-- Rotina diária do clube: fecha votações vencidas (avisa o jogo escolhido) e lembra quem ainda não votou
-- na véspera do prazo.
create or replace function clt_private.club_daily() returns void
language plpgsql security definer set search_path='' as $$
declare mon date := date_trunc('month',(now() at time zone 'America/Sao_Paulo'))::date; today date := (now() at time zone 'America/Sao_Paulo')::date; r record;
begin
 for r in select k.id from public.clt_clubs k
  where today>=greatest(mon+7,k.created_at::date+3)
   and not exists(select 1 from public.clt_club_rounds x where x.club_id=k.id and x.month=mon) loop
  perform clt_private.club_close(r.id,mon,null);
 end loop;
 insert into public.notificacoes(destinatario_id,tipo,mensagem,referencia_id)
 select m.user_id,'social_club','⏳ A votação do clube "'||k.nome||'" termina amanhã. Vote no jogo do mês!',k.id
 from public.clt_clubs k join public.clt_club_members m on m.club_id=k.id
 where today=greatest(mon+7,k.created_at::date+3)-1
  and exists(select 1 from public.clt_club_suggestions s where s.club_id=k.id and s.month=mon)
  and not exists(select 1 from public.clt_club_rounds x where x.club_id=k.id and x.month=mon)
  and not exists(select 1 from public.clt_club_votes v where v.club_id=k.id and v.month=mon and v.user_id=m.user_id)
  and not exists(select 1 from public.notificacoes n where n.destinatario_id=m.user_id and n.tipo='social_club' and n.referencia_id=k.id
   and n.mensagem like '⏳%' and n.created_at>now()-interval '20 hours');
end $$;
revoke all on function clt_private.club_daily() from public, anon, authenticated;

create extension if not exists pg_cron;
select cron.unschedule(jobid) from cron.job where jobname='clt-club-daily';
select cron.schedule('clt-club-daily','7 13 * * *','select clt_private.club_daily()');
