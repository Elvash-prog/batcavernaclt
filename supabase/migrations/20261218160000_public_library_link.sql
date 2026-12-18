-- Página pública da biblioteca: desligada por padrão. Quem liga recebe um link com um código
-- aleatório (não dá para adivinhar nem listar). Trocar o código invalida o link anterior;
-- desligar apaga o código. O código fica num esquema privado, fora da API.
create table if not exists clt_private.public_library_links (
  user_id uuid primary key references auth.users(id) on delete cascade,
  token text not null unique check (token ~ '^[0-9a-f]{32}$'),
  created_at timestamptz not null default now()
);
alter table clt_private.public_library_links enable row level security;
revoke all on clt_private.public_library_links from public, anon, authenticated;

-- Código atual do usuário (null = página desligada).
create or replace function public.clt_public_library_link()
returns text
language sql
stable
security definer
set search_path = ''
as $$
  select l.token from clt_private.public_library_links l where l.user_id = auth.uid();
$$;
revoke all on function public.clt_public_library_link() from public, anon;
grant execute on function public.clt_public_library_link() to authenticated;

-- Liga (gera código se não houver), troca o código (p_rotate) ou desliga (p_enabled = false).
create or replace function public.clt_set_public_library(p_enabled boolean, p_rotate boolean default false)
returns text
language plpgsql
security definer
set search_path = ''
as $$
declare u uuid := auth.uid(); t text;
begin
  if u is null then raise exception 'Entre na sua conta.' using errcode = '28000'; end if;
  if not coalesce(p_enabled, false) then
    delete from clt_private.public_library_links where user_id = u;
    return null;
  end if;
  t := replace(gen_random_uuid()::text, '-', '');
  insert into clt_private.public_library_links(user_id, token) values (u, t)
  on conflict (user_id) do update set token = case when p_rotate then excluded.token else clt_private.public_library_links.token end,
    created_at = case when p_rotate then now() else clt_private.public_library_links.created_at end;
  select l.token into t from clt_private.public_library_links l where l.user_id = u;
  return t;
end;
$$;
revoke all on function public.clt_set_public_library(boolean, boolean) from public, anon;
grant execute on function public.clt_set_public_library(boolean, boolean) to authenticated;

-- Leitura pública pelo código: só campos de vitrine (sem comentário, preço, loja, datas ou ids),
-- capas adultas omitidas, no máximo 3000 títulos.
create or replace function public.clt_public_library(p_token text)
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare u uuid; result jsonb;
begin
  if p_token is null or p_token !~ '^[0-9a-f]{32}$' then return null; end if;
  select l.user_id into u from clt_private.public_library_links l where l.token = p_token;
  if u is null then return null; end if;
  select jsonb_build_object(
    'nome', coalesce(nullif(btrim(p.nome), ''), 'Coleção'),
    'itens', coalesce((
      select jsonb_agg(jsonb_build_object(
        'nome', i.nome, 'categoria', i.categoria, 'tipo', i.tipo, 'status', i.status, 'nota', i.nota,
        'plataforma', i.plataforma, 'ano', i.ano,
        'horas', case when i.categoria = 'jogos' then i.horas end,
        'generos', i.generos,
        'capa', case when coalesce(i.capa_adulta, false) then null else i.capa end
      ) order by i.updated_at desc nulls last, i.id desc)
      from (select * from public.itens x where x.user_id = u order by x.updated_at desc nulls last, x.id desc limit 3000) i
    ), '[]'::jsonb)
  ) into result
  from public.perfis p where p.id = u;
  return result;
end;
$$;
revoke all on function public.clt_public_library(text) from public;
grant execute on function public.clt_public_library(text) to anon, authenticated;
