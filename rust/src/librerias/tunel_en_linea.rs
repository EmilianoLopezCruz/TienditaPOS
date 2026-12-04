use std::io::{BufRead, BufReader, Write};
use std::net::ToSocketAddrs;
use std::path::{Path, PathBuf};
use std::process::{Child, Command, Stdio};
use std::sync::{Arc, Mutex, RwLock};
use std::time::{Duration, Instant};

use regex::Regex;

#[derive(Clone, Default)]
pub struct TunelEstado {
    pub url_activa: String,
    pub conectado: bool,
    pub modo_relay: bool,
    pub canal_relay: String,
}

pub struct ControlTunel {
    estado: Arc<RwLock<TunelEstado>>,
    proceso: Arc<Mutex<Option<Child>>>,
}

impl ControlTunel {
    pub fn nuevo() -> Self {
        Self {
            estado: Arc::new(RwLock::new(TunelEstado::default())),
            proceso: Arc::new(Mutex::new(None)),
        }
    }

    pub fn get_url(&self) -> String {
        self.estado
            .read()
            .map(|g| g.url_activa.clone())
            .unwrap_or_default()
    }

    pub fn esta_conectado(&self) -> bool {
        self.estado.read().map(|g| g.conectado).unwrap_or(false)
    }

    pub fn es_modo_relay_activo(&self) -> bool {
        self.estado
            .read()
            .map(|g| g.modo_relay && !g.canal_relay.is_empty())
            .unwrap_or(false)
    }

    pub fn esperar_url(&self, max_espera: Duration) -> String {
        let inicio = Instant::now();
        while inicio.elapsed() < max_espera {
            let u = self.get_url();
            if !u.is_empty() {
                return u;
            }
            std::thread::sleep(Duration::from_millis(250));
        }
        self.get_url()
    }

