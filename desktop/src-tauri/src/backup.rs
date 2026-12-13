use super::*;
/// Backup da coleção: lê todos os títulos (com nota pessoal e preço), salva arquivos em Downloads
/// e restaura adicionando só o que falta (clt_import_items).
const COLUMNS: &str = "id,categoria,nome,plataforma,status,nota,data,inicio,horas,loja,ano,prioridade,tempo_est,conquistas,capa,tipo,onde,duracao,generos,steam_appid,capa_adulta,created_at,updated_at";

#[tauri::command]
pub async fn export_library(state: tauri::State<'_, AppState>) -> Result<Value, String> {
    let session = current(&state).await?;
    let mut items: Vec<Value> = Vec::new();
    let mut offset = 0;
    loop {
        let page = get(&state.client, &format!("/rest/v1/itens?select={COLUMNS}&user_id=eq.{}&order=id.asc&limit=500&offset={offset}", session.user.id), &session.access_token).await?;
        let rows = page.as_array().cloned().unwrap_or_default();
        let len = rows.len();
        items.extend(rows);
        if len < 500 || offset > 50_000 { break; }
        offset += 500;
    }
    let private = rpc(&state.client, "meus_privados", json!({}), &session.access_token).await.unwrap_or(Value::Array(vec![]));
    let mut extra = std::collections::HashMap::new();
    for row in private.as_array().into_iter().flatten() { if let Some(id) = row["id"].as_i64() { extra.insert(id, row.clone()); } }
    for item in items.iter_mut() {
        if let (Some(id), Some(obj)) = (item["id"].as_i64(), item.as_object_mut()) {
            let p = extra.get(&id);
            obj.insert("review".into(), p.map(|r| r["review"].clone()).unwrap_or(Value::Null));
            obj.insert("preco".into(), p.map(|r| r["preco"].clone()).unwrap_or(Value::Null));
        }
    }
    Ok(json!({"items": items}))
}

#[derive(serde::Deserialize)]
pub struct ExportFile { kind: String, content: String }
#[tauri::command]
pub fn save_export(app: AppHandle, input: ExportFile) -> Result<Value, String> {
    let ext = match input.kind.as_str() { "csv" => "csv", "json" => "json", _ => return Err("Formato inválido.".into()) };
    if input.content.len() > 64_000_000 { return Err("Arquivo grande demais.".into()); }
    let downloads = app.path().download_dir().map_err(|_| "Pasta Downloads indisponível.")?;
    std::fs::create_dir_all(&downloads).map_err(|_| "Pasta Downloads indisponível.")?;
    let name = format!("BatCaverna-Colecao-{}.{ext}", chrono::Local::now().format("%Y%m%d-%H%M%S"));
    let mut bytes = Vec::with_capacity(input.content.len() + 3);
    if ext == "csv" { bytes.extend_from_slice(&[0xEF, 0xBB, 0xBF]); }
    bytes.extend_from_slice(input.content.as_bytes());
    std::fs::write(downloads.join(&name), &bytes).map_err(|_| "Não foi possível salvar o arquivo.".to_string())?;
    let _ = open::that(&downloads);
    Ok(json!({"name": name}))
}

#[tauri::command]
pub async fn import_items(items: Value, state: tauri::State<'_, AppState>) -> Result<Value, String> {
    let list = items.as_array().ok_or("Backup inválido.")?;
    if list.is_empty() || list.len() > 1000 { return Err("Envie de 1 a 1000 títulos por vez.".into()); }
    if items.to_string().len() > 16_000_000 { return Err("Backup grande demais.".into()); }
    let session = current(&state).await?;
    rpc(&state.client, "clt_import_items", json!({"p_items": items}), &session.access_token).await
}
