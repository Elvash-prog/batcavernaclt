-- Central de denúncias: só quem está em clt_launcher_admins lê as denúncias,
-- muda o status e remove o conteúdo denunciado.
create or replace function public.clt_reports_admin(p_action text, p_data jsonb default '{}'::jsonb)
returns jsonb language plpgsql security definer set search_path='' as $$
declare me uuid:=auth.uid(); r public.clt_reports; filter text; rows jsonb; removed int:=0;
begin
 if me is null then raise exception 'Entre na sua conta.' using errcode='42501'; end if;
 if p_action='is_admin' then
  return jsonb_build_array(jsonb_build_object('admin',exists(select 1 from public.clt_launcher_admins a where a.user_id=me)));
 end if;
 if not exists(select 1 from public.clt_launcher_admins a where a.user_id=me) then
  raise exception 'Só a equipe da BatCaverna acessa as denúncias.' using errcode='42501';
 end if;
 p_data:=coalesce(p_data,'{}'::jsonb);
 if p_action='list' then
  filter:=coalesce(p_data->>'status','aberta');
  if filter not in ('aberta','analisada','descartada','todas') then raise exception 'Filtro inválido.'; end if;
  select coalesce(jsonb_agg(x order by x->>'created_at' desc),'[]'::jsonb) into rows from (
   select jsonb_build_object('id',c.id,'kind',c.kind,'target_id',c.target_id,'reason',c.reason,'details',c.details,'snapshot',c.snapshot,
    'status',c.status,'created_at',c.created_at,'reported_user_id',c.reported_user_id,
    'reporter_name',coalesce(pr.nome,'Alguém'),'reported_name',coalesce(pu.nome,'Usuário removido'),
    'reported_avatar',pu.avatar_url,
    'against_user',(select count(*) from public.clt_reports o where o.reported_user_id=c.reported_user_id),
    'same_target',(select count(*) from public.clt_reports o where o.kind=c.kind and o.target_id=c.target_id)) x
   from public.clt_reports c
   left join public.perfis_publicos_clt pr on pr.id=c.reporter_id
   left join public.perfis_publicos_clt pu on pu.id=c.reported_user_id
   where filter='todas' or c.status=filter
   order by c.created_at desc limit 200) q;
  return rows;
 end if;
 begin
  select * into r from public.clt_reports where id=(p_data->>'id')::bigint;
 exception when invalid_text_representation or numeric_value_out_of_range then r:=null; end;
 if r.id is null then raise exception 'Denúncia não encontrada.'; end if;
 if p_action='set_status' then
  if coalesce(p_data->>'status','') not in ('aberta','analisada','descartada') then raise exception 'Status inválido.'; end if;
  -- Todas as denúncias do mesmo conteúdo andam juntas.
  update public.clt_reports set status=p_data->>'status' where kind=r.kind and target_id=r.target_id;
  return jsonb_build_array(jsonb_build_object('ok',true));
 end if;
 if p_action='remove_content' then
  if r.kind='user' then raise exception 'Perfis não são apagados por aqui.'; end if;
  begin
   if r.kind='post' then delete from public.clt_posts where id=r.target_id::bigint;
   elsif r.kind='comment' then delete from public.clt_post_comments where id=r.target_id::bigint;
   elsif r.kind='message' then delete from public.clt_chat_messages where id=r.target_id::uuid;
   elsif r.kind='group_message' then delete from public.clt_chat_group_messages where id=r.target_id::uuid;
   elsif r.kind='feed' then delete from public.clt_activity_events where id=r.target_id::bigint;
   end if;
   get diagnostics removed=row_count;
  exception when invalid_text_representation or numeric_value_out_of_range then removed:=0; end;
  update public.clt_reports set status='analisada' where kind=r.kind and target_id=r.target_id;
  if removed>0 and r.reported_user_id is not null then
   insert into public.notificacoes(destinatario_id,actor_id,tipo,mensagem)
   values(r.reported_user_id,null,'sistema_moderacao','Um conteúdo seu foi removido pela equipe da BatCaverna por violar as regras da comunidade.');
  end if;
  return jsonb_build_array(jsonb_build_object('ok',true,'removed',removed>0));
 end if;
 raise exception 'Ação inválida.';
end $$;
revoke all on function public.clt_reports_admin(text,jsonb) from public, anon;
grant execute on function public.clt_reports_admin(text,jsonb) to authenticated;
