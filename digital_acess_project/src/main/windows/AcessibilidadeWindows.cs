using System;
using System.Collections.Concurrent;
using System.Collections.Generic;
using System.Diagnostics;
using System.Runtime.InteropServices;
using System.Threading;
using System.Windows;
using System.Windows.Automation;
using System.Windows.Forms;

internal static class AcessibilidadeWindows
{
    private static bool Diagnostic;
    private static bool Metadata;
    private const uint HotkeyMessage = 0x0312;
    private const uint CommandMessage = 0x8001;
    private const uint ControlAltNoRepeat = 0x4003;
    private static readonly ConcurrentQueue<string> Commands = new ConcurrentQueue<string>();

    [STAThread]
    private static int Main(string[] args)
    {
        if (args.Length != 1) return 2;
        if (args[0] == "fala") return FalaLeitorWindows.Run();
        if (args[0] == "elementos" || args[0] == "elementos2" || args[0] == "diagnostico")
        {
            int result = 0;
            var worker = new Thread(() => { result = RunElements(args[0]); });
            worker.SetApartmentState(ApartmentState.MTA);
            worker.Start(); worker.Join();
            return result;
        }
        if (args[0] == "borda")
        {
            try { SetProcessDpiAwarenessContext(new IntPtr(-4)); }
            catch (EntryPointNotFoundException) { SetProcessDPIAware(); }
            using (var window = new RawMouseWindow()) Application.Run();
            return 0;
        }
        if (args[0] != "atalho") return 2;
        return RunHotkeys();
    }

    private static int RunElements(string mode)
    {
            Diagnostic = mode == "diagnostico";
            Metadata = mode == "elementos2";
            try { SetProcessDpiAwarenessContext(new IntPtr(-4)); }
            catch (EntryPointNotFoundException) { SetProcessDPIAware(); }
            string command;
            while ((command = Console.ReadLine()) != null)
            {
                var parts = command.Split(' ');
                uint ownPid;
                if (!uint.TryParse(parts[0], out ownPid)) return 2;
                NativePoint point;
                if (parts.Length == 3 && int.TryParse(parts[1], out point.X)
                    && int.TryParse(parts[2], out point.Y))
                    Console.WriteLine(Identify(ownPid, point));
                else
                    Console.WriteLine(GetPhysicalCursorPos(out point) ? Identify(ownPid, point) : "NEUTRO");
            }
            return 0;
        }

    private static string Identify(uint ownPid, NativePoint point)
    {
        // WPF pode alterar o contexto DPI da thread ao inicializar o cliente antigo.
        try { SetThreadDpiAwarenessContext(new IntPtr(-4)); } catch (EntryPointNotFoundException) { }
        uint pid;
        IntPtr window = WindowFromPoint(point);
        GetWindowThreadProcessId(window, out pid);
        if (pid == ownPid) return CaptionButton(window, point) ?? "SWING";
        string native = UiaNativa.Identificar(point.X, point.Y, Metadata, Diagnostic);
        if (native != null) return native;
        try
        {
            var element = AutomationElement.FromPoint(new Point(point.X, point.Y));
            string image = null;
            var hit = element;
            for (int depth = 0; element != null && depth < 20; depth++)
            {
                var current = element.Current;
                var type = current.ControlType;
                if (Diagnostic) Console.Error.WriteLine("UIA profundidade=" + depth
                    + " tipo=" + type.ProgrammaticName + " classe=" + current.ClassName
                    + " habilitado=" + current.IsEnabled + " oculto=" + current.IsOffscreen
                    + " area=" + current.BoundingRectangle);
                string category = Category(element, type, current.IsEnabled);
                if (category != null && current.IsEnabled && !current.IsOffscreen
                    && current.BoundingRectangle.Contains(new Point(point.X, point.Y)))
                {
                    string result = IdentifyElement(element, category, point, pid);
                    if (category != "IMAGEM") return result;
                    if (image == null) image = result;
                }
                if (type == ControlType.Window || type == ControlType.Document) break;
                element = TreeWalker.RawViewWalker.GetParent(element);
            }
            if (hit != null)
            {
                string descendant = IdentifyDescendant(hit, point, pid);
                if (descendant != null) return descendant;
            }
            if (image != null) return image;
        }
        catch (ElementNotAvailableException) { if (Diagnostic) Console.Error.WriteLine("UIA controle removido."); }
        catch (COMException e) { if (Diagnostic) Console.Error.WriteLine("UIA falhou HRESULT=" + e.ErrorCode); }
        catch (InvalidOperationException) { if (Diagnostic) Console.Error.WriteLine("UIA consulta invalida."); }
        catch (UnauthorizedAccessException) { if (Diagnostic) Console.Error.WriteLine("UIA acesso negado."); }
        catch (System.ComponentModel.Win32Exception e) { if (Diagnostic) Console.Error.WriteLine("UIA erro Win32=" + e.NativeErrorCode); }
        string caption = CaptionButton(window, point);
        string legacy = caption == null && pid != ownPid ? IdentifyLegacy(point, window) : null;
        return caption ?? legacy ?? (pid == ownPid ? "SWING" : "NEUTRO");
    }

