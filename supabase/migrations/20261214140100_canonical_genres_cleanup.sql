-- Cópia dos valores antigos antes da limpeza (somente o dono do banco acessa).
create table if not exists clt_private.genres_backup_20261214 as
 select id, generos from public.itens where generos is not null;
alter table public.itens disable trigger itens_updated;
update public.itens set generos=public.clt_normalize_genres(generos)
 where generos is not null and generos is distinct from public.clt_normalize_genres(generos);
alter table public.itens enable trigger itens_updated;

