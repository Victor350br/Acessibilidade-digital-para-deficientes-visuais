"""Behavior tests with a small AT-SPI tree; no desktop or GI dependency."""
import base64
import importlib.util
from pathlib import Path
from types import SimpleNamespace
import unittest

SOURCE = Path(__file__).parents[2] / 'main/resources/linux/elementos.py'

class Node:
    def __init__(self, role, name='', children=(), enabled=True, showing=True, bounds=(0, 0, 100, 100)):
        self.role, self.name = role, name
        self.children = list(children)
        self.parent = None
        self.bounds = bounds
        self.states = {'ENABLED', 'SHOWING', 'VISIBLE'}
        if not enabled: self.states.remove('ENABLED')
        if not showing: self.states.remove('SHOWING')
        for child in self.children: child.parent = self
    def get_state_set(self): return SimpleNamespace(contains=lambda state: state in self.states)
    def get_role(self): return self.role
    def get_role_name(self): return self.role.lower()
    def get_name(self): return self.name
    def get_parent(self): return self.parent
    def get_index_in_parent(self): return self.parent.children.index(self) if self.parent else 0
    def get_process_id(self): return 42
    def get_accessible_id(self): return ''
    def get_child_count(self): return len(self.children)
    def get_child_at_index(self, index): return self.children[index]
    def get_component_iface(self): return self
    def get_extents(self, _):
        return SimpleNamespace(**dict(zip(('x', 'y', 'width', 'height'), self.bounds)))
    def contains(self, x, y, _):
        left, top, width, height = self.bounds
        return left <= x < left + width and top <= y < top + height
    def get_accessible_at_point(self, x, y, coord):
        return next((child for child in reversed(self.children) if child.contains(x, y, coord)), None)

ROLES = 'PUSH_BUTTON TOGGLE_BUTTON CHECK_BOX RADIO_BUTTON MENU_ITEM CHECK_MENU_ITEM RADIO_MENU_ITEM LINK ENTRY PASSWORD_TEXT TEXT COMBO_BOX IMAGE ICON FRAME APPLICATION DESKTOP_FRAME LABEL PANEL'.split()
API = SimpleNamespace(Role=SimpleNamespace(**{name: name for name in ROLES}),
    StateType=SimpleNamespace(**{name: name for name in ['ENABLED', 'SHOWING', 'VISIBLE', 'EDITABLE', 'ACTIVE', 'DEFUNCT']}),
    CoordType=SimpleNamespace(SCREEN=0))

