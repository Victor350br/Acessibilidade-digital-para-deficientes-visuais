#!/usr/bin/python3
"""AT-SPI hit testing. stdin: absolute screen x y; stdout: one ASCII result.

Requires python3-gi, gir1.2-atspi-2.0 and an accessible desktop session bus.
No synthetic input, screenshots or credentials are collected.
"""
import base64
import hashlib
import os
import sys
import time


class Detector:
    MAX_NODES = 160
    MAX_DEPTH = 32
    BUDGET_SECONDS = 0.65

    def __init__(self, api, desktop=None):
        self.api = api
        self.desktop = desktop
        self.deadline = 0
        self.remaining = 0

    def tick(self):
        self.remaining -= 1
        if self.remaining < 0 or time.monotonic() > self.deadline:
            raise TimeoutError('AT-SPI: limite de consulta atingido')

    def state(self, node, name):
        state = getattr(self.api.StateType, name, None)
        return state is not None and node.get_state_set().contains(state)

    def valid(self, node):
        return self.state(node, 'SHOWING') and not self.state(node, 'DEFUNCT')

    def classify(self, node):
        role = node.get_role()
        roles = self.api.Role
        # GtkLinkButton reports PUSH_BUTTON but implements HyperlinkImpl.
        hyperlink = getattr(node, 'get_hyperlink', None)
        if hyperlink is not None and hyperlink() is not None:
            return 'LINK'
        for kind, names in (
            ('BOTAO', ('PUSH_BUTTON', 'TOGGLE_BUTTON', 'CHECK_BOX', 'RADIO_BUTTON',
                       'MENU_ITEM', 'CHECK_MENU_ITEM', 'RADIO_MENU_ITEM')),
            ('LINK', ('LINK',)),
            ('CAMPO_TEXTO', ('ENTRY', 'PASSWORD_TEXT', 'COMBO_BOX')),
            ('IMAGEM', ('IMAGE', 'ICON')),
        ):
            if any(role == getattr(roles, name, None) for name in names):
                return kind
        if role == getattr(roles, 'TEXT', None) and self.state(node, 'EDITABLE'):
            return 'CAMPO_TEXTO'
        return None

    def hit(self, frame, x, y):
        seen = set()

        def visit(node, depth):
            self.tick()
            if node is None or node in seen or depth >= self.MAX_DEPTH or not self.valid(node):
                return None
            seen.add(node)
            component = node.get_component_iface()
            inside = False
            if component is not None:
                inside = component.contains(x, y, self.api.CoordType.SCREEN)
                if not inside:
                    extents = component.get_extents(self.api.CoordType.SCREEN)
                    # Java ATK exposes an unmeasured frame (-1 dimensions),
                    # while its root pane and controls have valid screen bounds.
                    if extents.width > 0 and extents.height > 0:
                        return None
                if inside:
                    child = component.get_accessible_at_point(x, y, self.api.CoordType.SCREEN)
                    if child is not None and child != node:
                        found = visit(child, depth + 1)
                        if found is not None:
                            return found
            for index in reversed(range(min(node.get_child_count(), self.MAX_NODES))):
                found = visit(node.get_child_at_index(index), depth + 1)
                if found is not None:
                    return found
            return node if inside else None

        return visit(frame, 0)

    def select(self, node):
        image, interactive, seen = None, None, set()
        for _ in range(self.MAX_DEPTH):
            if node is None or node in seen:
                break
            self.tick()
            seen.add(node)
            role = node.get_role()
            if role in (getattr(self.api.Role, 'APPLICATION', None),
                        getattr(self.api.Role, 'DESKTOP_FRAME', None)):
                break
            if not self.valid(node):
                return None
            kind = self.classify(node)
            # A disabled interactive ancestor also disables its decorative children.
            if kind is not None:
                if not self.state(node, 'ENABLED'):
                    return None
                if kind == 'IMAGEM':
                    if image is None: image = (kind, node)
                elif interactive is None:
                    interactive = (kind, node)
            node = node.get_parent()
        return interactive or image

    def encode(self, kind, node):
        # Toolkit IDs may be absent or duplicated; include the ancestry and PID.
        path, current, seen = [], node, set()
        for _ in range(self.MAX_DEPTH):
            if current is None or current in seen:
                break
            self.tick()
            seen.add(current)
            path.append(str(current.get_index_in_parent()))
            current = current.get_parent()
        identity = '{}:{}:{}'.format(node.get_process_id(), node.get_accessible_id() or '', '/'.join(path))
        identity = hashlib.sha256(identity.encode('utf-8')).hexdigest()[:24]
        name = base64.b64encode((node.get_name() or '').encode('utf-8')).decode('ascii')
        role = (node.get_role_name() or '').replace('\t', ' ').replace('\r', ' ').replace('\n', ' ')
        # Java's helper reader uses ASCII. Role names from AT-SPI are canonical English.
        role = role.encode('ascii', 'replace').decode('ascii')
        return '{} atspi:{}\t{}\t{}'.format(kind, identity, name, role)

    def detect(self, x, y):
        self.deadline = time.monotonic() + self.BUDGET_SECONDS
        self.remaining = self.MAX_NODES
        try:
            desktop = self.desktop if self.desktop is not None else self.api.get_desktop(0)
            if desktop is None: return 'NEUTRO'
            frames = []
            for app_index in range(min(desktop.get_child_count(), self.MAX_NODES)):
                self.tick()
                try:
                    app = desktop.get_child_at_index(app_index)
                    for frame_index in range(min(app.get_child_count(), self.MAX_NODES)):
                        self.tick()
                        frame = app.get_child_at_index(frame_index)
                        if frame is not None and self.valid(frame):
                            frames.append((self.state(frame, 'ACTIVE'), frame))
                except TimeoutError:
                    raise
                except Exception:
                    continue  # An application can disappear while enumerating the desktop.
            # Active windows are preferred; reverse registration is the best fallback
            # available when a toolkit does not expose the X11 stacking order.
            frames.reverse()
            frames.sort(key=lambda item: item[0], reverse=True)
            for _, frame in frames:
                try:
                    hit = self.hit(frame, x, y)
                    if hit is not None:
                        selected = self.select(hit)
                        # A neutral front window must not expose a control behind it.
                        return self.encode(*selected) if selected else 'NEUTRO'
                except TimeoutError:
                    raise
                except Exception:
                    continue
        except Exception as error:
            print('AT-SPI: {}'.format(error), file=sys.stderr, flush=True)
        return 'NEUTRO'


