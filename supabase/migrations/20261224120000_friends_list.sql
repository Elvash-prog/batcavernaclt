-- Lista de amigos em uma consulta só: apenas o que a lista mostra. O perfil completo é lido ao abrir o perfil.
-- Visibilidade igual à de perfis_publicos_clt; Steam e status só para amizade ativa, sem bloqueio.
create or replace function public.clt_friends_list()
returns table(id uuid,nome text,slug text,avatar_url text,steam_id text,status_personalizado text)
language sql stable security definer set search_path to ''
as $$
 select d.id,d.nome,d.slug,d.avatar_url,
  case when ok.active then p.steam_id end,
  case when ok.active then p.status_personalizado end
 from (select distinct a.amigo_id from public.amigos a where a.user_id=(select auth.uid())) f
 join public.clt_profile_directory d on d.id=f.amigo_id
 join public.perfis p on p.id=d.id
 cross join lateral (select clt_private.friends((select auth.uid()),d.id) as active) ok
 where clt_private.community_visible((select auth.uid()),d.id)
 order by d.nome,d.id
 limit 200
$$;
revoke all on function public.clt_friends_list() from public,anon;
grant execute on function public.clt_friends_list() to authenticated;
