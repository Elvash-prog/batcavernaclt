-- Corrige o aviso "amigo zerou/platinou": só quando o status MUDA (atualização com status anterior)
-- ou no compartilhamento "zerei". Adicionar/importar jogos já zerados não avisa ninguém.
-- Limite extra: no máximo 3 avisos da mesma pessoa para o mesmo amigo a cada 6 horas.
create or replace function clt_private.notify_friend_game() returns trigger
language plpgsql security definer set search_path='' as $$
declare verb text; who text; prev text := new.meta->>'status_anterior';
begin
 if new.categoria is distinct from 'jogos' or new.tipo not in ('item','game_share') or new.nome is null then return null; end if;
 if new.tipo='game_share' then
  if new.meta->>'acao'='finished' then verb:='zerou'; else return null; end if;
 else
  if new.meta->>'acao' is distinct from 'atualizou' or prev is null then return null; end if;
  if coalesce(new.status,'') ~* '(platina|100%)' and prev !~* '(platina|100%)' then verb:='platinou';
  elsif coalesce(new.status,'') ~* 'zerad' and prev !~* '(zerad|platina|100%)' then verb:='zerou';
  else return null; end if;
 end if;
 select coalesce(nullif(btrim(p.nome),''),'Um amigo') into who from public.perfis_publicos_clt p where p.id=new.user_id;
 insert into public.notificacoes(destinatario_id,actor_id,tipo,mensagem)
 select a.user_id,new.user_id,'social_friend_game',
  case when verb='platinou' then '🏆 ' else '✅ ' end||coalesce(who,'Um amigo')||' '||verb||' "'||new.nome||'"!'
 from public.amigos a
 where a.amigo_id=new.user_id and a.user_id<>new.user_id
  and not exists(select 1 from public.bloqueios_clt b where (b.bloqueador_id=a.user_id and b.bloqueado_id=new.user_id) or (b.bloqueador_id=new.user_id and b.bloqueado_id=a.user_id))
  and not exists(select 1 from public.notificacoes n where n.destinatario_id=a.user_id and n.actor_id=new.user_id and n.tipo='social_friend_game'
   and n.mensagem like '%"'||new.nome||'"%' and n.created_at>now()-interval '7 days')
  and (select count(*) from public.notificacoes n where n.destinatario_id=a.user_id and n.actor_id=new.user_id and n.tipo='social_friend_game' and n.created_at>now()-interval '6 hours')<3;
 return null;
end $$;
revoke all on function clt_private.notify_friend_game() from public, anon, authenticated;
