//! Datas do app sem o crate chrono (sem manutenção): usa o crate time, que o Tauri já traz.
use time::{format_description::well_known::Rfc3339, macros::format_description, OffsetDateTime};

fn local_now() -> OffsetDateTime { OffsetDateTime::now_local().unwrap_or_else(|_| OffsetDateTime::now_utc()) }

/// Agora em UTC no formato RFC 3339 (ex.: 2026-12-19T18:00:00.123Z).
pub fn utc_rfc3339() -> String { OffsetDateTime::now_utc().format(&Rfc3339).unwrap_or_default() }
/// Agora no fuso do computador, em RFC 3339.
pub fn local_rfc3339() -> String { local_now().format(&Rfc3339).unwrap_or_default() }
/// Carimbo para nomes de arquivo: AAAAMMDD-HHMMSS no horário local.
pub fn local_file_stamp() -> String { local_now().format(format_description!("[year][month][day]-[hour][minute][second]")).unwrap_or_default() }
/// Data AAAA-MM-DD (UTC) de um horário Unix; None se estiver fora do intervalo.
pub fn unix_date(seconds: i64) -> Option<String> { OffsetDateTime::from_unix_timestamp(seconds).ok()?.format(format_description!("[year]-[month]-[day]")).ok() }
/// Confere se o texto é uma data RFC 3339 (aceita espaço no lugar do T, como o Postgres às vezes devolve).
pub fn is_rfc3339(value: &str) -> bool { parse_rfc3339(value).is_some() }
/// Lê uma data RFC 3339 (aceita espaço no lugar do T).
pub fn parse_rfc3339(value: &str) -> Option<OffsetDateTime> {
    let mut text = value.trim().to_string();
    if text.len() > 10 && text.is_char_boundary(10) && text.is_char_boundary(11) && text.as_bytes()[10] == b' ' { text.replace_range(10..11, "T"); }
    OffsetDateTime::parse(&text, &Rfc3339).ok()
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test] fn formats_and_parses() {
        assert!(is_rfc3339(&utc_rfc3339()));
        assert!(is_rfc3339(&local_rfc3339()));
        assert!(is_rfc3339("2026-12-19T18:00:00.123456+00:00"));
        assert!(is_rfc3339("2026-12-19 18:00:00+00:00"));
        assert!(!is_rfc3339("ontem"));
        assert!(parse_rfc3339("2026-12-19T18:00:00+00:00") > parse_rfc3339("2026-12-19T14:00:00-03:00"));
        assert_eq!(unix_date(0).as_deref(), Some("1970-01-01"));
        assert_eq!(unix_date(1_766_102_400).as_deref(), Some("2025-12-19"));
        let stamp = local_file_stamp();
        assert_eq!(stamp.len(), 15); assert_eq!(&stamp[8..9], "-");
    }
}
