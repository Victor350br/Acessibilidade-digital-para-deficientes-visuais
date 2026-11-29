using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Runtime.InteropServices;
using System.Text;
using NativeUIA;

// Consulta a API COM atual do Windows. Não solicita elevação nem executa ações.
internal static class UiaNativa
{
    private static IUIAutomation client;

    internal static string Identificar(int x, int y, bool metadata, bool diagnostic)
    {
        var owned = new List<object>();
        try
        {
            if (client == null)
                client = (IUIAutomation)Activator.CreateInstance(Type.GetTypeFromCLSID(
                    new Guid("E22AD333-B25F-460C-83D0-0581107395C9")));
            var walker = client.RawViewWalker;
            owned.Add(walker);
            var hit = client.ElementFromPoint(new tagPOINT { x = x, y = y });
            owned.Add(hit);
            var element = hit;
            string image = null;
            for (int depth = 0; element != null && depth < 20; depth++)
            {
                if (diagnostic) Console.Error.WriteLine("UIA nativa tipo=" + element.CurrentControlType
                    + " classe=" + element.CurrentClassName);
                if (Contains(element, x, y))
                {
                    string category = Category(element);
                    if (category != null)
                    {
                        string result = Result(element, category, metadata);
                        if (category != "IMAGEM") return result;
                        if (image == null) image = result;
                    }
                }
                if (element.CurrentControlType == 50032 || element.CurrentControlType == 50030) break;
                element = walker.GetParentElement(element);
                owned.Add(element);
            }
            // FromPoint pode retornar um contêiner em interfaces XAML.
            var queue = new Queue<IUIAutomationElement>();
            if (hit != null) queue.Enqueue(hit);
            var clock = Stopwatch.StartNew();
            int visited = 0;
            while (queue.Count > 0 && clock.ElapsedMilliseconds < 65 && visited < 120)
            {
                var child = walker.GetFirstChildElement(queue.Dequeue());
                owned.Add(child);
                while (child != null && clock.ElapsedMilliseconds < 65 && visited++ < 120)
                {
                    if (Contains(child, x, y))
                    {
                        string category = Category(child);
                        if (category != null && category != "IMAGEM") return Result(child, category, metadata);
                        if (category == "IMAGEM" && image == null) image = Result(child, category, metadata);
                        queue.Enqueue(child);
                    }
                    child = walker.GetNextSiblingElement(child);
                    owned.Add(child);
                }
            }
            if (diagnostic && (queue.Count > 0 || visited >= 120 || clock.ElapsedMilliseconds >= 65))
                Console.Error.WriteLine("UIA nativa: limite de busca atingido.");
            // O provedor nativo respondeu: área sem controle acionável permanece neutra.
            return image ?? (hit != null && !String.IsNullOrEmpty(hit.CurrentFrameworkId) && hit.CurrentFrameworkId != "Win32" ? "NEUTRO" : null);
        }
        catch (COMException e)
        {
            if (diagnostic) Console.Error.WriteLine("UIA nativa HRESULT=" + e.ErrorCode);
            return null;
        }
        catch (UnauthorizedAccessException)
        {
            if (diagnostic) Console.Error.WriteLine("UIA nativa acesso negado.");
            return null;
        }
        finally
        {
            for (int i = owned.Count - 1; i >= 0; i--)
                if (owned[i] != null && Marshal.IsComObject(owned[i]))
                    try { Marshal.ReleaseComObject(owned[i]); }
                    catch (InvalidComObjectException) { }
        }
    }

    private static bool Contains(IUIAutomationElement element, int x, int y)
    {
        if (element.CurrentIsOffscreen != 0 || element.CurrentIsEnabled == 0) return false;
        var area = element.CurrentBoundingRectangle;
        return area.left <= x && x < area.right && area.top <= y && y < area.bottom;
    }

    private static bool Available(IUIAutomationElement element, int property)
    {
        object value = element.GetCurrentPropertyValue(property);
        return value is bool && (bool)value;
    }

    private static string Category(IUIAutomationElement element)
    {
        int type = element.CurrentControlType;
        switch (type)
        {
            case 50000: case 50002: case 50003: case 50011: case 50013:
            case 50016: case 50031: return "BOTAO";
            case 50005: return "LINK";
            case 50004: case 50001: return "CAMPO_TEXTO";
            case 50006: return "IMAGEM";
        }
        if (type == 50007 || type == 50024 || type == 50025 || type == 50020
            || type == 50026 || type == 50033 || type == 50029)
        {
            // IsInvoke/Toggle/SelectionItem/ExpandCollapsePatternAvailable.
            if (Available(element, 30031) || Available(element, 30041)
                || Available(element, 30036) || Available(element, 30028))
                return "BOTAO";
        }
        return null;
    }

    private static string Result(IUIAutomationElement element, string category, bool metadata)
    {
        int[] id = element.GetRuntimeId();
        string identity;
        if (id != null && id.Length > 0) identity = String.Join(".", id);
        else
        {
            var area = element.CurrentBoundingRectangle;
            identity = element.CurrentProcessId + "." + area.left + "." + area.top;
        }
        string result = category + " " + identity;
        if (!metadata) return result;
        string name = "", role = "";
        try { name = element.CurrentName ?? ""; role = element.CurrentLocalizedControlType ?? ""; }
        catch (COMException) { }
        return result + "\t" + Convert.ToBase64String(Encoding.UTF8.GetBytes(name)) + "\t" + role;
    }
}