class DetectorTests(unittest.TestCase):
    def test_unmeasured_java_frame_keeps_measured_child(self):
        button = Node('PUSH_BUTTON', 'Salvar Java', bounds=(10, 10, 200, 50))
        frame = Node('FRAME', children=[button], bounds=(-1, -1, -1, -1))
        import importlib.util
        spec = importlib.util.spec_from_file_location('edge_case_detector', SOURCE)
        module = importlib.util.module_from_spec(spec); spec.loader.exec_module(module)
        detector = module.Detector(API)
        detector.deadline = __import__('time').monotonic() + 1
        detector.remaining = 160
        self.assertIs(button, detector.hit(frame, 15, 15))
    @classmethod
    def setUpClass(cls):
        cls.assert_source = SOURCE.exists()
        if cls.assert_source:
            spec = importlib.util.spec_from_file_location('elementos', SOURCE)
            cls.module = importlib.util.module_from_spec(spec)
            spec.loader.exec_module(cls.module)

    def detect(self, node, x=10, y=10):
        self.assertTrue(self.assert_source, 'Linux detector has not been implemented')
        desktop = Node('DESKTOP_FRAME', children=[Node('APPLICATION', children=[Node('FRAME', children=[node])])])
        return self.module.Detector(API, desktop).detect(x, y)

    def test_button_name_encoded_without_breaking_protocol(self):
        fields = self.detect(Node('PUSH_BUTTON', 'Ação\nprincipal\tç')).split('\t')
        self.assertTrue(fields[0].startswith('BOTAO '))
        self.assertEqual('Ação\nprincipal\tç', base64.b64decode(fields[1]).decode())
        self.assertEqual('push_button', fields[2])

    def test_image_inside_button_prefers_button(self):
        self.assertTrue(self.detect(Node('PUSH_BUTTON', 'Salvar', [Node('IMAGE', 'ícone')])).startswith('BOTAO '))

    def test_standalone_image_is_classified(self):
        self.assertTrue(self.detect(Node('IMAGE', 'Foto')).startswith('IMAGEM '))

    def test_disabled_button_suppresses_nested_image(self):
        self.assertEqual('NEUTRO', self.detect(Node('PUSH_BUTTON', children=[Node('IMAGE')], enabled=False)))

    def test_hidden_control_is_ignored(self):
        self.assertEqual('NEUTRO', self.detect(Node('PUSH_BUTTON', showing=False)))

    def test_read_only_text_is_not_an_editable_field(self):
        self.assertEqual('NEUTRO', self.detect(Node('TEXT', 'Reading')))

    def test_editable_text_is_field(self):
        node = Node('TEXT'); node.states.add('EDITABLE')
        self.assertTrue(self.detect(node).startswith('CAMPO_TEXTO '))

    def test_hyperlink_button_is_link(self):
        node = Node('PUSH_BUTTON')
        node.get_hyperlink = lambda: object()
        self.assertTrue(self.detect(node).startswith('LINK '))

    def test_outside_all_frames_is_neutral(self):
        self.assertEqual('NEUTRO', self.detect(Node('PUSH_BUTTON'), x=200))

    def test_identity_distinguishes_siblings(self):
        left = Node('PUSH_BUTTON', bounds=(0, 0, 50, 100))
        right = Node('PUSH_BUTTON', bounds=(50, 0, 50, 100))
        panel = Node('PANEL', children=[left, right])
        self.assertNotEqual(self.detect(panel, 10).split('\t')[0], self.detect(panel, 60).split('\t')[0])

    def test_cycle_is_bounded(self):
        node = Node('PANEL'); node.children.append(node)
        self.assertEqual('NEUTRO', self.detect(node))

    def test_inaccessible_application_does_not_hide_other_apps(self):
        self.assertTrue(self.assert_source, 'Linux detector has not been implemented')
        bad = Node('APPLICATION')
        bad.get_child_count = lambda: (_ for _ in ()).throw(RuntimeError('provider disappeared'))
        good = Node('APPLICATION', children=[Node('FRAME', children=[Node('LINK', 'site')])])
        desktop = Node('DESKTOP_FRAME', children=[good, bad])
        self.assertTrue(self.module.Detector(API, desktop).detect(10, 10).startswith('LINK '))

# Run with: INTEGRACAO_ATSPI=1 dbus-run-session -- xvfb-run -a /usr/bin/python3 -m unittest ...
import os
import subprocess
import json
import tempfile

