// Widget da área de trabalho: janelinha opcional, sempre visível, com o jogo atual e a meta do ano.
// É uma página local (widget.html) que usa os mesmos comandos do programa; ligar/desligar fica nas
// Configurações (Neste PC).
use serde_json::{json, Value};
use tauri::{AppHandle, Manager, PhysicalPosition, WebviewUrl, WebviewWindowBuilder};

pub const LABEL: &str = "widget";
const WIDTH: f64 = 320.0;
const HEIGHT: f64 = 188.0;

fn open(app: &AppHandle) -> Result<(), String> {
    if let Some(window) = app.get_webview_window(LABEL) { let _ = window.show(); return Ok(()); }
    let window = WebviewWindowBuilder::new(app, LABEL, WebviewUrl::App("widget.html".into()))
        .title("BatCaverna · Widget")
        .inner_size(WIDTH, HEIGHT).resizable(false).maximizable(false).minimizable(false)
        .decorations(false).always_on_top(true).skip_taskbar(true).focused(false).visible(false)
        .devtools(cfg!(debug_assertions))
        .initialization_script(include_str!("../../src/webview-policy.js"))
        .on_navigation(super::local_url)
        .build().map_err(|_| "Não foi possível abrir o widget.".to_string())?;
    // Canto superior direito do monitor principal, com margem.
    if let Ok(Some(monitor)) = window.primary_monitor() {
        let scale = monitor.scale_factor(); let size = monitor.size(); let origin = monitor.position();
        let margin = (24.0 * scale) as i32; let width = (WIDTH * scale) as i32;
        let _ = window.set_position(PhysicalPosition::new(origin.x + size.width as i32 - width - margin, origin.y + margin + (40.0 * scale) as i32));
    }
    let _ = window.show();
    Ok(())
}
pub fn close(app: &AppHandle) { if let Some(window) = app.get_webview_window(LABEL) { let _ = window.close(); } }

/// "open", "close", "main" (traz a janela principal) ou "status".
#[tauri::command]
pub async fn desktop_widget(action: String, app: AppHandle) -> Result<Value, String> {
    match action.as_str() {
        "open" => open(&app)?,
        "close" => close(&app),
        "main" => crate::desktop_runtime::show_main(&app),
        "status" => {}
        _ => return Err("Ação inválida.".into()),
    }
    Ok(json!({"open": app.get_webview_window(LABEL).is_some()}))
}
