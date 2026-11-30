package com.mycompany.digital_acess_project.controller;

import com.mycompany.digital_acess_project.model.Beep;
import com.mycompany.digital_acess_project.model.ElementoDetectado;
import com.mycompany.digital_acess_project.model.Orientacao;
import com.mycompany.digital_acess_project.model.PosicaoMouse;
import com.mycompany.digital_acess_project.platform.DetectarElementos;
import com.mycompany.digital_acess_project.platform.ExtremidadeWindows;
import com.mycompany.digital_acess_project.platform.FluxoWindows;
import com.mycompany.digital_acess_project.platform.FluxoLinux;
import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.Window;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

final class MonitoramentoSonoro implements AutoCloseable {
    private record Estado(boolean orientacao, boolean identificacao, int volume, long sessao) {
        boolean ativo() { return orientacao || identificacao; }
    }
    private record Exemplo(ElementoDetectado.Tipo tipo, long sessao) {}
    private record Aviso(ElementoDetectado elemento, Point ponto, long sessao) {}

    private final ScheduledExecutorService audio = Executors.newSingleThreadScheduledExecutor();
    private final ScheduledExecutorService elementos = Executors.newSingleThreadScheduledExecutor();
    private final PosicaoMouse mouse;
    private final Beep beep;
    private final DetectarElementos detector;
    private final Orientacao orientacao = new Orientacao();
    private final SequenciaLimite limite = new SequenciaLimite();
    private final AtomicReference<Exemplo> exemplo = new AtomicReference<>();
    private final AtomicInteger confirmacao = new AtomicInteger();
    private final AtomicReference<Aviso> avisoElemento = new AtomicReference<>();

    private volatile Estado estado = new Estado(false, false, 50, 0);
    private long sessaoAudio = -1;
    private long sessaoDeteccao = -1;
    private Point ultimaConsulta;
    private long ultimaConsultaEm;
    private long ultimaDeteccaoSemResultado;
    private long tentarAudioApos;
    private Aviso elementoAtual;
    private long proximoPulso;
    private final AtomicLong sessaoLimite = new AtomicLong(-1);
    private long ultimoLimite;
    private long ultimoMovimentoParaFora;
    private final ExtremidadeWindows extremidade;
    private final FluxoWindows prioridadeFala;
    private final FluxoLinux extremidadeLinux;
    private final FluxoLinux falaLinux;
    private volatile boolean leitorFalando;
    private boolean interrompidoPelaFala;

    MonitoramentoSonoro(Window janela, PosicaoMouse mouse, Beep beep) {
        detector = new DetectarElementos(janela);
        this.mouse = mouse;
        this.beep = beep;
        extremidade = System.getProperty("os.name").toLowerCase(java.util.Locale.ROOT).startsWith("windows")
                ? new ExtremidadeWindows(this::solicitarLimite) : null;
        prioridadeFala = new FluxoWindows("fala", linha -> {
            if ("FALA".equals(linha)) leitorFalando = true;
            if ("SILENCIO".equals(linha) || "ENCERRADO".equals(linha)) leitorFalando = false;
        });
        extremidadeLinux = new FluxoLinux("borda", linha -> {
            if ("LIMITE".equals(linha)) solicitarLimite();
        });
        falaLinux = new FluxoLinux("fala", linha -> {
            if ("FALA".equals(linha)) leitorFalando = true;
            if ("SILENCIO".equals(linha) || "ENCERRADO".equals(linha)) leitorFalando = false;
        });
        audio.execute(beep::preparar);
        audio.scheduleWithFixedDelay(this::emitir, 0, 10, TimeUnit.MILLISECONDS);
        elementos.scheduleWithFixedDelay(this::procurarElemento, 0, 65, TimeUnit.MILLISECONDS);
    }

    void atualizar(boolean orientar, boolean identificar, int volume) {
        Estado anterior = estado;
        boolean mudouMute = (anterior.volume() == 0) != (volume == 0);
        long sessao = orientar == anterior.orientacao() && identificar == anterior.identificacao() && !mudouMute ? anterior.sessao() : anterior.sessao() + 1;
        estado = new Estado(orientar, identificar, volume, sessao);
    }

    void confirmar(int frequencia) {
        confirmacao.set(frequencia);
    }

    void demonstrar(ElementoDetectado.Tipo tipo) {
        exemplo.set(new Exemplo(tipo, estado.sessao()));
    }

    void cancelarExemplo() {
        exemplo.set(null);
        audio.execute(beep::interromperPulso);
    }

