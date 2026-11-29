#!/usr/bin/env python3
"""Observe XInput2 raw motion; never grab, warp or constrain the pointer.

Protocol: LIMITE\n on an actual outward attempt, diagnostics only on stderr.
Requires python3-gi, gir1.2-gtk-3.0, libX11 and libXi, in an X11 session.
"""
import ctypes as C
import ctypes.util
import os
import select
import signal
import sys
import time


def outward_attempt(x, y, dx, dy, monitors):
    def contains(px, py):
        return any(mx <= px < mx + w and my <= py < my + h
                   for mx, my, w, h in monitors)

    for mx, my, w, h in monitors:
        if mx <= x < mx + w and my <= y < my + h:
            if dx < 0 and x == mx and not contains(x - 1, y):
                return True
            if dx > 0 and x == mx + w - 1 and not contains(x + 1, y):
                return True
            if dy < 0 and y == my and not contains(x, y - 1):
                return True
            if dy > 0 and y == my + h - 1 and not contains(x, y + 1):
                return True
    return False


def motion_axes(mask, values):
    axes = [0.0, 0.0]
    offset = 0
    for byte_index, byte in enumerate(mask):
        for bit in range(8):
            if byte & (1 << bit):
                axis = byte_index * 8 + bit
                if axis < 2:
                    axes[axis] = values[offset]
                offset += 1
    return tuple(axes)


class Cookie(C.Structure):
    _fields_ = [("type", C.c_int), ("serial", C.c_ulong),
                ("send_event", C.c_int), ("display", C.c_void_p),
                ("extension", C.c_int), ("evtype", C.c_int),
                ("cookie", C.c_uint), ("data", C.c_void_p)]


class Event(C.Union):
    _fields_ = [("cookie", Cookie), ("pad", C.c_long * 24)]


class Valuators(C.Structure):
    _fields_ = [("mask_len", C.c_int), ("mask", C.POINTER(C.c_ubyte)),
                ("values", C.POINTER(C.c_double))]


class RawEvent(C.Structure):
    _fields_ = [("type", C.c_int), ("serial", C.c_ulong),
                ("send_event", C.c_int), ("display", C.c_void_p),
                ("extension", C.c_int), ("evtype", C.c_int),
                ("time", C.c_ulong), ("deviceid", C.c_int),
                ("sourceid", C.c_int), ("detail", C.c_int),
                ("flags", C.c_int), ("valuators", Valuators),
                ("raw_values", C.POINTER(C.c_double))]


class EventMask(C.Structure):
    _fields_ = [("deviceid", C.c_int), ("mask_len", C.c_int),
                ("mask", C.POINTER(C.c_ubyte))]


