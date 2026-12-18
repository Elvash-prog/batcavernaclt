-- Exclusão da própria conta pelo aplicativo (exigência da Google Play).
-- Apaga o usuário de auth.users; as tabelas ligadas à conta são removidas em cascata.
create or replace function public.clt_delete_my_account(p_confirm text)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare u uuid := auth.uid();
begin
  if u is null then raise exception 'Entre na sua conta para excluí-la.' using errcode = '28000'; end if;
  if p_confirm is distinct from 'EXCLUIR' then raise exception 'Digite EXCLUIR para confirmar.' using errcode = '22023'; end if;
  if exists (select 1 from public.clt_launcher_admins a where a.user_id = u) then
    raise exception 'Contas de administração são removidas manualmente pelo contato do projeto.' using errcode = '42501';
  end if;
  delete from public.clt_media_reviews where owner_id = u;
  update public.clt_launcher_settings set updated_by = null where updated_by = u;
  delete from auth.users where id = u;
end;
$$;
revoke all on function public.clt_delete_my_account(text) from public, anon;
grant execute on function public.clt_delete_my_account(text) to authenticated;
