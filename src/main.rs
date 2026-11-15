// Sonar Mouse - acessibilidade para pessoas cegas.
//
// Quando o ponteiro do mouse se aproxima de algo clicavel (botao, link, item de
// menu, caixa de selecao...) em qualquer janela - navegador ou aplicativo - o
// programa emite "tocs" suaves. Quanto mais perto, mais altos e mais frequentes.
// O som e 3D (fones de ouvido): vem do lado onde esta o elemento e fica mais
// agudo se ele estiver acima, mais grave se estiver abaixo. Ao entrar no
// elemento, a voz do Windows fala o nome e o tipo dele (ex.: "Pesquisar, botao").
//
// Documentacao completa: README.md e pasta docs/.
//
// Atalhos:
//   Ctrl + Alt + P  -> pausar / retomar
//   Ctrl + Alt + R  -> repetir o nome do elemento sob o mouse
//   Ctrl + Alt + Q  -> sair
//
// Na versao release o programa roda sem janela de console.
#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]

use std::f32::consts::TAU;
use std::sync::atomic::{AtomicBool, AtomicU32, Ordering};
use std::sync::mpsc::{self, Receiver, Sender};
use std::sync::{Arc, Mutex};
use std::thread;
use std::time::Duration;

use rodio::{OutputStream, Sink, Source};
use windows::core::{HSTRING, VARIANT};
use windows::Win32::Foundation::{POINT, RECT};
use windows::Win32::Media::Speech::{ISpVoice, SpVoice, SPF_ASYNC, SPF_PURGEBEFORESPEAK};
use windows::Win32::System::Com::{
    CoCreateInstance, CoInitializeEx, CLSCTX_ALL, CLSCTX_INPROC_SERVER, COINIT_MULTITHREADED,
};
use windows::Win32::UI::Accessibility::*;
use windows::Win32::UI::HiDpi::{
    SetProcessDpiAwarenessContext, DPI_AWARENESS_CONTEXT_PER_MONITOR_AWARE_V2,
};
use windows::Win32::UI::Input::KeyboardAndMouse::{GetAsyncKeyState, VK_CONTROL, VK_MENU};
use windows::Win32::UI::WindowsAndMessaging::{
    GetAncestor, GetCursorPos, GetForegroundWindow, WindowFromPoint, GA_ROOT,
};

// ---------------- Configuracao ----------------

/// Distancia (em pixels) a partir da qual o som comeca a tocar.
const ALCANCE_PX: f32 = 200.0;
/// Volume maximo geral (0.0 a 1.0).
const VOLUME_MAX: f32 = 0.05;
/// Velocidade da voz (-10 a 10).
const VELOCIDADE_VOZ: i32 = 2;
/// Intervalo entre varreduras da arvore de acessibilidade.
const INTERVALO_VARREDURA: Duration = Duration::from_millis(300);
/// Intervalo de atualizacao da posicao do mouse / som.
const INTERVALO_MOUSE: Duration = Duration::from_millis(20);

// ---------------- Audio ----------------

/// Parametros do som compartilhados entre a thread principal e o audio.
struct Controle {
    volume: AtomicU32,   // f32 em bits
    freq: AtomicU32,     // Hz
    pulso_hz: AtomicU32, // 0 = tom continuo
    pan: AtomicU32,      // -1 esquerda .. 0 centro .. 1 direita
}

impl Controle {
    fn novo() -> Arc<Self> {
        Arc::new(Self {
            volume: AtomicU32::new(0f32.to_bits()),
            freq: AtomicU32::new(440f32.to_bits()),
            pulso_hz: AtomicU32::new(0f32.to_bits()),
            pan: AtomicU32::new(0f32.to_bits()),
        })
    }
    fn definir_pan(&self, pan: f32) {
        self.pan.store(pan.clamp(-1.0, 1.0).to_bits(), Ordering::Relaxed);
    }
    fn definir(&self, volume: f32, freq: f32, pulso_hz: f32) {
        self.volume.store(volume.to_bits(), Ordering::Relaxed);
        self.freq.store(freq.to_bits(), Ordering::Relaxed);
        self.pulso_hz.store(pulso_hz.to_bits(), Ordering::Relaxed);
    }
}

