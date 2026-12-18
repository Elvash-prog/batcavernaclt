-- Remove a exclusão de conta antiga (sem confirmação; nenhum app chama mais)
-- e o backup temporário da limpeza de gêneros de 14/12.
drop function if exists public.excluir_minha_conta();
drop table if exists clt_private.genres_backup_20261214;
