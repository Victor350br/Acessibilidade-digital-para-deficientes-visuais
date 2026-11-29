#!/usr/bin/env python3
"""Measure only Orca/speech-dispatcher playback using Pulse stream monitors.

Works with PulseAudio and PipeWire's Pulse compatibility server. No recording
files, global mute, microphone capture or capture of this application's audio.
stdout protocol: FALA / SILENCIO transitions. Failures release silence gating.
"""
from array import array
import json
import math
import os
import re
import selectors
import shutil
import signal
import subprocess
import sys
import time


def is_reader_stream(stream):
    properties = stream.get("properties", {})
    for key in ("application.name", "application.id", "application.process.binary"):
        value = str(properties.get(key, "")).lower()
        if re.search(r"(?:^|[./\s_-])(?:orca|speech[\s_-]?dispatcher)(?:$|[./\s_-])", value):
            return True
    return False


def monitor_source(sink_index, sinks, sources):
    for sink in sinks:
        if str(sink.get("index")) == str(sink_index):
            if sink.get("monitor_source_name"):
                return sink["monitor_source_name"]
            for source in sources:
                if source.get("name") == sink.get("monitor_source"):
                    return source["name"]
                if str(source.get("index")) == str(sink.get("monitor_source")):
                    return source.get("name")
                if str(source.get("monitor_of_sink")) == str(sink_index):
                    return source.get("name")
    return None


def pcm_rms(data):
    values = array("h")
    values.frombytes(data[:len(data) - len(data) % 2])
    if sys.byteorder != "little":
        values.byteswap()
    return math.sqrt(sum(value * value for value in values) / len(values)) / 32768 if values else 0.0


class SpeechState:
    def __init__(self, grace=.25):
        self.grace = grace
        self.last_sound = float("-inf")
        self.speaking = None

    def update(self, now, audible=False, available=True):
        if audible and available:
            self.last_sound = now
        if not available:
            self.last_sound = float("-inf")
        speaking = available and now - self.last_sound < self.grace
        if speaking != self.speaking:
            self.speaking = speaking
            return "FALA" if speaking else "SILENCIO"
        return None


def pactl_list(kind):
    result = subprocess.run(["pactl", "--format=json", "list", kind],
                            stdout=subprocess.PIPE, stderr=subprocess.PIPE,
                            timeout=2, check=True)
    data = json.loads(result.stdout)
    if not isinstance(data, list):
        raise RuntimeError("pactl não forneceu uma lista JSON")
    return data


def stop_process(process):
    if process.poll() is None:
        process.terminate()
        try:
            process.wait(timeout=.4)
        except subprocess.TimeoutExpired:
            process.kill()
            process.wait(timeout=.4)
    if process.stdout:
        process.stdout.close()


def main():
    print("SILENCIO", flush=True)
    for command in ("pactl", "parec"):
        if not shutil.which(command):
            raise RuntimeError(command + " ausente; instale pulseaudio-utils")
    selector = selectors.DefaultSelector()
    captures = {}
    state = SpeechState()
    state.speaking = False
    stopped = False
    next_scan = 0.0
    next_diagnostic = 0.0

    def stop(_signum, _frame):
        nonlocal stopped
        stopped = True

    def remove(index):
        process, _source = captures.pop(index)
        selector.unregister(process.stdout)
        stop_process(process)

    def publish(now, audible=False, available=True):
        event = state.update(now, audible, available)
        if event:
            print(event, flush=True)

    for sig in (signal.SIGTERM, signal.SIGINT):
        signal.signal(sig, stop)
    try:
        while not stopped:
            now = time.monotonic()
            if now >= next_scan:
                try:
                    streams = [stream for stream in pactl_list("sink-inputs") if is_reader_stream(stream)]
                    sinks = pactl_list("sinks") if streams else []
                    sources = pactl_list("sources") if streams else []
                    wanted = {}
                    for stream in streams[:8]:
                        if not stream.get("corked", False) and not stream.get("mute", False):
                            source = monitor_source(stream.get("sink"), sinks, sources)
                            if source:
                                wanted[int(stream["index"])] = source
                    for index in list(captures):
                        process, source = captures[index]
                        if process.poll() is not None and now >= next_diagnostic:
                            print("fala: parec encerrou; tentando reabrir o monitor do leitor",
                                  file=sys.stderr, flush=True)
                            next_diagnostic = now + 10
                        if wanted.get(index) != source or process.poll() is not None:
                            remove(index)
                    for index, source in wanted.items():
                        if index not in captures:
                            process = subprocess.Popen(
                                ["parec", "--monitor-stream=" + str(index), "--device=" + source,
                                 "--raw", "--format=s16le", "--rate=16000", "--channels=1",
                                 "--latency-msec=20", "--client-name=DigitalAcessSpeechObserver"],
                                stdout=subprocess.PIPE, stderr=subprocess.DEVNULL, bufsize=0)
                            os.set_blocking(process.stdout.fileno(), False)
                            captures[index] = (process, source)
                            selector.register(process.stdout, selectors.EVENT_READ, index)
                    next_scan = time.monotonic() + .5
                except (OSError, ValueError, RuntimeError, subprocess.SubprocessError) as exc:
                    for index in list(captures):
                        remove(index)
                    publish(time.monotonic(), available=False)
                    if now >= next_diagnostic:
                        print("fala: monitor de leitor indisponível: " + str(exc), file=sys.stderr, flush=True)
                        next_diagnostic = now + 10
                    next_scan = time.monotonic() + 2
            audible = False
            for key, _events in selector.select(.025):
                index = key.data
                try:
                    data = os.read(key.fileobj.fileno(), 4096)
                except BlockingIOError:
                    continue
                except OSError:
                    data = b""
                if not data:
                    remove(index)
                    continue
                audible = pcm_rms(data) >= .003 or audible
            publish(time.monotonic(), audible, bool(captures))
    finally:
        for index in list(captures):
            remove(index)
        selector.close()
        if state.speaking:
            print("SILENCIO", flush=True)


if __name__ == "__main__":
    try:
        main()
    except BrokenPipeError:
        pass
    except (OSError, RuntimeError) as exc:
        print("fala: " + str(exc), file=sys.stderr, flush=True)
        sys.exit(2)
