"""Run with python3 -m unittest discover -s src/test/linux -v."""
import importlib.util
import ctypes
import ctypes.util
import os
from pathlib import Path
import select
import shutil
import struct
import subprocess
import sys
import time
import unittest

ROOT = Path(__file__).resolve().parents[2] / "main/resources/linux"


def helper(name):
    spec = importlib.util.spec_from_file_location(name, ROOT / (name + ".py"))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


class EdgeTests(unittest.TestCase):
    def setUp(self):
        self.edge = helper("borda")
        self.monitors = [(0, 0, 100, 100), (100, 20, 100, 80)]

    def test_only_outward_raw_motion_at_actual_edge(self):
        f = self.edge.outward_attempt
        self.assertTrue(f(0, 50, -4, 0, self.monitors))
        self.assertFalse(f(0, 50, 4, 0, self.monitors))
        self.assertFalse(f(50, 50, -4, 0, self.monitors))
        self.assertFalse(f(0, 50, 0, 0, self.monitors))

    def test_adjacent_monitor_is_passable_but_gap_is_edge(self):
        f = self.edge.outward_attempt
        self.assertFalse(f(99, 50, 8, 0, self.monitors))
        self.assertFalse(f(100, 50, -8, 0, self.monitors))
        self.assertTrue(f(99, 10, 8, 0, self.monitors))

    def test_negative_origin_and_stacked_monitors(self):
        monitors = [(-100, 0, 100, 100), (-100, -100, 100, 100)]
        self.assertFalse(self.edge.outward_attempt(-50, 0, 0, -3, monitors))
        self.assertTrue(self.edge.outward_attempt(-100, 50, -2, 0, monitors))

    def test_sparse_raw_valuator_mask(self):
        self.assertEqual((3.0, 0.0), self.edge.motion_axes(bytes([5]), [3., 99.]))
        self.assertEqual((0.0, -2.0), self.edge.motion_axes(bytes([2]), [-2.]))


class SpeechTests(unittest.TestCase):
    def setUp(self):
        self.speech = helper("fala")

    def test_identifies_only_reader_playback(self):
        f = self.speech.is_reader_stream
        self.assertTrue(f({"properties": {"application.name": "speech-dispatcher"}}))
        self.assertTrue(f({"properties": {"application.process.binary": "orca"}}))
        self.assertTrue(f({"properties": {"application.name": "Speech Dispatcher"}}))
        self.assertFalse(f({"properties": {"application.name": "Digital Acess", "media.name": "orca.wav"}}))
        self.assertFalse(f({"properties": {"application.name": "Firefox"}}))

    def test_pcm_rms_checks_amplitude_including_negative_samples(self):
        self.assertEqual(0, self.speech.pcm_rms(b"\0" * 640))
        self.assertAlmostEqual(.5, self.speech.pcm_rms(struct.pack("<hh", 16384, -16384)), places=4)
        self.assertEqual(0, self.speech.pcm_rms(b""))

    def test_silence_grace_and_fail_open(self):
        state = self.speech.SpeechState(grace=.25)
        self.assertEqual("SILENCIO", state.update(1.0))
        self.assertEqual("FALA", state.update(1.1, True))
        self.assertIsNone(state.update(1.3))
        self.assertEqual("SILENCIO", state.update(1.36))
        self.assertEqual("FALA", state.update(2., True))
        self.assertEqual("SILENCIO", state.update(2.01, available=False))

    def test_monitor_source_matches_playback_sink(self):
        sinks = [{"index": 7, "monitor_source": 8}]
        sources = [{"index": 8, "name": "test.monitor"}]
        self.assertEqual("test.monitor", self.speech.monitor_source(7, sinks, sources))
        self.assertIsNone(self.speech.monitor_source(12, sinks, sources))
        self.assertEqual("test.monitor", self.speech.monitor_source(
            7, [{"index": 7, "monitor_source": "test.monitor"}], sources))


