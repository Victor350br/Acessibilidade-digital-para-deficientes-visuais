import os
from pathlib import Path
import subprocess
import unittest

ROOT = Path(__file__).resolve().parents[4]

class LauncherTests(unittest.TestCase):
    def run_shell(self, command, **settings):
        env = dict(os.environ)
        for key in ('ALSA_CONFIG_PATH', 'ACESSIBILIDADE_ALSA_CONFIG', 'ACESSIBILIDADE_SESSAO', 'XDG_SESSION_TYPE', 'WAYLAND_DISPLAY', 'WSL_DISTRO_NAME'):
            env.pop(key, None)
        env.update(settings)
        return subprocess.run(['bash', '-c', 'source "$1/Iniciar.sh"; '+command, 'test', str(ROOT)],
                              env=env, capture_output=True, text=True, timeout=8)

    def test_wslg_is_not_a_full_wayland_desktop(self):
        result = self.run_shell('classificar_sessao', WSL_DISTRO_NAME='Ubuntu', WAYLAND_DISPLAY='wayland-0', DISPLAY=':0')
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertEqual('wslg', result.stdout.strip())

    def test_explicit_x11_has_priority_over_inherited_wayland_variable(self):
        result = self.run_shell('classificar_sessao', XDG_SESSION_TYPE='x11', WAYLAND_DISPLAY='wayland-0', DISPLAY=':99')
        self.assertEqual('x11', result.stdout.strip())

    def test_native_wayland(self):
        self.assertEqual('wayland', self.run_shell('classificar_sessao', XDG_SESSION_TYPE='wayland', DISPLAY=':0').stdout.strip())

    def test_preserves_explicit_alsa(self):
        result = self.run_shell('preparar_audio; printf "%s" "$ALSA_CONFIG_PATH"', ALSA_CONFIG_PATH='/custom/alsa.conf')
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertEqual('/custom/alsa.conf', result.stdout)

    def test_invalid_explicit_audio_file_fails_before_java(self):
        result = self.run_shell('preparar_audio', ACESSIBILIDADE_ALSA_CONFIG='/nonexistent/alsa.conf')
        self.assertNotEqual(0, result.returncode)
        self.assertIn('não encontrado', result.stderr)
