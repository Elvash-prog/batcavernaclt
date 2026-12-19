-- Denúncias: qualquer pessoa pode denunciar um perfil, publicação, comentário, mensagem ou item do feed.
-- O servidor descobre o autor pelo próprio conteúdo (o cliente não escolhe quem é denunciado)
-- e avisa os admins (clt_launcher_admins) por notificação.
create table if not exists public.clt_reports (
 id bigint generated always as identity primary key,
 reporter_id uuid not null references auth.users(id) on delete cascade,
 reported_user_id uuid references auth.users(id) on delete set null,
 kind text not null check (kind in ('user','post','comment','message','group_message','feed')),
 target_id text not null check (char_length(target_id) between 1 and 64),
 reason text not null check (reason in ('spam','ofensivo','sexual','violencia','golpe','outro')),
 details text check (details is null or char_length(details) <= 500),
 snapshot text check (snapshot is null or char_length(snapshot) <= 1000),
 status text not null default 'aberta' check (status in ('aberta','analisada','descartada')),
 created_at timestamptz not null default now(),
 unique (reporter_id, kind, target_id)
);
create index if not exists clt_reports_reported_user_id_idx on public.clt_reports(reported_user_id);
create index if not exists clt_reports_status_created_idx on public.clt_reports(status, created_at desc);
alter table public.clt_reports enable row level security;
revoke all on public.clt_reports from public, anon, authenticated;

create or replace function public.clt_report(p_kind text, p_target text, p_reason text, p_details text default null)
returns jsonb language plpgsql security definer set search_path='' as $$
declare me uuid:=auth.uid(); owner uuid; excerpt text; label text; who text; inserted bigint; clean text;
begin
 if me is null then raise exception 'Entre na sua conta.' using errcode='42501'; end if;
 if p_kind is null or p_kind not in ('user','post','comment','message','group_message','feed') then raise exception 'Tipo de denúncia inválido.'; end if;
 if p_reason is null or p_reason not in ('spam','ofensivo','sexual','violencia','golpe','outro') then raise exception 'Escolha um motivo.'; end if;
 if p_target is null or char_length(p_target) not between 1 and 64 then raise exception 'Conteúdo indisponível.'; end if;
 clean:=nullif(btrim(coalesce(p_details,'')),'');
 if clean is not null and char_length(clean)>500 then raise exception 'Use até 500 caracteres no detalhe.'; end if;
 if (select count(*) from public.clt_reports where reporter_id=me and created_at>now()-interval '1 day')>=20 then
  raise exception 'Você já enviou muitas denúncias hoje. Tente de novo amanhã.';
 end if;
 begin
  if p_kind='user' then
   select p.id, p.nome into owner, excerpt from public.perfis_publicos_clt p where p.id=p_target::uuid;
   label:='perfil';
  elsif p_kind='post' then
   select x.user_id, x.texto into owner, excerpt from public.clt_posts x where x.id=p_target::bigint;
   label:='publicação';
  elsif p_kind='comment' then
   select x.user_id, x.texto into owner, excerpt from public.clt_post_comments x where x.id=p_target::bigint;
   label:='comentário';
  elsif p_kind='message' then
   -- Só quem participa da conversa pode denunciar a mensagem.
   select x.remetente_id, coalesce(x.texto,'[imagem]') into owner, excerpt from public.clt_chat_messages x
    where x.id=p_target::uuid and (x.remetente_id=me or x.destinatario_id=me);
   label:='mensagem';
  elsif p_kind='group_message' then
   select x.remetente_id, coalesce(x.texto,'[imagem]') into owner, excerpt from public.clt_chat_group_messages x
    where x.id=p_target::uuid and exists(select 1 from public.clt_chat_group_members m where m.group_id=x.group_id and m.user_id=me);
   label:='mensagem de grupo';
  else
   select x.user_id, coalesce(x.meta->>'comentario', x.meta->>'texto', x.nome) into owner, excerpt from public.clt_activity_events x where x.id=p_target::bigint;
   label:='publicação do feed';
  end if;
 exception when invalid_text_representation or numeric_value_out_of_range then
  raise exception 'Conteúdo indisponível.';
 end;
 if owner is null then raise exception 'Conteúdo indisponível.'; end if;
 if owner=me then raise exception 'Você não pode denunciar o próprio conteúdo.'; end if;
 insert into public.clt_reports(reporter_id,reported_user_id,kind,target_id,reason,details,snapshot)
 values(me,owner,p_kind,p_target,p_reason,clean,left(excerpt,1000))
 on conflict (reporter_id,kind,target_id) do nothing
 returning id into inserted;
 if inserted is not null then
  select coalesce(nullif(p.nome,''),'Alguém') into who from public.perfis_publicos_clt p where p.id=owner;
  insert into public.notificacoes(destinatario_id,actor_id,tipo,mensagem)
  select a.user_id, me, 'sistema_denuncia', '🚩 Denúncia de '||label||' de '||coalesce(who,'alguém')||' (motivo: '||p_reason||'). Confira em clt_reports #'||inserted||'.'
  from public.clt_launcher_admins a where a.user_id<>owner;
 end if;
 return jsonb_build_array(jsonb_build_object('ok',true));
end $$;
revoke all on function public.clt_report(text,text,text,text) from public, anon;
grant execute on function public.clt_report(text,text,text,text) to authenticated;