/// Gerador de tom senoidal infinito, com transicoes suaves (sem estalos).
struct Tom {
    ctl: Arc<Controle>,
    taxa: u32,
    fase: f32,
    fase_pulso: f32,
    vol: f32,
    freq: f32,
    env_pulso: f32,
    alvo_env: f32,
    // --- espacializacao 3D (estereo) ---
    pan: f32,
    atraso_buf: [f32; 64],
    atraso_idx: usize,
    abafado: f32,
    direita_pendente: Option<f32>,
}

/// Atraso maximo entre os ouvidos (~0,6 ms a 44,1 kHz), como numa cabeca real.
const ATRASO_MAX_AMOSTRAS: f32 = 26.0;

/// Duracao do decaimento de cada "toc" (segundos).
const DECAIMENTO_TOC: f32 = 0.07;
/// Altura do "toc" (Hz) - grave e suave.
const FREQ_TOC: f32 = 520.0;

impl Iterator for Tom {
    type Item = f32;
    /// Saida estereo intercalada: esquerda, direita, esquerda, direita...
    fn next(&mut self) -> Option<f32> {
        if let Some(d) = self.direita_pendente.take() {
            return Some(d);
        }
        let s = self.amostra_mono();

        let alvo_pan = f32::from_bits(self.ctl.pan.load(Ordering::Relaxed));
        self.pan += (alvo_pan - self.pan) * 0.0015;
        let p = self.pan.abs();

        // ouvido distante: recebe o som um pouco atrasado...
        self.atraso_buf[self.atraso_idx] = s;
        let atraso = (p * ATRASO_MAX_AMOSTRAS) as usize;
        let atrasada = self.atraso_buf[(self.atraso_idx + 64 - atraso) % 64];
        self.atraso_idx = (self.atraso_idx + 1) % 64;
        // ...e abafado (a cabeca bloqueia os agudos)
        self.abafado += (atrasada - self.abafado) * (1.0 - 0.75 * p);

        // panoramica de potencia constante
        let ang = (self.pan + 1.0) * std::f32::consts::FRAC_PI_4;
        let (ge, gd) = (ang.cos(), ang.sin());
        let (esq, dir) = if self.pan >= 0.0 {
            (self.abafado * ge, s * gd)
        } else {
            (s * ge, self.abafado * gd)
        };
        self.direita_pendente = Some(dir * std::f32::consts::SQRT_2);
        Some(esq * std::f32::consts::SQRT_2)
    }
}

impl Tom {
    fn amostra_mono(&mut self) -> f32 {
        let alvo_vol = f32::from_bits(self.ctl.volume.load(Ordering::Relaxed));
        let alvo_freq = f32::from_bits(self.ctl.freq.load(Ordering::Relaxed));
        let pulso = f32::from_bits(self.ctl.pulso_hz.load(Ordering::Relaxed));

        // suavizacao exponencial (~10 ms)
        self.vol += (alvo_vol - self.vol) * 0.002;
        self.freq += (alvo_freq - self.freq) * 0.002;

        let sr = self.taxa as f32;
        self.fase = (self.fase + self.freq / sr) % 1.0;

        if pulso > 0.0 {
            // "tocs": ataque rapido e decaimento exponencial, como uma gota
            self.fase_pulso += pulso / sr;
            if self.fase_pulso >= 1.0 {
                self.fase_pulso -= 1.0;
                self.alvo_env = 1.0;
            }
            self.alvo_env *= (-1.0 / (sr * DECAIMENTO_TOC)).exp();
        } else {
            // tom sustentado (usado so nos sinais de inicio/pausa/saida)
            self.alvo_env = 1.0;
        }
        // ataque de ~1 ms para nao estalar
        self.env_pulso += (self.alvo_env - self.env_pulso) * 0.03;

        // seno com um pouco de 2o harmonico: timbre arredondado
        let ph = self.fase * TAU;
        let onda = ph.sin() + 0.2 * (2.0 * ph).sin();
        onda * self.vol * self.env_pulso
    }
}

