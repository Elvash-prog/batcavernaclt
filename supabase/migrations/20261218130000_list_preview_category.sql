-- List previews also carry the title's category and Steam App ID, so the apps can
-- find another cover when the saved one is gone (old Steam addresses).
do $migration$
declare fn text;
begin
 fn:=pg_get_functiondef('public.clt_features(text,jsonb)'::regprocedure);
 if position($old$jsonb_build_object('nome',preview.titulo->>'nome','capa',preview.titulo->>'capa',$old$ in fn)=0 then raise exception 'Unexpected list preview projection';end if;
 fn:=replace(fn,$old$jsonb_build_object('nome',preview.titulo->>'nome','capa',preview.titulo->>'capa',$old$,$new$jsonb_build_object('nome',preview.titulo->>'nome','categoria',preview.titulo->>'categoria','tipo',preview.titulo->>'tipo','steam_appid',(select g.steam_appid from public.itens g where g.id=case when preview.item_id ~ '^[0-9]{1,18}$' then preview.item_id::bigint end),'capa',preview.titulo->>'capa',$new$);
 execute fn;
end $migration$;
