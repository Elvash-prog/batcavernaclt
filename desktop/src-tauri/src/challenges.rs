use super::*;
/// Desafios entre amigos (clt_challenges) e a coleção de um amigo para a Retrospectiva dele.

fn valid_uuid(value: &str) -> bool { value.len() == 36 && value.chars().all(|c| c.is_ascii_hexdigit() || c == '-') }

#[tauri::command]
pub async fn challenges(state: tauri::State<'_, AppState>) -> Result<Value, String> {
    let session = current(&state).await?;
    rpc(&state.client, "clt_my_challenges", json!({}), &session.access_token).await
}

#[derive(serde::Deserialize)]
pub struct NewChallenge { friend: String, kind: String, target: i64, days: i64 }
#[tauri::command]
pub async fn create_challenge(input: NewChallenge, state: tauri::State<'_, AppState>) -> Result<Value, String> {
    if !valid_uuid(&input.friend) { return Err("Amigo inválido.".into()); }
    let max = match input.kind.as_str() { "finish" | "platinum" => 100, "hours" => 500, _ => return Err("Tipo de desafio inválido.".into()) };
    if input.target < 1 || input.target > max || ![7, 14, 30, 90].contains(&input.days) { return Err("Desafio inválido.".into()); }
    let session = current(&state).await?;
    rpc(&state.client, "clt_create_challenge", json!({"p_friend": input.friend, "p_kind": input.kind, "p_target": input.target, "p_days": input.days}), &session.access_token).await
}

#[tauri::command]
pub async fn respond_challenge(id: String, accept: bool, state: tauri::State<'_, AppState>) -> Result<Value, String> {
    if !valid_uuid(&id) { return Err("Desafio inválido.".into()); }
    let session = current(&state).await?;
    rpc(&state.client, "clt_respond_challenge", json!({"p_id": id, "p_accept": accept}), &session.access_token).await
}

#[tauri::command]
pub async fn cancel_challenge(id: String, state: tauri::State<'_, AppState>) -> Result<Value, String> {
    if !valid_uuid(&id) { return Err("Desafio inválido.".into()); }
    let session = current(&state).await?;
    rpc(&state.client, "clt_cancel_challenge", json!({"p_id": id}), &session.access_token).await
}

/// Coleção do amigo com os campos que a Retrospectiva usa (a leitura respeita a amizade no banco).
#[tauri::command]
pub async fn friend_retrospective(friend: String, state: tauri::State<'_, AppState>) -> Result<Value, String> {
    if !valid_uuid(&friend) { return Err("Amigo inválido.".into()); }
    let session = current(&state).await?;
    let mut items: Vec<Value> = Vec::new();
    let mut offset = 0;
    loop {
        let page = get(&state.client, &format!("/rest/v1/itens?select=id,nome,categoria,tipo,status,nota,horas,data,inicio,generos,plataforma,capa,capa_adulta,steam_appid,created_at,updated_at&user_id=eq.{friend}&order=id.asc&limit=500&offset={offset}"), &session.access_token).await?;
        let rows = page.as_array().cloned().unwrap_or_default();
        let len = rows.len();
        items.extend(rows);
        if len < 500 || offset >= 20_000 { break; }
        offset += 500;
    }
    Ok(Value::Array(items))
}

#[cfg(test)]
mod tests {
    #[test]
    fn uuid_check() {
        assert!(super::valid_uuid("2d3268d1-4993-46d6-abba-340a2ffdd0fa"));
        assert!(!super::valid_uuid("2d3268d1-4993-46d6-abba-340a2ffdd0f&"));
        assert!(!super::valid_uuid("1"));
    }
}