    private static string IdentifyLegacy(NativePoint point, IntPtr window)
    {
        Accessibility.IAccessible element;
        object child;
        if (window == IntPtr.Zero || AccessibleObjectFromPoint(point, out element, out child) != 0
            || element == null) return null;
        try
        {
            object roleValue = element.get_accRole(child);
            object stateValue = element.get_accState(child);
            if (!(roleValue is int) || !(stateValue is int)) return null;
            var role = (AccessibleRole)(int)roleValue;
            var state = (AccessibleStates)(int)stateValue;
            if ((state & (AccessibleStates.Unavailable | AccessibleStates.Offscreen | AccessibleStates.Invisible)) != 0)
                return null;
            string category;
            switch (role)
            {
                case AccessibleRole.Link: category = "LINK"; break;
                case AccessibleRole.Graphic: category = "IMAGEM"; break;
                case AccessibleRole.Text:
                    if ((state & AccessibleStates.ReadOnly) != 0) return null;
                    category = "CAMPO_TEXTO"; break;
                case AccessibleRole.PushButton:
                case AccessibleRole.CheckButton:
                case AccessibleRole.RadioButton:
                case AccessibleRole.ButtonDropDown:
                case AccessibleRole.ButtonMenu:
                case AccessibleRole.MenuItem:
                case AccessibleRole.PageTab:
                    category = "BOTAO"; break;
                case AccessibleRole.ListItem:
                    if (String.IsNullOrEmpty(element.get_accDefaultAction(child))) return null;
                    category = "BOTAO"; break;
                default: return null;
            }
            int x, y, width, height;
            element.accLocation(out x, out y, out width, out height, child);
            return category + " " + window.ToInt64() + "." + x + "." + y
                + LegacyDetails(element, child, role.ToString());
        }
        catch (COMException) { return null; }
        catch (UnauthorizedAccessException) { return null; }
        catch (ArgumentException) { return null; }
        finally { Marshal.ReleaseComObject(element); }
    }

    private static string IdentifyDescendant(AutomationElement root, NativePoint coordinates, uint pid)
    {
        var point = new Point(coordinates.X, coordinates.Y);
        if (root.Current.ClassName == "Shell_TrayWnd" || root.Current.ClassName == "Shell_SecondaryTrayWnd")
        {
            // No Windows 11, FromPoint pode devolver apenas o painel da barra de tarefas.
            var buttons = root.FindAll(TreeScope.Descendants,
                new PropertyCondition(AutomationElement.ControlTypeProperty, ControlType.Button));
            foreach (AutomationElement button in buttons)
            {
                var properties = button.Current;
                if (properties.IsEnabled && !properties.IsOffscreen && properties.BoundingRectangle.Contains(point))
                    return IdentifyElement(button, "BOTAO", coordinates, pid);
            }
            return null;
        }

        var type = root.Current.ControlType;
        if (type != ControlType.Window && type != ControlType.Pane && type != ControlType.Custom
            && type != ControlType.Document && type != ControlType.TitleBar
            && type != ControlType.List && type != ControlType.Group
            && type != ControlType.DataGrid && type != ControlType.Table) return null;
        if (root.Current.ProcessId == 0 || root.Current.ClassName == "#32769") return null;
        var walk = TreeWalker.RawViewWalker;
        string image = null;
        var parents = new Queue<AutomationElement>();
        var time = Stopwatch.StartNew();
        parents.Enqueue(root);
        int visited = 0;
        while (parents.Count > 0 && time.ElapsedMilliseconds < 65 && visited < 120)
        {
            var candidate = walk.GetFirstChild(parents.Dequeue());
            while (candidate != null && time.ElapsedMilliseconds < 65 && ++visited < 120)
            {
                var properties = candidate.Current;
                if (!properties.IsOffscreen && properties.BoundingRectangle.Contains(point))
                {
                    string category = Category(candidate, properties.ControlType, properties.IsEnabled);
                    if (category != null && category != "IMAGEM")
                        return IdentifyElement(candidate, category, coordinates, pid);
                    if (category == "IMAGEM" && image == null)
                        image = IdentifyElement(candidate, category, coordinates, pid);
                    parents.Enqueue(candidate);
                }
                candidate = walk.GetNextSibling(candidate);
            }
        }
        if (parents.Count > 0 || visited >= 120 || time.ElapsedMilliseconds >= 65)
            Console.Error.WriteLine("Busca de controles limitada por tempo ou quantidade.");
        return image;
    }

