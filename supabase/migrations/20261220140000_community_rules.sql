-- Regras da comunidade: cada conta aceita a versão atual antes de usar Social, comentários e conversas.
create table if not exists public.clt_rules_acceptance (
 user_id uuid primary key references auth.users(id) on delete cascade,
 version int not null,
 accepted_at timestamptz not null default now()
);
alter table public.clt_rules_acceptance enable row level security;
revoke all on public.clt_rules_acceptance from public, anon, authenticated;

-- status: [{"version":1,"accepted":true|false}]  accept: grava a versão atual.
create or replace function public.clt_rules(p_action text default 'status')
returns jsonb language plpgsql security definer set search_path='' as $$
declare me uuid:=auth.uid(); current_version constant int:=1; accepted_version int;
begin
 if me is null then raise exception 'Entre na sua conta.' using errcode='42501'; end if;
 if p_action='accept' then
  insert into public.clt_rules_acceptance(user_id,version,accepted_at) values(me,current_version,now())
  on conflict (user_id) do update set version=excluded.version, accepted_at=excluded.accepted_at;
 elsif coalesce(p_action,'status')<>'status' then raise exception 'Ação inválida.'; end if;
 select a.version into accepted_version from public.clt_rules_acceptance a where a.user_id=me;
 return jsonb_build_array(jsonb_build_object('version',current_version,'accepted',coalesce(accepted_version,0)>=current_version));
end $$;
revoke all on function public.clt_rules(text) from public, anon;
grant execute on function public.clt_rules(text) to authenticated;
