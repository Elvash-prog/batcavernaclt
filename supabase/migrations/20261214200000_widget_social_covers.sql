-- Widget "Amigos": inclui a capa de cada jogo para mostrar os jogos lado a lado.
create or replace function public.clt_widget_social()
returns jsonb
language plpgsql
set search_path to ''
as $$
declare
  me uuid := (select auth.uid());
  clubs jsonb;
  feed jsonb;
begin
  if me is null then return null; end if;
  clubs := public.clt_clubs('mine', '{}'::jsonb);
  feed := public.clt_game_feed('list', '{}'::jsonb);
  return jsonb_build_object(
    'now_playing', (
      select jsonb_build_object('id', i.id, 'nome', i.nome, 'capa', i.capa, 'capa_adulta', i.capa_adulta,
        'steam_appid', i.steam_appid, 'status', i.status, 'horas', i.horas, 'plataforma', i.plataforma,
        'last_played', x.played)
      from (
        select s.item_id, max(s.updated_at) as played, 0 as rank
          from public.clt_pc_play_sessions s
         where s.user_id = me and s.updated_at > now() - interval '14 days'
         group by s.item_id
        union all
        select i2.id, i2.updated_at, 1
          from public.itens i2
         where i2.user_id = me and i2.categoria = 'jogos' and i2.status ~* '(jogando|progresso|andamento)'
      ) x
      join public.itens i on i.id = x.item_id and i.user_id = me and i.categoria = 'jogos'
      order by x.rank, x.played desc nulls last
      limit 1),
    'club', (
      select c from jsonb_array_elements(clubs) c
       order by (c->>'open')::boolean desc, c->>'nome' limit 1),
    'clubs', jsonb_array_length(clubs),
    'friends', coalesce((
      select jsonb_agg(jsonb_build_object('author', e->'author'->>'nome', 'title', e->'title'->>'nome',
               'capa', e->'title'->>'capa', 'capa_adulta', coalesce((e->'title'->>'capa_adulta')::boolean, false),
               'steam_appid', e->'title'->>'steam_appid',
               'status', e->>'status', 'meta', e->'meta', 'created_at', e->>'created_at') order by ord)
        from jsonb_array_elements(feed) with ordinality as f(e, ord)
       where e->>'user_id' <> me::text and ord <= 20
       ), '[]'::jsonb)
  );
end;
$$;

revoke all on function public.clt_widget_social() from public, anon;
grant execute on function public.clt_widget_social() to authenticated;