    pub fn iniciar_async(
        &self,
        puerto: u16,
        dir_web: PathBuf,
        json_inicial: String,
        al_conectar: impl Fn(String) + Send + 'static,
    ) {
        let estado_ref = Arc::clone(&self.estado);
        let proc_ref = Arc::clone(&self.proceso);

        std::thread::Builder::new()
            .name("Tunel-Cloudflare-Rust".to_string())
            .spawn(move || {
                let mut obtuvo_url = false;
                if let Some(exe) = resolver_cloudflared() {
                    let mut cmd = Command::new(exe);
                    cmd.args([
                        "tunnel",
                        "--no-autoupdate",
                        "--protocol",
                        "http2",
                        "--url",
                        &format!("http://127.0.0.1:{}", puerto),
                    ])
                    .stdout(Stdio::null())
                    .stderr(Stdio::piped());

                    #[cfg(windows)]
                    {
                        use std::os::windows::process::CommandExt;
                        cmd.creation_flags(0x08000000);
                    }

                    if let Ok(mut child) = cmd.spawn() {
                        let stderr = child.stderr.take();
                        if let Ok(mut g) = proc_ref.lock() {
                            *g = Some(child);
                        }

                        let re = Regex::new(
                            r"https://[a-zA-Z0-9]+(?:-[a-zA-Z0-9]+)+\.trycloudflare\.com",
                        )
                        .ok();
                        if let (Some(err_pipe), Some(pat)) = (stderr, re) {
                            let reader = BufReader::new(err_pipe);
                            let mut candidata = String::new();
                            let mut inicio_cand: Option<Instant> = None;
                            for line in reader.lines().map_while(Result::ok) {
                                if !obtuvo_url {
                                    let low = line.to_lowercase();
                                    if low.contains("429")
                                        || low.contains("tunnelstore")
                                        || low.contains("failed to request quick tunnel")
                                    {
                                        break;
                                    }
                                    if candidata.is_empty() && !line.contains(" ERR ") && !low.contains("error") {
                                        if let Some(mat) = pat.find(&line) {
                                            let u = mat.as_str().trim().to_string();
                                            if !u.eq_ignore_ascii_case("https://api.trycloudflare.com") {
                                                candidata = u;
                                                inicio_cand = Some(Instant::now());
                                            }
                                        }
                                    } else if !candidata.is_empty()
                                        && low.contains("registered tunnel connection")
                                    {
                                        esperar_propagacion_dns(&candidata, Duration::from_secs(10));
                                        obtuvo_url = true;
                                        if let Ok(mut st) = estado_ref.write() {
                                            st.url_activa = candidata.clone();
                                            st.conectado = true;
                                            st.modo_relay = false;
                                        }
                                        println!("Enlace EN LINEA en tiempo real activo: {}", candidata);
                                        al_conectar(candidata.clone());
                                    } else if let Some(t0) = inicio_cand {
                                        if t0.elapsed() > Duration::from_secs(12) {
                                            break;
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if !obtuvo_url {
                        if let Ok(mut g) = proc_ref.lock() {
                            if let Some(mut ch) = g.take() {
                                let _ = ch.kill();
                            }
                        }
                    }
                }

                if !obtuvo_url {
                    if let Some((url_pub, canal)) = iniciar_modo_relay_respaldo(&dir_web, &json_inicial) {
                        if let Ok(mut st) = estado_ref.write() {
                            st.url_activa = url_pub.clone();
                            st.conectado = true;
                            st.modo_relay = true;
                            st.canal_relay = canal.clone();
                        }
                        println!(
                            "Enlace EN LINEA (Portal Publico + Canal Tiempo Real {}): {}",
                            canal, url_pub
                        );
                        al_conectar(url_pub);
                    }
                }
            })
            .ok();
    }

    pub fn publicar_delta_relay_async(&self, json_delta: String) {
        let canal = self
            .estado
            .read()
            .ok()
            .filter(|g| g.modo_relay && !g.canal_relay.is_empty())
            .map(|g| g.canal_relay.clone());
        let Some(c) = canal else {
            return;
        };
        if json_delta.is_empty() {
            return;
        }
        std::thread::spawn(move || {
            let mut cmd = Command::new("curl.exe");
            cmd.args([
                "-sS",
                "-m",
                "6",
                "-X",
                "POST",
                "-H",
                "Content-Type: text/plain; charset=UTF-8",
                "--data-binary",
                "@-",
                &format!("https://ntfy.sh/{}", c),
            ])
            .stdin(Stdio::piped())
            .stdout(Stdio::null())
            .stderr(Stdio::null());
            #[cfg(windows)]
            {
                use std::os::windows::process::CommandExt;
                cmd.creation_flags(0x08000000);
            }
            if let Ok(mut ch) = cmd.spawn() {
                if let Some(mut sin) = ch.stdin.take() {
                    let _ = sin.write_all(json_delta.as_bytes());
                }
                let _ = ch.wait();
            }
        });
    }

    pub fn detener(&self) {
        if let Ok(mut g) = self.proceso.lock() {
            if let Some(mut ch) = g.take() {
                let _ = ch.kill();
                let _ = ch.wait();
            }
        }
        if let Ok(mut st) = self.estado.write() {
            st.url_activa.clear();
            st.conectado = false;
            st.modo_relay = false;
            st.canal_relay.clear();
        }
    }
}

impl Drop for ControlTunel {
    fn drop(&mut self) {
        self.detener();
    }
}

fn iniciar_modo_relay_respaldo(dir_web: &Path, json_inicial: &str) -> Option<(String, String)> {
    if !dir_web.is_dir() {
        return None;
    }
    let nanos = std::time::SystemTime::now()
        .duration_since(std::time::UNIX_EPOCH)
        .map(|d| d.as_nanos())
        .unwrap_or(123456);
    let canal = format!("tienditarust_{:x}", (nanos & 0xFFFF_FFFF_FFFF) as u64);
    let live_cfg = format!("{{\"canal\":\"{}\"}}", canal);

    let archivos_base = [
        "index.html",
        "producto.html",
        "styles.css",
        "app.js",
        "img_bundle.json",
        "img/placeholder.svg",
        "img/logo_tiendita.png",
    ];

    let mut entradas: Vec<(String, Vec<u8>)> = Vec::new();
    for rel in archivos_base {
        let p = dir_web.join(rel.replace('/', "\\"));
        if let Ok(bytes) = std::fs::read(&p) {
            entradas.push((rel.to_string(), bytes));
        }
    }
    entradas.push(("live_config.json".to_string(), live_cfg.into_bytes()));
    entradas.push(("productos.json".to_string(), json_inicial.as_bytes().to_vec()));

    let zip_bytes = construir_zip_stored(&entradas);

    let mut cmd = Command::new("curl.exe");
    cmd.args([
        "-sS",
        "-m",
        "18",
        "-X",
        "POST",
        "-H",
        "Content-Type: application/zip",
        "--data-binary",
        "@-",
        "https://ship.page/deploy",
    ])
    .stdin(Stdio::piped())
    .stdout(Stdio::piped())
    .stderr(Stdio::null());

    #[cfg(windows)]
    {
        use std::os::windows::process::CommandExt;
        cmd.creation_flags(0x08000000);
    }

    let mut ch = cmd.spawn().ok()?;
    if let Some(mut sin) = ch.stdin.take() {
        let _ = sin.write_all(&zip_bytes);
    }
    let out = ch.wait_with_output().ok()?;
    let resp = String::from_utf8_lossy(&out.stdout);
    let re = Regex::new(r#""url"\s*:\s*"([^"]+)""#).ok()?;
    let caps = re.captures(&resp)?;
    let url = caps.get(1)?.as_str().trim_end_matches('/').to_string();
    Some((url, canal))
}

fn construir_zip_stored(entradas: &[(String, Vec<u8>)]) -> Vec<u8> {
    let mut out = Vec::new();
    let mut central = Vec::new();

    for (nombre, data) in entradas {
        let offset = out.len() as u32;
        let crc = crc32_ieee(data);
        let size = data.len() as u32;
        let name_b = nombre.as_bytes();
        let nlen = name_b.len() as u16;

        // Local file header
        out.extend_from_slice(&0x04034b50u32.to_le_bytes());
        out.extend_from_slice(&20u16.to_le_bytes());
        out.extend_from_slice(&0u16.to_le_bytes());
        out.extend_from_slice(&0u16.to_le_bytes()); // stored
        out.extend_from_slice(&0u16.to_le_bytes());
        out.extend_from_slice(&0u16.to_le_bytes());
        out.extend_from_slice(&crc.to_le_bytes());
        out.extend_from_slice(&size.to_le_bytes());
        out.extend_from_slice(&size.to_le_bytes());
        out.extend_from_slice(&nlen.to_le_bytes());
        out.extend_from_slice(&0u16.to_le_bytes());
        out.extend_from_slice(name_b);
        out.extend_from_slice(data);

        // Central directory header
        central.extend_from_slice(&0x02014b50u32.to_le_bytes());
        central.extend_from_slice(&20u16.to_le_bytes());
        central.extend_from_slice(&20u16.to_le_bytes());
        central.extend_from_slice(&0u16.to_le_bytes());
        central.extend_from_slice(&0u16.to_le_bytes());
        central.extend_from_slice(&0u16.to_le_bytes());
        central.extend_from_slice(&0u16.to_le_bytes());
        central.extend_from_slice(&crc.to_le_bytes());
        central.extend_from_slice(&size.to_le_bytes());
        central.extend_from_slice(&size.to_le_bytes());
        central.extend_from_slice(&nlen.to_le_bytes());
        central.extend_from_slice(&0u16.to_le_bytes());
        central.extend_from_slice(&0u16.to_le_bytes());
        central.extend_from_slice(&0u16.to_le_bytes());
        central.extend_from_slice(&0u16.to_le_bytes());
        central.extend_from_slice(&0u32.to_le_bytes());
        central.extend_from_slice(&offset.to_le_bytes());
        central.extend_from_slice(name_b);
    }

    let cd_offset = out.len() as u32;
    let cd_size = central.len() as u32;
    out.extend_from_slice(&central);

    let count = entradas.len() as u16;
    out.extend_from_slice(&0x06054b50u32.to_le_bytes());
    out.extend_from_slice(&0u16.to_le_bytes());
    out.extend_from_slice(&0u16.to_le_bytes());
    out.extend_from_slice(&count.to_le_bytes());
    out.extend_from_slice(&count.to_le_bytes());
    out.extend_from_slice(&cd_size.to_le_bytes());
    out.extend_from_slice(&cd_offset.to_le_bytes());
    out.extend_from_slice(&0u16.to_le_bytes());
    out
}

fn crc32_ieee(data: &[u8]) -> u32 {
    let mut crc = 0xFFFF_FFFFu32;
    for &b in data {
        crc ^= b as u32;
        for _ in 0..8 {
            let mask = (crc & 1).wrapping_neg();
            crc = (crc >> 1) ^ (0xEDB8_8320 & mask);
        }
    }
    !crc
}

fn esperar_propagacion_dns(url: &str, max_espera: Duration) {
    let Some(host) = url.strip_prefix("https://").map(|s| s.split('/').next().unwrap_or("")) else {
        return;
    };
    if host.is_empty() {
        return;
    }
    std::thread::sleep(Duration::from_millis(1100));
    let limite = Instant::now() + max_espera;
    while Instant::now() < limite {
        let mut cmd = Command::new("nslookup");
        cmd.args([host, "1.1.1.1"]);
        #[cfg(windows)]
        {
            use std::os::windows::process::CommandExt;
            cmd.creation_flags(0x08000000);
        }
        if let Ok(out) = cmd.output() {
            let txt = String::from_utf8_lossy(&out.stdout);
            if let Some(pos) = txt.find(host) {
                let sub = &txt[pos..];
                if sub.contains("Address") && !txt.contains("NXDOMAIN") {
                    std::thread::sleep(Duration::from_millis(350));
                    if (host, 443).to_socket_addrs().is_ok() {
                        return;
                    }
                }
            }
        }
        std::thread::sleep(Duration::from_millis(400));
    }
}

fn resolver_cloudflared() -> Option<PathBuf> {
    let mut candidatos = vec![PathBuf::from("cloudflared.exe")];
    if let Ok(local) = std::env::var("LOCALAPPDATA") {
        candidatos.push(PathBuf::from(local).join("Programs\\cloudflared\\cloudflared.exe"));
    }
    if let Ok(pf) = std::env::var("ProgramFiles") {
        candidatos.push(PathBuf::from(pf).join("cloudflared\\cloudflared.exe"));
    }
    if let Ok(home) = std::env::var("USERPROFILE") {
        candidatos.push(PathBuf::from(home).join("AppData\\Local\\Programs\\cloudflared\\cloudflared.exe"));
    }
    for c in candidatos {
        if c.is_file() {
            return Some(c);
        }
    }
    None
}
