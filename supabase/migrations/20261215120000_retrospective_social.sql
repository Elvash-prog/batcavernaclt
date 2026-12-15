-- Capítulo social da Retrospectiva: amigos novos, reações, clubes, desafios e recomendações do ano.
-- Só lê dados de quem chama (auth.uid()); nomes vêm do perfil público.
create or replace function public.clt_retrospective_social(p_year integer)
returns jsonb
language plpgsql
stable
security definer
set search_path to ''
as $function$
declare
 me uuid := (select auth.uid());
 y0 timestamptz; y1 timestamptz;
 result jsonb;
begin
 if me is null then raise exception 'Não autenticado' using errcode='42501'; end if;
 if p_year is null or p_year < 2000 or p_year > 2100 then raise exception 'Ano inválido'; end if;
 y0 := make_timestamptz(p_year,1,1,0,0,0,'America/Sao_Paulo');
 y1 := make_timestamptz(p_year+1,1,1,0,0,0,'America/Sao_Paulo');
 with
 received as (
  select l.user_id, l.emoji from public.clt_game_activity_likes l
  join public.clt_activity_events e on e.id=l.event_id
  where e.user_id=me and l.user_id<>me and l.created_at>=y0 and l.created_at<y1
 ),
 given as (
  select e.user_id from public.clt_game_activity_likes l
  join public.clt_activity_events e on e.id=l.event_id
  where l.user_id=me and e.user_id<>me and l.created_at>=y0 and l.created_at<y1
 ),
 duels as (
  select case when c.creator=me then c.opponent else c.creator end as friend,
   case when c.creator=me then c.creator_score else c.opponent_score end as mine,
   case when c.creator=me then c.opponent_score else c.creator_score end as theirs
  from public.clt_challenges c
  where me in (c.creator,c.opponent) and c.status='finished' and c.finished_at>=y0 and c.finished_at<y1
 ),
 recs as (
  select r.sender_id, r.recipient_id from public.clt_friend_recommendations r
  where me in (r.sender_id,r.recipient_id) and r.created_at>=y0 and r.created_at<y1
 ),
 rounds as (
  select r.club_id, r.suggestion_id from public.clt_club_rounds r
  join public.clt_club_members m on m.club_id=r.club_id and m.user_id=me
  where r.month>=make_date(p_year,1,1) and r.month<make_date(p_year+1,1,1)
 ),
 -- Parceiro do ano: quem mais trocou reações, desafios e recomendações com você (só amigos atuais).
 partner as (
  select x.friend, sum(x.w) as score from (
   select user_id as friend, 1 as w from received
   union all select user_id, 1 from given
   union all select friend, 3 from duels
   union all select case when sender_id=me then recipient_id else sender_id end, 2 from recs
  ) x
  where exists(select 1 from public.amigos a where a.user_id=me and a.amigo_id=x.friend)
  group by x.friend order by 2 desc limit 1
 )
 select jsonb_build_object(
  'year', p_year,
  'new_friends', (select count(*) from public.amigos a where a.user_id=me and a.created_at>=y0 and a.created_at<y1),
  'friends', (select count(*) from public.amigos a where a.user_id=me),
  'reactions_received', (select count(*) from received),
  'reactions_given', (select count(*) from given),
  'top_emoji', (select emoji from received group by emoji order by count(*) desc, emoji limit 1),
  'clubs', (select count(distinct club_id) from rounds),
  'club_rounds', (select count(*) from rounds),
  'club_wins', (select count(*) from rounds r join public.clt_club_suggestions s on s.id=r.suggestion_id where s.user_id=me),
  'votes', (select count(*) from public.clt_club_votes v where v.user_id=me and v.month>=make_date(p_year,1,1) and v.month<make_date(p_year+1,1,1)),
  'challenges', (select count(*) from duels),
  'challenge_wins', (select count(*) from duels where mine>theirs),
  'recs_sent', (select count(*) from recs where sender_id=me),
  'recs_received', (select count(*) from recs where recipient_id=me),
  'partner', (select jsonb_build_object('id',p.id,'nome',coalesce(nullif(btrim(p.nome),''),'Amigo'),'avatar_url',p.avatar_url,'score',pt.score)
              from partner pt join public.perfis_publicos_clt p on p.id=pt.friend)
 ) into result;
 return result;
end $function$;

revoke all on function public.clt_retrospective_social(integer) from public, anon;
grant execute on function public.clt_retrospective_social(integer) to authenticated;