impl Source for Tom {
    fn current_frame_len(&self) -> Option<usize> { None }
    fn channels(&self) -> u16 { 2 }
    fn sample_rate(&self) -> u32 { self.taxa }
    fn total_duration(&self) -> Option<Duration> { None }
}

fn sinal(ctl: &Controle, notas: &[f32]) {
    ctl.definir_pan(0.0);
    for &f in notas {
        ctl.definir(VOLUME_MAX, f, 0.0);
        thread::sleep(Duration::from_millis(130));
    }
    ctl.definir(0.0, notas[notas.len() - 1], 0.0);
    thread::sleep(Duration::from_millis(60));
}

// ---------------- Voz (SAPI) ----------------

/// Thread de fala: cada texto recebido interrompe o anterior e e falado na hora.
fn voz(rx: Receiver<String>) -> windows::core::Result<()> {
    unsafe {
        CoInitializeEx(None, COINIT_MULTITHREADED).ok()?;
        let v: ISpVoice = CoCreateInstance(&SpVoice, None, CLSCTX_ALL)?;
        let _ = v.SetRate(VELOCIDADE_VOZ);
        let flags = (SPF_ASYNC.0 | SPF_PURGEBEFORESPEAK.0) as u32;
        for texto in rx {
            let _ = v.Speak(&HSTRING::from(texto), flags, None);
        }
        // canal fechado: espera terminar a ultima frase
        let _ = v.WaitUntilDone(3000);
    }
    Ok(())
}

// ---------------- Acessibilidade (UI Automation) ----------------

#[derive(Clone)]
struct Elemento {
    r: RECT,
    descricao: String, // "Nome, tipo"
}

type Elementos = Arc<Mutex<Vec<Elemento>>>;

/// Thread que varre periodicamente a janela sob o mouse e a janela em foco,
/// coletando posicao, nome e tipo de tudo que e clicavel.
fn varredura(itens: Elementos, rodando: Arc<AtomicBool>) -> windows::core::Result<()> {
    unsafe {
        CoInitializeEx(None, COINIT_MULTITHREADED).ok()?;
        let uia: IUIAutomation = CoCreateInstance(&CUIAutomation, None, CLSCTX_INPROC_SERVER)?;

        let cache = uia.CreateCacheRequest()?;
        cache.AddProperty(UIA_BoundingRectanglePropertyId)?;
        cache.AddProperty(UIA_NamePropertyId)?;
        cache.AddProperty(UIA_LocalizedControlTypePropertyId)?;

        // Tipos de controle considerados clicaveis
        let tipos = [
            UIA_ButtonControlTypeId,
            UIA_HyperlinkControlTypeId,
            UIA_MenuItemControlTypeId,
            UIA_CheckBoxControlTypeId,
            UIA_RadioButtonControlTypeId,
            UIA_ComboBoxControlTypeId,
            UIA_TabItemControlTypeId,
            UIA_SplitButtonControlTypeId,
            UIA_ListItemControlTypeId,
            UIA_TreeItemControlTypeId,
            UIA_EditControlTypeId,
            UIA_SliderControlTypeId,
        ];
        let mut cond: IUIAutomationCondition = uia.CreatePropertyCondition(
            UIA_IsInvokePatternAvailablePropertyId,
            &VARIANT::from(true),
        )?;
        for t in tipos {
            let c = uia.CreatePropertyCondition(UIA_ControlTypePropertyId, &VARIANT::from(t.0))?;
            cond = uia.CreateOrCondition(&cond, &c)?;
        }
        let visivel =
            uia.CreatePropertyCondition(UIA_IsOffscreenPropertyId, &VARIANT::from(false))?;
        let ativo = uia.CreatePropertyCondition(UIA_IsEnabledPropertyId, &VARIANT::from(true))?;
        let cond = uia.CreateAndCondition(&cond, &uia.CreateAndCondition(&visivel, &ativo)?)?;

        while rodando.load(Ordering::Relaxed) {
            let mut janelas = Vec::new();
            let mut pt = POINT::default();
            if GetCursorPos(&mut pt).is_ok() {
                let w = WindowFromPoint(pt);
                if !w.is_invalid() {
                    janelas.push(GetAncestor(w, GA_ROOT));
                }
            }
            let f = GetForegroundWindow();
            if !f.is_invalid() && !janelas.contains(&f) {
                janelas.push(f);
            }

            let mut achados = Vec::new();
            for h in janelas {
                let Ok(raiz) = uia.ElementFromHandle(h) else { continue };
                let Ok(lista) = raiz.FindAllBuildCache(TreeScope_Descendants, &cond, &cache)
                else { continue };
                let n = lista.Length().unwrap_or(0);
                for i in 0..n {
                    let Ok(el) = lista.GetElement(i) else { continue };
                    let Ok(r) = el.CachedBoundingRectangle() else { continue };
                    if r.right <= r.left || r.bottom <= r.top {
                        continue;
                    }
                    let nome = el.CachedName().map(|s| s.to_string()).unwrap_or_default();
                    let tipo = el
                        .CachedLocalizedControlType()
                        .map(|s| s.to_string())
                        .unwrap_or_default();
                    let nome = nome.trim();
                    let descricao = match (nome.is_empty(), tipo.is_empty()) {
                        (false, false) => format!("{nome}, {tipo}"),
                        (false, true) => nome.to_string(),
                        (true, false) => format!("{tipo} sem nome"),
                        (true, true) => "elemento sem nome".to_string(),
                    };
                    achados.push(Elemento { r, descricao });
                }
            }
            #[cfg(debug_assertions)]
            println!("varredura: {} elementos clicaveis", achados.len());
            *itens.lock().unwrap() = achados;
            thread::sleep(INTERVALO_VARREDURA);
        }
    }
    Ok(())
}