    private static string IdentifyElement(AutomationElement element, string category, NativePoint point, uint pid)
    {
        try
        {
            var id = element.GetRuntimeId();
            if (id != null && id.Length > 0) return category + " " + String.Join(".", id)
                + UIADetails(element);
        }
        catch (InvalidOperationException) { }
        catch (COMException) { }
        var bounds = element.Current.BoundingRectangle;
        return category + " " + pid + "." + (bounds.IsEmpty ? point.X : (int)bounds.Left)
            + "." + (bounds.IsEmpty ? point.Y : (int)bounds.Top)
            + UIADetails(element);
    }

    private static string UIADetails(AutomationElement element)
    {
        if (!Metadata) return "";
        try { return Details(element.Current.Name, element.Current.ControlType.ProgrammaticName); }
        catch (ElementNotAvailableException) { return Details("", ""); }
        catch (COMException) { return Details("", ""); }
        catch (InvalidOperationException) { return Details("", ""); }
    }

    private static string LegacyDetails(Accessibility.IAccessible element, object child, string role)
    {
        if (!Metadata) return "";
        try { return Details(element.get_accName(child), role); }
        catch (COMException) { return Details("", role); }
    }

    private static string Details(string name, string role)
    {
        if (!Metadata) return "";
        return "\t" + Convert.ToBase64String(System.Text.Encoding.UTF8.GetBytes(name ?? ""))
            + "\t" + role;
    }

    private static string CaptionButton(IntPtr window, NativePoint point)
    {
        if (window == IntPtr.Zero) return null;
        IntPtr root = GetAncestor(window, 2); // GA_ROOT
        if (root == IntPtr.Zero || !IsWindowEnabled(root)) return null;
        IntPtr location = new IntPtr(unchecked((int)(((uint)point.Y << 16) | ((uint)point.X & 0xffff))));
        UIntPtr result;
        if (SendMessageTimeout(root, 0x0084, UIntPtr.Zero, location, 0x0002, 45, out result) == IntPtr.Zero)
            return null;
        ulong code = result.ToUInt64();
        // HTMINBUTTON, HTMAXBUTTON e HTCLOSE.
        if (code == 8 || code == 9 || code == 20) return "BOTAO " + root.ToInt64() + "." + code
            + Details(code == 8 ? "Minimizar" : code == 9 ? "Maximizar" : "Fechar", "CaptionButton");
        return null;
    }

    private static string Category(AutomationElement element, ControlType type, bool enabled)
    {
        if (!enabled) return null;
        if (type == ControlType.Image) return "IMAGEM";
        if (type == ControlType.Button || type == ControlType.SplitButton
            || type == ControlType.CheckBox || type == ControlType.RadioButton
            || type == ControlType.MenuItem || type == ControlType.TabItem) return "BOTAO";
        if (type == ControlType.Hyperlink) return "LINK";
        if (type == ControlType.Edit || type == ControlType.ComboBox) return "CAMPO_TEXTO";
        object pattern;
        if ((type == ControlType.ListItem || type == ControlType.Custom
            || type == ControlType.DataItem || type == ControlType.Text || type == ControlType.Group
            || type == ControlType.Pane || type == ControlType.TreeItem)
            && (element.TryGetCurrentPattern(InvokePattern.Pattern, out pattern)
                || element.TryGetCurrentPattern(TogglePattern.Pattern, out pattern)
                || element.TryGetCurrentPattern(SelectionItemPattern.Pattern, out pattern)
                || element.TryGetCurrentPattern(ExpandCollapsePattern.Pattern, out pattern)))
            return "BOTAO";
        return null;
    }

    private sealed class RawMouseWindow : NativeWindow, IDisposable
    {
        private const int WmInput = 0x00FF;
        private const int WmClose = 0x0010;
        private const int WmDisplayChange = 0x007E;
        private const uint RidInput = 0x10000003;
        private NativePoint previous;
        private bool hasPrevious;

