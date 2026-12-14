-- Listas colaborativas: o dono convida amigos, que podem adicionar e remover títulos.
create table if not exists public.clt_custom_list_members (
 list_id uuid not null references public.clt_custom_lists(id) on delete cascade,
 user_id uuid not null references auth.users(id) on delete cascade,
 added_by uuid references auth.users(id) on delete set null,
 created_at timestamptz not null default now(),
 primary key (list_id, user_id)
);
create index if not exists clt_custom_list_members_user_idx on public.clt_custom_list_members(user_id);
alter table public.clt_custom_list_members enable row level security;
revoke all on public.clt_custom_list_members from public, anon, authenticated;
grant select on public.clt_custom_list_members to authenticated;
drop policy if exists list_members_read on public.clt_custom_list_members;
create policy list_members_read on public.clt_custom_list_members for select to authenticated
 using (user_id=(select auth.uid()) or exists(select 1 from public.clt_custom_lists c where c.id=list_id and c.user_id=(select auth.uid())));

-- Quem adicionou cada título (preenchido automaticamente).
alter table public.clt_custom_list_items add column if not exists added_by uuid default auth.uid() references auth.users(id) on delete set null;

-- Ajustes pontuais em clt_features: membros veem a lista e podem adicionar/remover títulos.
do $mig$
declare src text; pairs text[][]; i int;
begin
 select pg_get_functiondef('public.clt_features(text,jsonb)'::regprocedure) into src;
 pairs:=array[
  array['where c.user_id=u or (c.compartilhada and public.clt_feature_friend(u,c.user_id))) q;',
   'where c.user_id=u or (c.compartilhada and public.clt_feature_friend(u,c.user_id)) or exists(select 1 from public.clt_custom_list_members m where m.list_id=c.id and m.user_id=u)) q;'],
  array['''mine'',c.user_id=u,',
   '''mine'',c.user_id=u,''member'',exists(select 1 from public.clt_custom_list_members m where m.list_id=c.id and m.user_id=u),''members'',(select count(*) from public.clt_custom_list_members m where m.list_id=c.id),'],
  array['if l.user_id<>u and not(l.compartilhada and public.clt_feature_friend(u,l.user_id)) then raise exception ''Lista privada.''; end if;',
   'if l.user_id<>u and not(l.compartilhada and public.clt_feature_friend(u,l.user_id)) and not exists(select 1 from public.clt_custom_list_members m where m.list_id=l.id and m.user_id=u) then raise exception ''Lista privada.''; end if;'],
  array['if l.user_id<>u then raise exception ''Esta lista não é sua.''; end if;',
   'if l.user_id<>u and not (p_action in (''add_item'',''remove_item'') and exists(select 1 from public.clt_custom_list_members m where m.list_id=l.id and m.user_id=u)) then raise exception ''Esta lista não é sua.''; end if;']
 ];
 for i in 1..array_length(pairs,1) loop
  if position(pairs[i][1] in src)=0 then raise exception 'clt_features mudou (trecho %); revise a migração das listas colaborativas', i; end if;
  src:=replace(src,pairs[i][1],pairs[i][2]);
 end loop;
 execute src;
end $mig$;

create or replace function public.clt_list_collab(p_action text, p_data jsonb default '{}'::jsonb) returns jsonb
language plpgsql security definer set search_path='' as $$
declare me uuid:=auth.uid(); l public.clt_custom_lists; friend uuid; who text;
begin
 if me is null then raise exception 'Entre na sua conta.' using errcode='42501'; end if;
 if jsonb_typeof(p_data) is distinct from 'object' then raise exception 'Dados inválidos.'; end if;
 select * into l from public.clt_custom_lists where id=(p_data->>'list_id')::uuid;
 if l.id is null then raise exception 'Lista indisponível.'; end if;
 if p_action='members' then
  if l.user_id<>me and not exists(select 1 from public.clt_custom_list_members m where m.list_id=l.id and m.user_id=me) then raise exception 'Lista indisponível.'; end if;
  return (select coalesce(jsonb_agg(x order by (x->>'owner')::boolean desc, x->>'nome'),'[]'::jsonb) from (
   select jsonb_build_object('id',p.id,'nome',coalesce(p.nome,'Amigo'),'avatar_url',p.avatar_url,'owner',true) x from public.perfis_publicos_clt p where p.id=l.user_id
   union all
   select jsonb_build_object('id',p.id,'nome',coalesce(p.nome,'Amigo'),'avatar_url',p.avatar_url,'owner',false) from public.clt_custom_list_members m join public.perfis_publicos_clt p on p.id=m.user_id where m.list_id=l.id) q);
 elsif p_action='invite' then
  if l.user_id<>me then raise exception 'Só o dono da lista pode convidar.'; end if;
  friend:=(p_data->>'friend_id')::uuid;
  if friend is null or friend=me or not public.clt_feature_friend(me,friend) then raise exception 'Convide um amigo atual.'; end if;
  if (select count(*) from public.clt_custom_list_members where list_id=l.id)>=10 then raise exception 'Limite de 10 colaboradores por lista.'; end if;
  insert into public.clt_custom_list_members(list_id,user_id,added_by) values(l.id,friend,me) on conflict do nothing;
  if found then
   select p.nome into who from public.perfis_publicos_clt p where p.id=me;
   insert into public.notificacoes(destinatario_id,actor_id,tipo,mensagem,referencia_id)
   values(friend,me,'social_list',coalesce(who,'Um amigo')||' convidou você para montar a lista "'||l.nome||'".',l.id);
  end if;
  return '[{"ok":true}]'::jsonb;
 elsif p_action='remove_member' then
  friend:=(p_data->>'user_id')::uuid;
  if l.user_id<>me and friend is distinct from me then raise exception 'Só o dono da lista pode remover colaboradores.'; end if;
  delete from public.clt_custom_list_members where list_id=l.id and user_id=friend;
  return '[{"ok":true}]'::jsonb;
 end if;
 raise exception 'Ação inválida.';
end $$;
revoke all on function public.clt_list_collab(text,jsonb) from public, anon;
grant execute on function public.clt_list_collab(text,jsonb) to authenticated;
