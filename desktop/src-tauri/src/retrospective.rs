use super::*;
/// Salva o cartão da Retrospectiva (PNG gerado no app) na pasta Downloads e abre a pasta.
#[derive(serde::Deserialize)]
pub struct RetrospectiveImage { year: u32, base64: String }
#[tauri::command]
pub fn save_retrospective_image(app: AppHandle, input: RetrospectiveImage) -> Result<Value, String> {
    if !(2000..=2200).contains(&input.year) || input.base64.len() > 32_000_000 { return Err("Imagem inválida.".into()); }
    let bytes = base64::engine::general_purpose::STANDARD.decode(input.base64.as_bytes()).map_err(|_| "Imagem inválida.".to_string())?;
    if !bytes.starts_with(&[137, 80, 78, 71, 13, 10, 26, 10]) { return Err("Imagem inválida.".into()); }
    let downloads = app.path().download_dir().map_err(|_| "Pasta Downloads indisponível.")?;
    std::fs::create_dir_all(&downloads).map_err(|_| "Pasta Downloads indisponível.")?;
    let name = format!("BatCaverna-Retrospectiva-{}-{}.png", input.year, chrono::Local::now().format("%Y%m%d-%H%M%S"));
    std::fs::write(downloads.join(&name), &bytes).map_err(|_| "Não foi possível salvar a imagem.".to_string())?;
    let _ = open::that(&downloads);
    Ok(json!({"name": name}))
}

/// Capítulo social da Retrospectiva (clt_retrospective_social): reações, clubes, desafios e parceiro do ano.
#[tauri::command]
pub async fn retrospective_social(state: tauri::State<'_, AppState>, year: u32) -> Result<Value, String> {
    if !(2000..=2100).contains(&year) { return Err("Ano inválido.".into()); }
    let session = current(&state).await?;
    rpc(&state.client, "clt_retrospective_social", json!({"p_year": year}), &session.access_token).await
}