        internal RawMouseWindow()
        {
            CreateHandle(new CreateParams());
            var device = new RawInputDevice { UsagePage = 1, Usage = 2, Flags = 0x100, Target = Handle };
            if (!RegisterRawInputDevices(new[] { device }, 1, (uint)Marshal.SizeOf(typeof(RawInputDevice))))
                throw new System.ComponentModel.Win32Exception(Marshal.GetLastWin32Error());
            WriteMonitors();
            Console.WriteLine("PRONTO");
            var reader = new Thread(() => { while (Console.ReadLine() != null) { } PostMessage(Handle, WmClose, UIntPtr.Zero, IntPtr.Zero); });
            reader.IsBackground = true;
            reader.Start();
        }

        protected override void WndProc(ref System.Windows.Forms.Message message)
        {
            if (message.Msg == WmInput) ReadMouse(message.LParam);
            if (message.Msg == WmDisplayChange) WriteMonitors();
            if (message.Msg == WmClose) Application.ExitThread();
            base.WndProc(ref message);
        }

        private static void WriteMonitors()
        {
            Console.WriteLine("TELAS");
            EnumDisplayMonitors(IntPtr.Zero, IntPtr.Zero,
                delegate(IntPtr monitor, IntPtr dc, ref NativeRect rect, IntPtr data)
                {
                    Console.WriteLine("T " + rect.Left + " " + rect.Top + " "
                        + (rect.Right - rect.Left) + " " + (rect.Bottom - rect.Top));
                    return true;
                }, IntPtr.Zero);
            Console.WriteLine("FIM");
        }

        private void ReadMouse(IntPtr handle)
        {
            uint size = 0;
            uint headerSize = (uint)Marshal.SizeOf(typeof(RawInputHeader));
            if (GetRawInputData(handle, RidInput, IntPtr.Zero, ref size, headerSize) != 0 || size < headerSize + 20) return;
            IntPtr buffer = Marshal.AllocHGlobal((int)size);
            try
            {
                if (GetRawInputData(handle, RidInput, buffer, ref size, headerSize) == unchecked((uint)-1)) return;
                if (Marshal.ReadInt32(buffer) != 0) return;
                int offset = (int)headerSize;
                if ((Marshal.ReadInt16(buffer, offset) & 1) != 0) return; // dispositivo absoluto
                int dx = Marshal.ReadInt32(buffer, offset + 12);
                int dy = Marshal.ReadInt32(buffer, offset + 16);
                if ((dx | dy) == 0) return;
                NativePoint point;
                if (!GetPhysicalCursorPos(out point)) return;
                if (hasPrevious)
                {
                    // Um eixo bloqueado mantém a mesma coordenada apesar de movimento bruto.
                    if (point.X != previous.X) dx = 0;
                    if (point.Y != previous.Y) dy = 0;
                    if ((dx | dy) != 0) Console.WriteLine("M " + point.X + " " + point.Y + " " + dx + " " + dy);
                }
                previous = point;
                hasPrevious = true;
            }
            finally { Marshal.FreeHGlobal(buffer); }
        }

        public void Dispose() { DestroyHandle(); }
    }

    [StructLayout(LayoutKind.Sequential)]
    private struct RawInputDevice { public ushort UsagePage, Usage; public uint Flags; public IntPtr Target; }
    [StructLayout(LayoutKind.Sequential)]
    private struct RawInputHeader { public uint Type, Size; public IntPtr Device; public UIntPtr WParam; }
    [StructLayout(LayoutKind.Sequential)]
    private struct NativeRect { public int Left, Top, Right, Bottom; }
    private delegate bool MonitorCallback(IntPtr monitor, IntPtr dc, ref NativeRect rect, IntPtr data);

