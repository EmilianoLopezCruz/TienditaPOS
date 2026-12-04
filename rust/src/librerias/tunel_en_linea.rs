use std::io::{BufRead, BufReader};
use std::net::ToSocketAddrs;
use std::path::PathBuf;
use std::process::{Child, Command, Stdio};
use std::sync::{Arc, Mutex, RwLock};
use std::time::{Duration, Instant};

use regex::Regex;

#[derive(Clone, Default)]
pub struct TunelEstado {
    pub url_activa: String,
    pub conectado: bool,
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

    pub fn iniciar_async(&self, puerto: u16, al_conectar: impl Fn(String) + Send + 'static) {
        let estado_ref = Arc::clone(&self.estado);
        let proc_ref = Arc::clone(&self.proceso);

        std::thread::Builder::new()
            .name("Tunel-Cloudflare-Rust".to_string())
            .spawn(move || {
                let Some(exe) = resolver_cloudflared() else {
                    eprintln!("cloudflared.exe no encontrado.");
                    return;
                };

                let mut cmd = Command::new(exe);
                cmd.args([
                    "tunnel",
                    "--no-autoupdate",
                    "--url",
                    &format!("http://127.0.0.1:{}", puerto),
                ])
                .stdout(Stdio::null())
                .stderr(Stdio::piped());

                #[cfg(windows)]
                {
                    use std::os::windows::process::CommandExt;
                    cmd.creation_flags(0x08000000); // CREATE_NO_WINDOW
                }

                let Ok(mut child) = cmd.spawn() else {
                    eprintln!("No se pudo lanzar cloudflared.");
                    return;
                };

                let stderr = child.stderr.take();
                {
                    if let Ok(mut g) = proc_ref.lock() {
                        *g = Some(child);
                    }
                }

                let re = Regex::new(r"https://[a-zA-Z0-9-]+\.trycloudflare\.com").ok();
                let mut url_ya_obtenida = false;
                if let (Some(err_pipe), Some(pat)) = (stderr, re) {
                    let reader = BufReader::new(err_pipe);
                    for line in reader.lines().map_while(Result::ok) {
                        if !url_ya_obtenida {
                            if let Some(mat) = pat.find(&line) {
                                url_ya_obtenida = true;
                                let url_detectada = mat.as_str().trim().to_string();
                                esperar_propagacion_dns(&url_detectada, Duration::from_secs(14));
                                if let Ok(mut st) = estado_ref.write() {
                                    st.url_activa = url_detectada.clone();
                                    st.conectado = true;
                                }
                                println!("Enlace EN LINEA en tiempo real activo: {}", url_detectada);
                                al_conectar(url_detectada);
                            }
                        }
                    }
                }
            })
            .ok();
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
        }
    }
}

impl Drop for ControlTunel {
    fn drop(&mut self) {
        self.detener();
    }
}

fn esperar_propagacion_dns(url: &str, max_espera: Duration) {
    let Some(host) = url.strip_prefix("https://").map(|s| s.split('/').next().unwrap_or("")) else {
        return;
    };
    if host.is_empty() {
        return;
    }
    std::thread::sleep(Duration::from_millis(2200));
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
                    std::thread::sleep(Duration::from_millis(450));
                    if (host, 443).to_socket_addrs().is_ok() {
                        return;
                    }
                }
            }
        }
        std::thread::sleep(Duration::from_millis(600));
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