def main():
    session = os.environ.get('ACESSIBILIDADE_SESSAO')
    if session is None:
        session = ('x11' if os.environ.get('XDG_SESSION_TYPE', '').lower() == 'x11'
                   else 'wayland' if os.environ.get('WAYLAND_DISPLAY') or os.environ.get('XDG_SESSION_TYPE') == 'wayland' else 'x11')
    if session != 'x11':
        print('AT-SPI: detecção por coordenadas indisponível no Wayland; use uma sessão X11.',
              file=sys.stderr, flush=True)
        return 1
    try:
        import gi
        gi.require_version('Atspi', '2.0')
        from gi.repository import Atspi, GLib
        Atspi.init()
        Atspi.set_timeout(100, 100)
        detector = Detector(Atspi)
    except Exception as error:
        print('AT-SPI indisponível: {}. Instale python3-gi e gir1.2-atspi-2.0.'.format(error),
              file=sys.stderr, flush=True)
        return 1
    try:
        for request in sys.stdin:
            try:
                # Dispatch cache invalidations without running an unbounded event loop.
                context = GLib.MainContext.default()
                for _ in range(64):
                    if not context.pending(): break
                    context.iteration(False)
                coordinates = request.split()
                if len(coordinates) != 2: raise ValueError('esperado x y')
                x, y = map(int, coordinates)
                if not (-2147483648 <= x <= 2147483647 and -2147483648 <= y <= 2147483647):
                    raise ValueError('coordenadas fora do intervalo')
                response = detector.detect(x, y)
            except Exception as error:
                print('AT-SPI: requisição inválida: {}'.format(error), file=sys.stderr, flush=True)
                response = 'NEUTRO'
            print(response, flush=True)
    finally:
        Atspi.exit()
    return 0


if __name__ == '__main__':
    sys.exit(main())