    private static int RunHotkeys()
    {
        uint owner = GetCurrentThreadId();
        Message message;
        PeekMessage(out message, IntPtr.Zero, 0, 0, 0);
        var commands = new Thread(delegate()
        {
            string command;
            while ((command = Console.ReadLine()) != null)
            {
                Commands.Enqueue(command);
                PostThreadMessage(owner, CommandMessage, UIntPtr.Zero, IntPtr.Zero);
            }
            Commands.Enqueue("");
            PostThreadMessage(owner, CommandMessage, UIntPtr.Zero, IntPtr.Zero);
        });
        commands.IsBackground = true;
        commands.Start();

        int activeId = 0;
        char activeLetter = '\0';
        try
        {
            while (GetMessage(out message, IntPtr.Zero, 0, 0) > 0)
            {
                if (message.Id == HotkeyMessage && message.WParam.ToUInt64() == (ulong)activeId)
                    Console.WriteLine("ACIONADO");
                if (message.Id != CommandMessage) continue;
                string letter;
                while (Commands.TryDequeue(out letter))
                {
                    if (letter.Length == 0) return 0;
                    if (letter.Length != 1 || letter[0] < 'A' || letter[0] > 'Z')
                    {
                        Console.WriteLine("ERRO");
                        continue;
                    }
                    if (activeLetter == letter[0])
                    {
                        Console.WriteLine("OK");
                        continue;
                    }
                    int candidateId = activeId == 1 ? 2 : 1;
                    if (!RegisterHotKey(IntPtr.Zero, candidateId, ControlAltNoRepeat, letter[0]))
                    {
                        Console.WriteLine(Marshal.GetLastWin32Error() == 1409 ? "OCUPADO" : "ERRO");
                        continue;
                    }
                    if (activeId != 0) UnregisterHotKey(IntPtr.Zero, activeId);
                    activeId = candidateId;
                    activeLetter = letter[0];
                    Console.WriteLine("OK");
                }
            }
            return 1;
        }
        finally
        {
            if (activeId != 0) UnregisterHotKey(IntPtr.Zero, activeId);
        }
    }

    [StructLayout(LayoutKind.Sequential)]
    private struct NativePoint { public int X, Y; }

    [StructLayout(LayoutKind.Sequential)]
    private struct Message
    {
        public IntPtr Window;
        public uint Id;
        public UIntPtr WParam;
        public IntPtr LParam;
        public uint Time;
        public NativePoint Point;
        public uint Private;
    }

    [DllImport("user32.dll")] private static extern IntPtr SetThreadDpiAwarenessContext(IntPtr context);
    [DllImport("user32.dll")] private static extern bool SetProcessDpiAwarenessContext(IntPtr context);
    [DllImport("user32.dll")] private static extern bool SetProcessDPIAware();
    [DllImport("user32.dll")] private static extern bool GetPhysicalCursorPos(out NativePoint point);
    [DllImport("oleacc.dll")] private static extern int AccessibleObjectFromPoint(NativePoint point,
        [MarshalAs(UnmanagedType.Interface)] out Accessibility.IAccessible element,
        [MarshalAs(UnmanagedType.Struct)] out object child);
    [DllImport("user32.dll")] private static extern bool EnumDisplayMonitors(IntPtr dc, IntPtr clip,
        MonitorCallback callback, IntPtr data);
    [DllImport("user32.dll", SetLastError = true)] private static extern bool RegisterRawInputDevices(RawInputDevice[] devices, uint count, uint size);
    [DllImport("user32.dll", SetLastError = true)] private static extern uint GetRawInputData(IntPtr input, uint command, IntPtr data, ref uint size, uint headerSize);
    [DllImport("user32.dll")] private static extern bool PostMessage(IntPtr window, uint message, UIntPtr wParam, IntPtr lParam);
    [DllImport("user32.dll")] private static extern IntPtr WindowFromPoint(NativePoint point);
    [DllImport("user32.dll")] private static extern IntPtr GetAncestor(IntPtr window, uint flags);
    [DllImport("user32.dll")] private static extern bool IsWindowEnabled(IntPtr window);
    [DllImport("user32.dll")] private static extern IntPtr SendMessageTimeout(IntPtr window, uint msg,
        UIntPtr wParam, IntPtr lParam, uint flags, uint timeout, out UIntPtr result);
    [DllImport("user32.dll")] private static extern uint GetWindowThreadProcessId(IntPtr window, out uint pid);
    [DllImport("kernel32.dll")] private static extern uint GetCurrentThreadId();
    [DllImport("user32.dll", SetLastError = true)]
    private static extern bool RegisterHotKey(IntPtr window, int id, uint modifiers, uint key);
    [DllImport("user32.dll")] private static extern bool UnregisterHotKey(IntPtr window, int id);
    [DllImport("user32.dll")] private static extern int GetMessage(out Message message, IntPtr window, uint min, uint max);
    [DllImport("user32.dll")]
    private static extern bool PeekMessage(out Message message, IntPtr window, uint min, uint max, uint remove);
    [DllImport("user32.dll")]
    private static extern bool PostThreadMessage(uint thread, uint message, UIntPtr wParam, IntPtr lParam);
}
