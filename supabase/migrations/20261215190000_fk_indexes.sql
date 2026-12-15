-- Índices para chaves estrangeiras sem cobertura (apontadas pelo linter de desempenho).
create index if not exists clt_club_rounds_suggestion_id_idx on public.clt_club_rounds (suggestion_id);
create index if not exists clt_club_suggestions_user_id_idx on public.clt_club_suggestions (user_id);
create index if not exists clt_club_votes_user_id_idx on public.clt_club_votes (user_id);
create index if not exists clt_custom_list_items_added_by_idx on public.clt_custom_list_items (added_by);
create index if not exists clt_custom_list_members_added_by_idx on public.clt_custom_list_members (added_by);
create index if not exists clt_launcher_settings_updated_by_idx on public.clt_launcher_settings (updated_by);
