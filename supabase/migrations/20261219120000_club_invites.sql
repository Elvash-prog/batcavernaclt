-- Clube do mês: convidar um amigo agora gera um convite pendente; a pessoa só entra no clube depois de aceitar.
create table if not exists public.clt_club_invites (
 club_id uuid not null references public.clt_clubs(id) on delete cascade,
 user_id uuid not null references auth.users(id) on delete cascade,
 invited_by uuid not null references auth.users(id) on delete cascade,
 created_at timestamptz not null default now(),
 primary key (club_id, user_id)
);
create index if not exists clt_club_invites_user_id_idx on public.clt_club_invites(user_id);
create index if not exists clt_club_invites_invited_by_idx on public.clt_club_invites(invited_by);
-- Acesso somente pela função clt_clubs (security definer).
alter table public.clt_club_invites enable row level security;
revoke all on public.clt_club_invites from public, anon, authenticated;

create or replace function public.clt_clubs(p_action text, p_data jsonb default '{}'::jsonb) returns jsonb
language plpgsql security definer set search_path='' as $$
declare me uuid:=auth.uid(); c public.clt_clubs; mon date:=date_trunc('month',current_date)::date; friend uuid; who text; nm text; it public.itens; sid uuid; r record;
begin
 if me is null then raise exception 'Entre na sua conta.' using errcode='42501'; end if;
 if jsonb_typeof(p_data) is distinct from 'object' then raise exception 'Dados inválidos.'; end if;
 if p_action='mine' then
  -- Votação encerra sozinha no dia 8 (ou 3 dias depois de o clube ser criado, se for mais tarde).
  for r in select m.club_id from public.clt_club_members m join public.clt_clubs k on k.id=m.club_id
   where m.user_id=me and current_date>=greatest(mon+7,k.created_at::date+3)
   and not exists(select 1 from public.clt_club_rounds x where x.club_id=m.club_id and x.month=mon) loop
   perform clt_private.club_close(r.club_id,mon,null);
  end loop;
  return (select coalesce(jsonb_agg(club order by club->>'nome'),'[]'::jsonb) from (
   select jsonb_build_object(
    'id',k.id,'nome',k.nome,'owner',k.owner_id=me,'owner_id',k.owner_id,'month',to_char(mon,'YYYY-MM'),
    'deadline',to_char(greatest(mon+7,k.created_at::date+3),'YYYY-MM-DD'),
    'open',not exists(select 1 from public.clt_club_rounds x where x.club_id=k.id and x.month=mon),
    'members',(select coalesce(jsonb_agg(jsonb_build_object('id',p.id,'nome',coalesce(p.nome,'Amigo'),'avatar_url',p.avatar_url,'owner',p.id=k.owner_id) order by p.id<>k.owner_id, p.nome),'[]'::jsonb)
      from public.clt_club_members m join public.perfis_publicos_clt p on p.id=m.user_id where m.club_id=k.id),
    'suggestions',(select coalesce(jsonb_agg(jsonb_build_object('id',g.id,'user_id',g.user_id,'user_name',coalesce(p.nome,'Amigo'),'titulo',g.titulo,
       'votes',(select count(*) from public.clt_club_votes v where v.suggestion_id=g.id),
       'my_vote',exists(select 1 from public.clt_club_votes v where v.suggestion_id=g.id and v.user_id=me),'mine',g.user_id=me) order by g.created_at),'[]'::jsonb)
      from public.clt_club_suggestions g left join public.perfis_publicos_clt p on p.id=g.user_id where g.club_id=k.id and g.month=mon),
    'pending',(case when k.owner_id=me then (select coalesce(jsonb_agg(jsonb_build_object('id',p.id,'nome',coalesce(p.nome,'Amigo'),'avatar_url',p.avatar_url) order by p.nome),'[]'::jsonb)
      from public.clt_club_invites iv join public.perfis_publicos_clt p on p.id=iv.user_id where iv.club_id=k.id) else '[]'::jsonb end),
    'winner',(select x.titulo from public.clt_club_rounds x where x.club_id=k.id and x.month=mon),
    'progress',(select coalesce(jsonb_agg(jsonb_build_object('id',p.id,'nome',coalesce(p.nome,'Amigo'),'avatar_url',p.avatar_url,'has',i.id is not null,'status',i.status,'horas',i.horas) order by i.horas desc nulls last, p.nome),'[]'::jsonb)
      from public.clt_club_rounds x join public.clt_club_members m on m.club_id=x.club_id join public.perfis_publicos_clt p on p.id=m.user_id
      left join lateral (select ii.id, ii.status, ii.horas from public.itens ii where ii.user_id=m.user_id and ii.categoria='jogos'
        and ((nullif(x.titulo->>'steam_appid','') is not null and ii.steam_appid=(x.titulo->>'steam_appid')::bigint) or lower(trim(ii.nome))=lower(trim(x.titulo->>'nome')))
        order by ii.horas desc nulls last limit 1) i on true
      where x.club_id=k.id and x.month=mon),
    'history',(select coalesce(jsonb_agg(jsonb_build_object('month',to_char(x.month,'YYYY-MM'),'titulo',x.titulo) order by x.month desc),'[]'::jsonb)
      from (select * from public.clt_club_rounds x where x.club_id=k.id and x.month<mon order by x.month desc limit 6) x)
   ) club
   from public.clt_clubs k where exists(select 1 from public.clt_club_members m where m.club_id=k.id and m.user_id=me)) q);
 elsif p_action='invites' then
  return (select coalesce(jsonb_agg(jsonb_build_object('club_id',k.id,'nome',k.nome,'invited_by',coalesce(p.nome,'Um amigo'),'avatar_url',p.avatar_url,
    'members',(select count(*) from public.clt_club_members m where m.club_id=k.id),'created_at',iv.created_at) order by iv.created_at desc),'[]'::jsonb)
   from public.clt_club_invites iv join public.clt_clubs k on k.id=iv.club_id left join public.perfis_publicos_clt p on p.id=iv.invited_by where iv.user_id=me);
 elsif p_action in ('accept','decline') then
  select k.* into c from public.clt_clubs k join public.clt_club_invites iv on iv.club_id=k.id and iv.user_id=me where k.id=(p_data->>'club_id')::uuid;
  if c.id is null then raise exception 'Este convite não está mais disponível.'; end if;
  delete from public.clt_club_invites where club_id=c.id and user_id=me;
  if p_action='accept' then
   if (select count(*) from public.clt_club_members where club_id=c.id)>=12 then raise exception 'O clube já está cheio (12 pessoas).'; end if;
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
  if (select count(*) from public.clt_club_members where club_id=c.id)+(select count(*) from public.clt_club_invites where club_id=c.id)>=12 then raise exception 'Limite de 12 pessoas por clube (contando convites pendentes).'; end if;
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
  if exists(select 1 from public.clt_club_rounds where club_id=c.id and month=mon) then raise exception 'A votação deste mês já terminou.'; end if;
  select * into it from public.itens where id=(p_data->>'item_id')::bigint and user_id=me and categoria='jogos';
  if it.id is null then raise exception 'Escolha um jogo da sua biblioteca.'; end if;
  delete from public.clt_club_suggestions where club_id=c.id and month=mon and user_id=me;
  insert into public.clt_club_suggestions(club_id,month,user_id,titulo)
  values(c.id,mon,me,jsonb_strip_nulls(jsonb_build_object('nome',it.nome,'capa',it.capa,'steam_appid',it.steam_appid,'capa_adulta',it.capa_adulta,'ano',it.ano,'generos',to_jsonb(it.generos),'categoria','jogos')));
 elsif p_action='vote' then
  if exists(select 1 from public.clt_club_rounds where club_id=c.id and month=mon) then raise exception 'A votação deste mês já terminou.'; end if;
  sid:=(p_data->>'suggestion_id')::uuid;
  if not exists(select 1 from public.clt_club_suggestions where id=sid and club_id=c.id and month=mon) then raise exception 'Sugestão indisponível.'; end if;
  insert into public.clt_club_votes(club_id,month,user_id,suggestion_id) values(c.id,mon,me,sid)
  on conflict (club_id,month,user_id) do update set suggestion_id=excluded.suggestion_id, created_at=now();
 elsif p_action='close_vote' then
  if c.owner_id<>me then raise exception 'Só quem criou o clube pode encerrar a votação.'; end if;
  if clt_private.club_close(c.id,mon,me) is null then raise exception 'Ainda não há sugestões para escolher.'; end if;
 else
  raise exception 'Ação inválida.';
 end if;
 return '[{"ok":true}]'::jsonb;
end $$;
revoke all on function public.clt_clubs(text,jsonb) from public, anon;
grant execute on function public.clt_clubs(text,jsonb) to authenticated;
