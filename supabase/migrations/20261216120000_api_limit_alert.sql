-- Alerta de consumo: quando uma conta passa de 70% do limite diário de buscas (bright-api/native-api)
-- e quando é bloqueada, os admins (clt_launcher_admins) recebem um aviso, uma vez por dia em cada caso.
create or replace function public.clt_bright_api_limit(p_user_id uuid, p_cost integer)
 returns boolean language plpgsql security definer set search_path to 'pg_catalog', 'pg_temp' as $function$
declare
  v_period text; v_start timestamptz; v_requests integer; v_credits integer; v_allowed boolean := true;
  v_day_credits integer := 0; v_warn constant integer := 8400; v_max constant integer := 12000; v_name text;
begin
  if auth.role() is distinct from 'service_role' then
    raise exception 'Access denied' using errcode = '42501';
  end if;
  if p_user_id is null or p_cost is null or p_cost < 1 or p_cost > 160 then
    raise exception 'Invalid request' using errcode = '22023';
  end if;
  perform pg_advisory_xact_lock(hashtextextended(p_user_id::text, 1393));
  foreach v_period in array array['minute','day'] loop
    v_start := date_trunc(v_period, statement_timestamp(), 'UTC');
    insert into clt_private.bright_api_limits as limits (user_id, period, window_start, requests, credits)
    values (p_user_id, v_period, v_start, 1, p_cost)
    on conflict (user_id, period) do update set
      window_start = excluded.window_start,
      requests = case when limits.window_start = excluded.window_start then least(limits.requests + 1, 1000000) else 1 end,
      credits = case when limits.window_start = excluded.window_start then least(limits.credits + p_cost, 1000000) else p_cost end
    returning requests, credits into v_requests, v_credits;
    if (v_period = 'minute' and (v_requests > 120 or v_credits > 600))
       or (v_period = 'day' and (v_requests > 6000 or v_credits > v_max)) then
      v_allowed := false;
    end if;
    if v_period = 'day' then v_day_credits := v_credits; end if;
  end loop;
  -- Cruzou 70% ou o limite nesta chamada: avisa os admins.
  if (v_day_credits >= v_warn and v_day_credits - p_cost < v_warn) or (v_day_credits > v_max and v_day_credits - p_cost <= v_max) then
    select coalesce(nullif(nome,''), slug, 'Uma conta') into v_name from public.perfis where id = p_user_id;
    insert into public.notificacoes(destinatario_id, actor_id, tipo, mensagem)
    select a.user_id, p_user_id, 'sistema_limite',
      case when v_day_credits > v_max
        then '⛔ '||coalesce(v_name,'Uma conta')||' atingiu o limite diário de buscas e está bloqueada até 21h (Brasília).'
        else '⚠️ '||coalesce(v_name,'Uma conta')||' já usou 70% do limite diário de buscas ('||v_day_credits||' de '||v_max||').' end
    from public.clt_launcher_admins a;
  end if;
  return v_allowed;
end;
$function$;
revoke all on function public.clt_bright_api_limit(uuid, integer) from public, anon, authenticated;
grant execute on function public.clt_bright_api_limit(uuid, integer) to service_role;