    private void emitir() {
        Estado atual = estado;
        if (sessaoAudio != atual.sessao()) {
            orientacao.reiniciar();
            beep.interromperPulso();
            elementoAtual = null;
            proximoPulso = 0;
            limite.cancelar();
            avisoElemento.set(null);
            sessaoAudio = atual.sessao();
        }
        beep.setVolume(atual.volume());
        if (leitorFalando) {
            sessaoLimite.set(-1);
            limite.cancelar();
            if (!interrompidoPelaFala) {
                beep.interromperPulso();
                interrompidoPelaFala = true;
            }
            return;
        }
        interrompidoPelaFala = false;
        int frequencia = confirmacao.getAndSet(0);
        if (frequencia != 0) {
            beep.interromperPulso();
            beep.emitirConfirmacao(frequencia, 140);
            return;
        }
        if (atual.volume() == 0) return;
        Exemplo pedido = exemplo.getAndSet(null);
        if (pedido != null && pedido.sessao() == atual.sessao()) {
            beep.interromperPulso();
            beep.atualizarFrequencia(new PosicaoMouse(500, 500), 1000, 1000);
            beep.emitirElemento(pedido.tipo());
            return;
        }
        if (!atual.ativo()) return;
        long agora = System.nanoTime();
        mouse.atualizar();
        if (mouse.getArea() == null) {
            beep.interromperPulso();
            return;
        }
        Point ponto = new Point(mouse.getX(), mouse.getY());
        if (sessaoLimite.getAndSet(-1) == atual.sessao()) {
            beep.interromperPulso();
            limite.iniciar(agora);
        }
        boolean movimento = orientacao.deveTocar(mouse.getX(), mouse.getY(), agora);
        if (limite.ocupada(agora)) {
            if (limite.emitirSeDevido(agora)) beep.emitirConfirmacao(800, SequenciaLimite.DURACAO_PULSO_MS);
            return;
        }
        Aviso aviso = avisoElemento.getAndSet(null);
        if (elementoAtual != null && !elementoAtual.ponto().equals(ponto)) {
            elementoAtual = null;
            proximoPulso = 0;
            beep.interromperPulso();
        }
        if (aviso != null && aviso.sessao() == atual.sessao() && aviso.ponto().equals(ponto)) {
            if (elementoAtual == null || !elementoAtual.elemento().mesmoControle(aviso.elemento())) {
                elementoAtual = aviso.elemento() == null ? null : aviso;
                proximoPulso = 0;
            }
        }
        beep.atualizarFrequencia(mouse, mouse.getArea());
        if (elementoAtual != null && elementoAtual.elemento().tipo() != ElementoDetectado.Tipo.IMAGEM) {
            if (agora >= proximoPulso) {
                beep.interromperPulso();
                beep.emitirElemento(elementoAtual.elemento().tipo());
                proximoPulso = agora + TimeUnit.MILLISECONDS.toNanos(beep.intervaloElementoMs());
            }
            return;
        }
        if (elementoAtual != null && proximoPulso == 0) {
            beep.interromperPulso();
            beep.emitirElemento(elementoAtual.elemento().tipo());
            proximoPulso = Long.MAX_VALUE;
            return;
        }
        if (!atual.orientacao() || !movimento) {
            beep.encerrarOrientacao();
            return;
        }
        if (tentarAudioApos == 0 || agora - tentarAudioApos >= 0) {
            tentarAudioApos = beep.emitir() ? 0 : agora + TimeUnit.SECONDS.toNanos(1);
        }
    }

    private void procurarElemento() {
        Estado atual = estado;
        if (!atual.identificacao() || atual.volume() == 0) {
            ultimaConsulta = null;
            return;
        }
        if (sessaoDeteccao != atual.sessao()) {
            ultimaConsulta = null;
            sessaoDeteccao = atual.sessao();
        }
        var ponteiro = MouseInfo.getPointerInfo();
        if (ponteiro == null) return;
        Point ponto = ponteiro.getLocation();
        long agora = System.nanoTime();
        if (ponto.equals(ultimaConsulta) && agora - ultimaConsultaEm < TimeUnit.MILLISECONDS.toNanos(
                ultimaDeteccaoSemResultado == 0 ? 750 : 350)) return;
        ultimaConsulta = ponto;
        ultimaConsultaEm = agora;
        try {
            ElementoDetectado detectado = detector.detectar(ponto);
            ultimaDeteccaoSemResultado = detectado == null ? System.nanoTime() : 0;
            if (estado.sessao() != atual.sessao() || estado.volume() == 0) return;
            var posicaoAtual = MouseInfo.getPointerInfo();
            if (posicaoAtual == null || !ponto.equals(posicaoAtual.getLocation())) {
                ultimaConsulta = null;
                return;
            }
            avisoElemento.set(new Aviso(detectado, ponto, atual.sessao()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException e) {
            ultimaDeteccaoSemResultado = System.nanoTime();
            System.err.println("Identificação de elementos indisponível: " + e.getMessage());
        }
    }

    private void solicitarLimite() {
        long agora = System.nanoTime();
        Estado atual = estado;
        long intervalo = agora - ultimoMovimentoParaFora;
        ultimoMovimentoParaFora = agora;
        if (atual.orientacao() && atual.volume() > 0 && !leitorFalando && intervalo >= TimeUnit.MILLISECONDS.toNanos(180)
                && agora - ultimoLimite >= TimeUnit.MILLISECONDS.toNanos(800)) {
            sessaoLimite.set(atual.sessao());
            ultimoLimite = agora;
        }
    }

    @Override
    public void close() {
        atualizar(false, false, 0);
        if (extremidade != null) extremidade.close();
        prioridadeFala.close();
        extremidadeLinux.close();
        falaLinux.close();
        audio.execute(beep::parar);
        audio.shutdown();
        elementos.execute(detector::close);
        elementos.shutdown();
    }
}
