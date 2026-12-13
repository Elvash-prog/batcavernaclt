-- Restauração de backup: adiciona só os títulos que faltam (mesma categoria, tipo e nome),
-- nunca sobrescreve nem apaga. Durante a importação não há XP nem eventos no feed.
drop trigger if exists clt_track_item_xp on public.itens;
create trigger clt_track_item_xp after insert or update of status, nota, horas on public.itens
  for each row when (coalesce(current_setting('clt.importing', true), '') <> '1')
  execute function clt_private.track_item_xp();
drop trigger if exists trg_clt_atividade_item on public.itens;
create trigger trg_clt_atividade_item after insert or update of status, nome, categoria on public.itens
  for each row when (coalesce(current_setting('clt.importing', true), '') <> '1')
  execute function public.registrar_atividade_item();

create or replace function public.clt_import_items(p_items jsonb)
returns jsonb language plpgsql security definer set search_path = '' as $$
declare uid uuid := (select auth.uid()); added int := 0; skipped int := 0; failed int := 0; r jsonb; cat text; nm text; kind text;
begin
  if uid is null then raise exception 'not authenticated'; end if;
  if p_items is null or jsonb_typeof(p_items) <> 'array' or jsonb_array_length(p_items) > 5000 then raise exception 'Backup inválido.'; end if;
  perform set_config('clt.importing', '1', true);
  for r in select value from jsonb_array_elements(p_items) loop
    if jsonb_typeof(r) <> 'object' then failed := failed + 1; continue; end if;
    cat := r->>'categoria'; nm := btrim(coalesce(r->>'nome', '')); kind := coalesce(r->>'tipo', '');
    if cat is null or cat not in ('jogos', 'filmes') or nm = '' or length(nm) > 300 then failed := failed + 1; continue; end if;
    if exists (select 1 from public.itens i where i.user_id = uid and i.categoria = cat and coalesce(i.tipo, '') = kind and lower(btrim(i.nome)) = lower(nm)) then
      skipped := skipped + 1; continue;
    end if;
    begin
      insert into public.itens(user_id, categoria, nome, plataforma, status, nota, data, inicio, horas, loja, ano, prioridade, tempo_est,
        conquistas, preco, review, capa, tipo, onde, duracao, generos, steam_appid, capa_adulta)
      values (uid, cat, nm, left(r->>'plataforma', 200), left(r->>'status', 100), left(r->>'nota', 100),
        nullif(r->>'data', '')::date, nullif(r->>'inicio', '')::date, nullif(replace(r->>'horas', ',', '.'), '')::numeric, left(r->>'loja', 200),
        nullif(r->>'ano', '')::int, left(r->>'prioridade', 100), nullif(replace(r->>'tempo_est', ',', '.'), '')::numeric, nullif(replace(r->>'conquistas', ',', '.'), '')::numeric,
        nullif(replace(r->>'preco', ',', '.'), '')::numeric, left(r->>'review', 20000), left(r->>'capa', 2000), nullif(kind, ''), left(r->>'onde', 200),
        left(r->>'duracao', 100),
        coalesce((select array_agg(left(g, 80)) from jsonb_array_elements_text(case when jsonb_typeof(r->'generos') = 'array' then r->'generos' else '[]'::jsonb end) g), '{}'),
        nullif(r->>'steam_appid', '')::bigint, coalesce(nullif(r->>'capa_adulta', '')::boolean, false));
      added := added + 1;
    exception when others then failed := failed + 1;
    end;
  end loop;
  perform set_config('clt.importing', '', true);
  return jsonb_build_object('added', added, 'skipped', skipped, 'failed', failed);
end $$;
revoke all on function public.clt_import_items(jsonb) from public, anon;
grant execute on function public.clt_import_items(jsonb) to authenticated;