@unittest.skipUnless(os.environ.get('INTEGRACAO_ATSPI') == '1', 'requires real X11 + session D-Bus')
class RealAtspiTests(unittest.TestCase):
    @unittest.skipUnless(Path('/usr/share/java/java-atk-wrapper.jar').exists(), 'requires Java ATK wrapper')
    def test_external_swing_via_java_atk_wrapper(self):
        source = '''
import javax.swing.*;
public class ExternalSwingFixture {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("External Swing AT-SPI fixture");
            frame.setLayout(null); frame.setSize(400, 300);
            JButton button = new JButton("Salvar Java");
            button.setBounds(10, 10, 200, 50); frame.add(button);
            JTextField field = new JTextField();
            field.getAccessibleContext().setAccessibleName("Nome Java");
            field.setBounds(10, 80, 200, 50); frame.add(field);
            frame.setVisible(true);
            Timer timer = new Timer(1500, event -> {
                java.awt.Point b = button.getLocationOnScreen(), f = field.getLocationOnScreen();
                System.out.println((b.x+5)+" "+(b.y+5)+" "+(f.x+5)+" "+(f.y+5));
                System.out.flush();
            });
            timer.setRepeats(false); timer.start();
        });
    }
}
'''
        with tempfile.TemporaryDirectory(prefix='atspi-swing-') as directory:
            java = Path(directory) / 'ExternalSwingFixture.java'
            java.write_text(source)
            subprocess.run(['javac', '--release', '21', str(java)], check=True, timeout=15)
            app = subprocess.Popen(['java', '-cp', directory + ':/usr/share/java/java-atk-wrapper.jar',
                '-Djavax.accessibility.assistive_technologies=org.GNOME.Accessibility.AtkWrapper',
                'ExternalSwingFixture'], stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
            try:
                coordinates = app.stdout.readline().split()
                self.assertEqual(4, len(coordinates), 'Swing fixture failed to publish coordinates')
                result = subprocess.run(['/usr/bin/python3', str(SOURCE)],
                    input=' '.join(coordinates[:2])+'\n'+' '.join(coordinates[2:])+'\n',
                    capture_output=True, text=True, timeout=10)
                self.assertEqual(0, result.returncode, result.stderr)
                lines = result.stdout.splitlines()
                self.assertEqual(2, len(lines), (result.stdout, result.stderr))
                self.assertTrue(lines[0].startswith('BOTAO '), (result.stdout, result.stderr))
                self.assertTrue(lines[1].startswith('CAMPO_TEXTO '), (result.stdout, result.stderr))
                print('REAL JAVA ATK:', result.stdout, flush=True)
            finally:
                app.terminate()
                _, diagnostics = app.communicate(timeout=3)
                if diagnostics: print('JAVA ATK diagnostics:', diagnostics, flush=True)

    def test_external_gtk_controls(self):
        fixture = '''
import gi, json
gi.require_version("Gtk", "3.0")
from gi.repository import Gtk, GLib
window = Gtk.Window(title="External AT-SPI integration fixture")
window.set_default_size(500, 420)
fixed = Gtk.Fixed(); window.add(fixed)
widgets = []
button = Gtk.Button(label="Salvar ação"); widgets.append((button, "BOTAO"))
image_button = Gtk.Button(); image_button.add(Gtk.Image.new_from_icon_name("document-save", Gtk.IconSize.BUTTON))
image_button.get_accessible().set_name("Botão com imagem"); widgets.append((image_button,"BOTAO"))
disabled = Gtk.Button(label="Desativado"); disabled.set_sensitive(False); widgets.append((disabled,"NEUTRO"))
entry = Gtk.Entry(); entry.get_accessible().set_name("Nome"); widgets.append((entry,"CAMPO_TEXTO"))
link = Gtk.LinkButton.new_with_label("https://example.org", "Visitar"); widgets.append((link,"LINK"))
label = Gtk.Label(label="Texto comum"); widgets.append((label,"NEUTRO"))
for index,(widget,_) in enumerate(widgets):
    widget.set_size_request(200, 45); fixed.put(widget, 10, index * 55 + 10)
window.show_all()
def ready():
    points=[]
    for widget,kind in widgets:
        x,y=widget.translate_coordinates(window, 5, 5)
        origin=window.get_window().get_origin()
        points.append([x+origin[-2], y+origin[-1], kind])
    print(json.dumps(points), flush=True)
    return False
GLib.timeout_add(700, ready)
Gtk.main()
'''
        env = dict(os.environ, NO_AT_BRIDGE='0', GTK_MODULES='gail:atk-bridge')
        app = subprocess.Popen(['/usr/bin/python3', '-c', fixture], stdout=subprocess.PIPE,
                               stderr=subprocess.PIPE, text=True, env=env)
        helper = None
        try:
            points = json.loads(app.stdout.readline())
            helper = subprocess.Popen(['/usr/bin/python3', str(SOURCE)], stdin=subprocess.PIPE,
                                      stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True, env=env)
            responses, errors = helper.communicate(''.join(f'{x} {y}\n' for x,y,_ in points), timeout=12)
            self.assertEqual(0, helper.returncode, errors)
            lines = responses.splitlines()
            self.assertEqual(len(points), len(lines), (responses, errors))
            for (_, _, expected), response in zip(points, lines):
                self.assertEqual(expected, response.split(' ')[0], (responses, errors))
            print('REAL GTK AT-SPI:', responses, flush=True)
        finally:
            if helper and helper.poll() is None: helper.kill(); helper.wait()
            app.terminate(); app.communicate(timeout=3)


if __name__ == '__main__': unittest.main()
