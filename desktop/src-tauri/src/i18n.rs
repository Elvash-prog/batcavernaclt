// Idioma dos textos nativos (notificações do Windows e menu da bandeja).
// Usa o mesmo dicionário do PC e do Android (i18n/i18n-en.json na raiz): frase exata ou padrão com {}.
use std::collections::HashMap;
use std::sync::atomic::{AtomicBool, Ordering};
use std::sync::OnceLock;
use tauri::Manager;

static ENGLISH: AtomicBool = AtomicBool::new(false);
struct Pattern { parts: Vec<String>, slots: Vec<String>, out: Vec<String> }
struct Table { exact: HashMap<String, String>, patterns: Vec<Pattern> }
static TABLE: OnceLock<Table> = OnceLock::new();

fn split(text: &str) -> (Vec<String>, Vec<String>) {
    // "Abrir {} em {x}" -> partes ["Abrir ", " em ", ""] e espaços ["{}", "{x}"].
    let (mut parts, mut slots, mut rest) = (Vec::new(), Vec::new(), text);
    while let Some(start) = rest.find('{') {
        let Some(len) = rest[start..].find('}') else { break };
        parts.push(rest[..start].to_string());
        slots.push(rest[start..start + len + 1].to_string());
        rest = &rest[start + len + 1..];
    }
    parts.push(rest.to_string());
    (parts, slots)
}
fn table() -> &'static Table {
    TABLE.get_or_init(|| {
        let raw: HashMap<String, String> = serde_json::from_str(include_str!("../../../i18n/i18n-en.json")).unwrap_or_default();
        let (mut exact, mut patterns) = (HashMap::new(), Vec::new());
        for (pt, en) in raw {
            if !pt.contains('{') { exact.insert(pt, en); continue; }
            let (parts, slots) = split(&pt);
            let letters = parts.concat().chars().filter(|c| c.is_alphabetic()).count();
            if letters < 3 || slots.is_empty() { continue; }
            let (out_parts, out_slots) = split(&en);
            let mut out = Vec::new();
            for (i, part) in out_parts.into_iter().enumerate() { out.push(part); if let Some(s) = out_slots.get(i) { out.push(s.clone()); } }
            patterns.push(Pattern { parts, slots, out });
        }
        patterns.sort_by_key(|p| std::cmp::Reverse(p.parts.concat().len()));
        Table { exact, patterns }
    })
}
fn capture(p: &Pattern, text: &str) -> Option<Vec<String>> {
    let mut rest = text.strip_prefix(p.parts[0].as_str())?;
    let mut values = Vec::new();
    for (i, part) in p.parts.iter().enumerate().skip(1) {
        let last = i == p.parts.len() - 1;
        let at = if last { if part.is_empty() { Some(rest.len()) } else { rest.strip_suffix(part.as_str()).map(|r| r.len()) } } else if part.is_empty() { None } else { rest.find(part.as_str()) };
        let at = at?;
        if at == 0 { return None; }
        values.push(rest[..at].to_string());
        rest = &rest[at + part.len()..];
    }
    if rest.is_empty() { Some(values) } else { None }
}
pub fn translate(text: &str) -> String {
    let table = table();
    let body = text.trim();
    if let Some(hit) = table.exact.get(body) { return hit.clone(); }
    for p in &table.patterns {
        let Some(values) = capture(p, body) else { continue };
        let mut plain = values.iter().enumerate().filter(|(i, _)| p.slots[*i] == "{}").map(|(_, v)| v.clone());
        let named: HashMap<&str, &String> = p.slots.iter().zip(values.iter()).filter(|(s, _)| s.as_str() != "{}").map(|(s, v)| (s.as_str(), v)).collect();
        return p.out.iter().map(|part| {
            if part == "{}" { let v = plain.next().unwrap_or_default(); table.exact.get(v.as_str()).cloned().unwrap_or(v) }
            else if part.starts_with('{') && part.ends_with('}') { named.get(part.as_str()).map(|v| v.to_string()).unwrap_or_else(|| part.clone()) }
            else { part.clone() }
        }).collect();
    }
    text.to_string()
}
/// Texto no idioma escolhido: em português, devolve como está.
pub fn t(text: &str) -> String { if ENGLISH.load(Ordering::Relaxed) { translate(text) } else { text.to_string() } }

fn language_file(app: &tauri::AppHandle) -> Option<std::path::PathBuf> { app.path().app_config_dir().ok().map(|d| d.join("language.txt")) }
pub fn initialize(app: &tauri::AppHandle) {
    if let Some(path) = language_file(app) { ENGLISH.store(std::fs::read_to_string(path).map(|v| v.trim() == "en").unwrap_or(false), Ordering::Relaxed); }
}
/// Rótulos do menu da bandeja: (item, português, inglês). "Sair" aqui é fechar o app, não sair da conta.
pub struct TrayLabels(pub Vec<(tauri::menu::MenuItem<tauri::Wry>, &'static str, &'static str)>);
pub fn pick(pt: &'static str, en: &'static str) -> &'static str { if ENGLISH.load(Ordering::Relaxed) { en } else { pt } }
#[tauri::command]
pub fn set_language(lang: String, app: tauri::AppHandle) {
    let english = lang == "en";
    ENGLISH.store(english, Ordering::Relaxed);
    if let Some(path) = language_file(&app) { let _ = path.parent().map(std::fs::create_dir_all); let _ = std::fs::write(path, if english { "en" } else { "pt" }); }
    if let Some(labels) = app.try_state::<TrayLabels>() { for (item, pt, en) in &labels.0 { let _ = item.set_text(if english { *en } else { *pt }); } }
}

#[cfg(test)]
mod tests {
    use super::translate;
    #[test] fn exact_and_patterns_use_the_shared_dictionary() {
        assert_eq!(translate("Ocultar na bandeja"), "Hide in the tray");
        assert_eq!(translate("Elvash convidou você para o clube “Jogos Da MD”"), "Elvash invited you to the club “Jogos Da MD”");
        assert_eq!(translate("Texto que não existe"), "Texto que não existe");
    }
}