class XInput:
    def __init__(self):
        self.display = None
        self.x = C.CDLL(ctypes.util.find_library("X11") or "libX11.so.6")
        self.xi = C.CDLL(ctypes.util.find_library("Xi") or "libXi.so.6")
        signatures = {
            "XOpenDisplay": ([C.c_char_p], C.c_void_p),
            "XDefaultRootWindow": ([C.c_void_p], C.c_ulong),
            "XConnectionNumber": ([C.c_void_p], C.c_int),
            "XPending": ([C.c_void_p], C.c_int),
            "XNextEvent": ([C.c_void_p, C.POINTER(Event)], C.c_int),
            "XGetEventData": ([C.c_void_p, C.POINTER(Cookie)], C.c_int),
            "XFreeEventData": ([C.c_void_p, C.POINTER(Cookie)], None),
            "XCloseDisplay": ([C.c_void_p], C.c_int),
            "XFlush": ([C.c_void_p], C.c_int),
            "XQueryExtension": ([C.c_void_p, C.c_char_p, C.POINTER(C.c_int),
                                  C.POINTER(C.c_int), C.POINTER(C.c_int)], C.c_int),
            "XQueryPointer": ([C.c_void_p, C.c_ulong, C.POINTER(C.c_ulong),
                                C.POINTER(C.c_ulong), C.POINTER(C.c_int),
                                C.POINTER(C.c_int), C.POINTER(C.c_int),
                                C.POINTER(C.c_int), C.POINTER(C.c_uint)], C.c_int),
        }
        for name, (args, result) in signatures.items():
            fn = getattr(self.x, name)
            fn.argtypes, fn.restype = args, result
        self.xi.XIQueryVersion.argtypes = [C.c_void_p, C.POINTER(C.c_int), C.POINTER(C.c_int)]
        self.xi.XIQueryVersion.restype = C.c_int
        self.xi.XISelectEvents.argtypes = [C.c_void_p, C.c_ulong, C.POINTER(EventMask), C.c_int]
        self.xi.XISelectEvents.restype = C.c_int
        self.display = self.x.XOpenDisplay(None)
        if not self.display:
            raise RuntimeError("não foi possível abrir DISPLAY X11")
        try:
            self.opcode = C.c_int()
            first, error = C.c_int(), C.c_int()
            if not self.x.XQueryExtension(self.display, b"XInputExtension", C.byref(self.opcode),
                                         C.byref(first), C.byref(error)):
                raise RuntimeError("extensão XInput indisponível")
            major, minor = C.c_int(2), C.c_int(0)
            if self.xi.XIQueryVersion(self.display, C.byref(major), C.byref(minor)) != 0:
                raise RuntimeError("XInput2 indisponível")
            self.root = self.x.XDefaultRootWindow(self.display)
            mask = (C.c_ubyte * 3)(0, 0, 2)  # XI_RawMotion = 17
            selection = EventMask(1, 3, mask)  # XIAllMasterDevices
            if self.xi.XISelectEvents(self.display, self.root, C.byref(selection), 1) != 0:
                raise RuntimeError("não foi possível observar XInput2")
            self.x.XFlush(self.display)
        except BaseException:
            self.close()
            raise

    def close(self):
        if self.display:
            self.x.XCloseDisplay(self.display)
            self.display = None

    def pointer(self):
        root, child = C.c_ulong(), C.c_ulong()
        x, y, wx, wy = (C.c_int() for _ in range(4))
        state = C.c_uint()
        if self.x.XQueryPointer(self.display, self.root, C.byref(root), C.byref(child),
                               C.byref(x), C.byref(y), C.byref(wx), C.byref(wy), C.byref(state)):
            return x.value, y.value
        return None

    def motions(self):
        while self.x.XPending(self.display):
            event = Event()
            self.x.XNextEvent(self.display, C.byref(event))
            cookie = event.cookie
            if cookie.type != 35 or cookie.extension != self.opcode.value or cookie.evtype != 17:
                continue
            if not self.x.XGetEventData(self.display, C.byref(cookie)):
                continue
            try:
                raw = C.cast(cookie.data, C.POINTER(RawEvent)).contents
                mask = bytes(raw.valuators.mask[:raw.valuators.mask_len])
                yield motion_axes(mask, raw.raw_values)
            finally:
                self.x.XFreeEventData(self.display, C.byref(cookie))


def main():
    session = os.environ.get('ACESSIBILIDADE_SESSAO')
    if session is None:
        session = ('x11' if os.environ.get('XDG_SESSION_TYPE', '').lower() == 'x11'
                   else 'wayland' if os.environ.get('WAYLAND_DISPLAY') or os.environ.get('XDG_SESSION_TYPE') == 'wayland' else 'x11')
    if session != 'x11':
        raise RuntimeError("Wayland não permite observar bordas globais; use uma sessão X11")
    import gi
    gi.require_version("Gdk", "3.0")
    from gi.repository import Gdk, GLib
    display = Gdk.Display.get_default()
    if display is None or "X11" not in type(display).__name__:
        raise RuntimeError("é necessária uma sessão GDK X11")
    observer = XInput()
    stopped = False

    def stop(_signum, _frame):
        nonlocal stopped
        stopped = True

    for sig in (signal.SIGTERM, signal.SIGINT):
        signal.signal(sig, stop)
    last_limit = -1.0
    try:
        while not stopped:
            context = GLib.MainContext.default()
            while context.pending():
                context.iteration(False)
            monitors = []
            for index in range(display.get_n_monitors()):
                monitor = display.get_monitor(index)
                geometry = monitor.get_geometry()
                scale = monitor.get_scale_factor()
                monitors.append((geometry.x * scale, geometry.y * scale,
                                 geometry.width * scale, geometry.height * scale))
            for dx, dy in observer.motions():
                pointer = observer.pointer()
                now = time.monotonic()
                if pointer and outward_attempt(*pointer, dx, dy, monitors) and now - last_limit >= .12:
                    print("LIMITE", flush=True)
                    last_limit = now
            select.select([observer.x.XConnectionNumber(observer.display)], [], [], .04)
    finally:
        observer.close()


if __name__ == "__main__":
    try:
        main()
    except BrokenPipeError:
        pass
    except (ImportError, ValueError, OSError, RuntimeError) as exc:
        print("borda: " + str(exc), file=sys.stderr, flush=True)
        sys.exit(2)