/// Distancia do ponto ate a borda do retangulo (0 se estiver dentro).
fn distancia(p: POINT, r: &RECT) -> f32 {
    let dx = (r.left - p.x).max(0).max(p.x - r.right) as f32;
    let dy = (r.top - p.y).max(0).max(p.y - r.bottom) as f32;
    (dx * dx + dy * dy).sqrt()
}

fn area(r: &RECT) -> i64 {
    (r.right - r.left) as i64 * (r.bottom - r.top) as i64
}

fn tecla(vk: i32) -> bool {
    unsafe { GetAsyncKeyState(vk) < 0 }
}

// ---------------- Principal ----------------

fn main() {
    unsafe {
        // Coordenadas reais em telas com escala (125%, 150%...)
        let _ = SetProcessDpiAwarenessContext(DPI_AWARENESS_CONTEXT_PER_MONITOR_AWARE_V2);
    }

    let (_stream, saida) = OutputStream::try_default().expect("sem dispositivo de audio");
    let sink = Sink::try_new(&saida).expect("falha ao abrir audio");
    let ctl = Controle::novo();
    sink.append(Tom {
        ctl: ctl.clone(),
        taxa: 44_100,
        fase: 0.0,
        fase_pulso: 0.0,
        vol: 0.0,
        freq: 440.0,
        env_pulso: 0.0,
        alvo_env: 0.0,
        pan: 0.0,
        atraso_buf: [0.0; 64],
        atraso_idx: 0,
        abafado: 0.0,
        direita_pendente: None,
    });

    let (fala, rx): (Sender<String>, Receiver<String>) = mpsc::channel();
    let thread_voz = thread::spawn(move || {
        if let Err(e) = voz(rx) {
            eprintln!("erro na voz: {e}");
        }
    });

    let itens: Elementos = Arc::new(Mutex::new(Vec::new()));
    let rodando = Arc::new(AtomicBool::new(true));
    {
        let (i, f) = (itens.clone(), rodando.clone());
        thread::spawn(move || {
            if let Err(e) = varredura(i, f) {
                eprintln!("erro na varredura: {e}");
            }
        });
    }

    sinal(&ctl, &[523.0, 659.0, 784.0]); // som de inicio
    let _ = fala.send("Sonar ativado".into());
    #[cfg(debug_assertions)]
    println!("Sonar Mouse rodando. Ctrl+Alt+P pausa, Ctrl+Alt+R repete, Ctrl+Alt+Q sai.");

    let mut pausado = false;
    let mut p_antes = false;
    let mut r_antes = false;
    let mut ultimo: Option<String> = None;
    loop {
        let ctrl_alt = tecla(VK_CONTROL.0 as i32) && tecla(VK_MENU.0 as i32);
        if ctrl_alt && tecla('Q' as i32) {
            break;
        }
        let p_agora = ctrl_alt && tecla('P' as i32);
        if p_agora && !p_antes {
            pausado = !pausado;
            ctl.definir(0.0, 440.0, 0.0);
            thread::sleep(Duration::from_millis(40));
            if pausado {
                sinal(&ctl, &[600.0, 400.0]);
                let _ = fala.send("Sonar pausado".into());
            } else {
                sinal(&ctl, &[400.0, 600.0]);
                let _ = fala.send("Sonar ativado".into());
                ultimo = None;
            }
        }
        p_antes = p_agora;
        let r_agora = ctrl_alt && tecla('R' as i32);
        let repetir = r_agora && !r_antes;
        r_antes = r_agora;

        if !pausado {
            let mut pt = POINT::default();
            if unsafe { GetCursorPos(&mut pt) }.is_ok() {
                // distancia ate o mais proximo + o elemento mais interno sob o mouse
                let (d, (dir_x, dir_y), sob) = {
                    let lista = itens.lock().unwrap();
                    let mut d = f32::INFINITY;
                    let mut dir = (0.0f32, 0.0f32);
                    let mut sob: Option<&Elemento> = None;
                    for e in lista.iter() {
                        let di = distancia(pt, &e.r);
                        if di < d {
                            d = di;
                            // direcao do mouse ate o ponto mais proximo do elemento
                            let px = pt.x.clamp(e.r.left, e.r.right);
                            let py = pt.y.clamp(e.r.top, e.r.bottom);
                            let (vx, vy) = ((px - pt.x) as f32, (py - pt.y) as f32);
                            dir = if di > 0.0 { (vx / di, vy / di) } else { (0.0, 0.0) };
                        }
                        if di <= 0.0 && sob.map_or(true, |s| area(&e.r) < area(&s.r)) {
                            sob = Some(e);
                        }
                    }
                    (d, dir, sob.map(|e| e.descricao.clone()))
                };
                // esquerda/direita -> lado do fone
                ctl.definir_pan(dir_x);
                // acima -> mais agudo, abaixo -> mais grave (ate meia oitava)
                let freq_toc = FREQ_TOC * 2f32.powf(-dir_y * 0.5);

                // fala o nome ao entrar em um elemento novo (ou ao pedir repeticao)
                if sob != ultimo || (repetir && sob.is_some()) {
                    if let Some(desc) = &sob {
                        let _ = fala.send(desc.clone());
                    }
                    ultimo = sob;
                } else if repetir {
                    let _ = fala.send("nada clicavel aqui".into());
                }

                if d <= 0.0 {
                    // em cima de algo clicavel: silencio, so a voz fala o nome
                    ctl.definir(0.0, FREQ_TOC, 2.0);
                } else if d < ALCANCE_PX {
                    let perto = 1.0 - d / ALCANCE_PX; // 0 longe .. 1 encostado
                    let vol = VOLUME_MAX * (0.25 + 0.75 * perto * perto);
                    let pulso = 1.5 + 6.5 * perto; // tocs por segundo
                    ctl.definir(vol, freq_toc, pulso);
                } else {
                    ctl.definir(0.0, FREQ_TOC, 2.0);
                }
            }
        }
        thread::sleep(INTERVALO_MOUSE);
    }

    rodando.store(false, Ordering::Relaxed);
    ctl.definir(0.0, 440.0, 0.0);
    let _ = fala.send("Sonar encerrado".into());
    sinal(&ctl, &[784.0, 659.0, 523.0]); // som de saida
    drop(fala);
    let _ = thread_voz.join();
}
