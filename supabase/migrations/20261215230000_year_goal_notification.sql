-- Virada do ano: em 1º de janeiro, convida quem usou as metas (ou zerou algo) no ano anterior
-- a definir a meta do ano novo. Tipo 'meta_ano' respeita a preferência "progresso".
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
 or (new.tipo in ('conquista','nivel','level','missao','missao_concluida','meta_ano') and not p.progresso) then return null; end if;
 return new;
end; $function$;

create or replace function clt_private.year_goal_invite() returns void
language plpgsql security definer set search_path='' as $$
declare y int := extract(year from (now() at time zone 'America/Sao_Paulo'))::int;
begin
 insert into public.notificacoes(destinatario_id,tipo,mensagem)
 select u.id,'meta_ano','🎆 Feliz '||y||'! Veja seu resumo de '||(y-1)||' e defina quantos jogos quer zerar este ano.'
 from public.perfis u
 where (exists(select 1 from public.clt_user_goals g where g.user_id=u.id and g.year<y)
    or exists(select 1 from public.itens j where j.user_id=u.id and j.categoria='jogos' and j.data>=make_date(y-1,1,1) and j.data<make_date(y,1,1)))
  and not exists(select 1 from public.clt_user_goals g where g.user_id=u.id and g.year=y and g.finish_goal>0)
  and not exists(select 1 from public.notificacoes n where n.destinatario_id=u.id and n.tipo='meta_ano' and n.created_at>now()-interval '300 days');
end $$;
revoke all on function clt_private.year_goal_invite() from public, anon, authenticated;

select cron.unschedule(jobid) from cron.job where jobname='clt-year-goal';
select cron.schedule('clt-year-goal','17 13 1 1 *','select clt_private.year_goal_invite()');