@unittest.skipUnless(os.environ.get('RUN_PULSE_INTEGRATION') == '1', 'requires PulseAudio/PipeWire-Pulse')
class NativeSpeechTests(unittest.TestCase):
    def test_reader_stream_audio_and_silence(self):
        import math
        import tempfile
        subprocess.run(['pactl', 'info'], stdout=subprocess.DEVNULL, check=True, timeout=3)
        with tempfile.TemporaryFile() as tone:
            tone.write(b''.join(struct.pack('<h', int(4000*math.sin(2*math.pi*440*i/16000))) for i in range(64000)))
            tone.seek(0)
            observer = subprocess.Popen([sys.executable, str(ROOT/'fala.py')], stdout=subprocess.PIPE, stderr=subprocess.PIPE)
            playback = None
            try:
                self.assertTrue(select.select([observer.stdout], [], [], 3)[0])
                self.assertEqual(b'SILENCIO\n', observer.stdout.readline())
                playback = subprocess.Popen(['paplay','--raw','--format=s16le','--rate=16000','--channels=1',
                                             '--property=application.name=speech-dispatcher'], stdin=tone, stderr=subprocess.PIPE)
                self.assertTrue(select.select([observer.stdout], [], [], 5)[0], 'reader audio was not detected')
                self.assertEqual(b'FALA\n', observer.stdout.readline())
                playback.wait(timeout=8)
                self.assertTrue(select.select([observer.stdout], [], [], 3)[0], 'silence did not release gating')
                self.assertEqual(b'SILENCIO\n', observer.stdout.readline())
            finally:
                if playback and playback.poll() is None: playback.terminate(); playback.wait(timeout=3)
                if playback and playback.stderr: playback.stderr.close()
                observer.terminate(); observer.communicate(timeout=3)


@unittest.skipUnless(os.environ.get("RUN_X11_INTEGRATION") == "1", "set RUN_X11_INTEGRATION=1 for Xvfb/XTest")
class NativeEdgeTests(unittest.TestCase):
    def test_real_raw_motion_at_edge_and_inward_release(self):
        if not shutil.which("Xvfb") or not ctypes.util.find_library("Xtst"):
            self.skipTest("requires Xvfb and libXtst")
        # Loopback TCP also works when WSLg owns the read-only /tmp/.X11-unix.
        server = subprocess.Popen(["Xvfb", "-displayfd", "1", "-screen", "0", "800x600x24",
                                   "-nolisten", "unix", "-listen", "tcp", "-ac"],
                                  stdout=subprocess.PIPE, stderr=subprocess.DEVNULL)
        observer = None
        connection = None
        previous_display = os.environ.get("DISPLAY")
        try:
            self.assertTrue(select.select([server.stdout], [], [], 4)[0], "Xvfb failed to start")
            display_number = server.stdout.readline().decode().strip()
            self.assertTrue(display_number, "Xvfb exited without a display")
            display = "localhost:" + display_number
            os.environ["DISPLAY"] = display
            env = dict(os.environ, DISPLAY=display, XDG_SESSION_TYPE="x11", GDK_BACKEND="x11")
            env.pop("WAYLAND_DISPLAY", None)
            observer = subprocess.Popen([sys.executable, str(ROOT / "borda.py")], env=env,
                                        stdout=subprocess.PIPE, stderr=subprocess.PIPE)
            connection = helper("borda").XInput()
            xtst = ctypes.CDLL(ctypes.util.find_library("Xtst"))
            xtst.XTestFakeMotionEvent.argtypes = [ctypes.c_void_p, ctypes.c_int, ctypes.c_int,
                                                  ctypes.c_int, ctypes.c_ulong]
            xtst.XTestFakeRelativeMotionEvent.argtypes = [ctypes.c_void_p, ctypes.c_int,
                                                          ctypes.c_int, ctypes.c_ulong]
            time.sleep(.5)
            self.assertIsNone(observer.poll(), observer.stderr.read().decode() if observer.poll() is not None else "")
            xtst.XTestFakeMotionEvent(connection.display, -1, 0, 300, 0)
            connection.x.XFlush(connection.display)
            time.sleep(.2)
            # Drain positioning events before testing an outward attempt.
            while select.select([observer.stdout], [], [], 0)[0]:
                os.read(observer.stdout.fileno(), 4096)
            xtst.XTestFakeRelativeMotionEvent(connection.display, -20, 0, 0)
            connection.x.XFlush(connection.display)
            self.assertTrue(select.select([observer.stdout], [], [], 2)[0], "no raw outward edge event")
            self.assertEqual(b"LIMITE\n", observer.stdout.readline())
            time.sleep(.15)
            xtst.XTestFakeRelativeMotionEvent(connection.display, 20, 0, 0)
            connection.x.XFlush(connection.display)
            self.assertFalse(select.select([observer.stdout], [], [], .25)[0], "inward motion raised edge alert")
        finally:
            if connection:
                connection.close()
            if previous_display is None:
                os.environ.pop("DISPLAY", None)
            else:
                os.environ["DISPLAY"] = previous_display
            for process in (observer, server):
                if process:
                    process.terminate()
                    try:
                        process.wait(timeout=2)
                    except subprocess.TimeoutExpired:
                        process.kill()
                        process.wait(timeout=2)
                    if process.stdout:
                        process.stdout.close()
                    if process.stderr:
                        process.stderr.close()


if __name__ == "__main__":
    unittest.main()
