using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Runtime.InteropServices;
using System.Threading;

internal static class FalaLeitorWindows
{
    internal static int Run()
    {
        bool running = true;
        var waitForClose = new Thread(() => {
            while (Console.ReadLine() != null) { }
            Volatile.Write(ref running, false);
        });
        waitForClose.IsBackground = true;
        waitForClose.Start();

        var devices = (Devices)(new DeviceEnumerator());
        var sessions = new List<AudioMeter>();
        var clock = Stopwatch.StartNew();
        long refreshAt = 200;
        long quietAt = 0;
        bool speaking = false;
        try
        {
            LoadMeters(devices, sessions);
            Console.WriteLine("PRONTO");
            while (Volatile.Read(ref running))
            {
                long now = clock.ElapsedMilliseconds;
                if (now >= refreshAt)
                {
                    foreach (var meter in sessions) Marshal.ReleaseComObject(meter);
                    sessions.Clear();
                    LoadMeters(devices, sessions);
                    refreshAt = now + 200;
                }
                foreach (var meter in sessions)
                {
                    float peak;
                    if (meter.GetPeakValue(out peak) >= 0 && peak >= 0.008f) quietAt = now + 260;
                }
                bool audible = now < quietAt;
                if (audible != speaking)
                {
                    speaking = audible;
                    Console.WriteLine(speaking ? "FALA" : "SILENCIO");
                }
                Thread.Sleep(18);
            }
            return 0;
        }
        finally
        {
            foreach (var meter in sessions) Marshal.ReleaseComObject(meter);
            Marshal.ReleaseComObject(devices);
        }
    }

    private static void LoadMeters(Devices devices, List<AudioMeter> meters)
    {
        DeviceList active;
        if (devices.EnumAudioEndpoints(0, 1, out active) < 0) return;
        try
        {
            uint count;
            if (active.GetCount(out count) < 0) return;
            for (uint i = 0; i < count; i++)
            {
                Device output;
                if (active.Item(i, out output) < 0) continue;
                try { LoadDevice(output, meters); }
                finally { Marshal.ReleaseComObject(output); }
            }
        }
        finally { Marshal.ReleaseComObject(active); }
    }

    private static void LoadDevice(Device output, List<AudioMeter> meters)
    {
        Guid iid = typeof(SessionManager).GUID;
        object instance;
        if (output.Activate(ref iid, 23, IntPtr.Zero, out instance) < 0) return;
        var manager = (SessionManager)instance;
        try
        {
            SessionList sessions;
            if (manager.GetSessionEnumerator(out sessions) < 0) return;
            try
            {
                int count;
                if (sessions.GetCount(out count) < 0) return;
                for (int i = 0; i < count; i++)
                {
                    object session;
                    if (sessions.GetSession(i, out session) < 0) continue;
                    var control = session as SessionControl;
                    var meter = session as AudioMeter;
                    int pid;
                    if (control != null && meter != null && control.GetProcessId(out pid) >= 0 && IsReader(pid))
                        meters.Add(meter);
                    else
                        Marshal.ReleaseComObject(session);
                }
            }
            finally { Marshal.ReleaseComObject(sessions); }
        }
        finally { Marshal.ReleaseComObject(manager); }
    }

    private static bool IsReader(int pid)
    {
        if (pid <= 0) return false;
        try
        {
            using (var process = Process.GetProcessById(pid))
            {
                string name = process.ProcessName.ToLowerInvariant();
                return name == "nvda" || name.StartsWith("nvda_slave") || name == "jfw"
                    || name == "jaws" || name.StartsWith("fssynth") || name == "fsvoicemanager";
            }
        }
        catch (ArgumentException) { return false; }
        catch (InvalidOperationException) { return false; }
        catch (System.ComponentModel.Win32Exception) { return false; }
    }

    [ComImport, Guid("BCDE0395-E52F-467C-8E3D-C4579291692E")]
    private class DeviceEnumerator {}
    [ComImport, InterfaceType(ComInterfaceType.InterfaceIsIUnknown), Guid("A95664D2-9614-4F35-A746-DE8DB63617E6")]
    private interface Devices
    {
        [PreserveSig] int EnumAudioEndpoints(int flow, uint state, out DeviceList list);
    }
    [ComImport, InterfaceType(ComInterfaceType.InterfaceIsIUnknown), Guid("0BD7A1BE-7A1A-44DB-8397-CC5392387B5E")]
    private interface DeviceList
    {
        [PreserveSig] int GetCount(out uint count);
        [PreserveSig] int Item(uint index, out Device device);
    }
    [ComImport, InterfaceType(ComInterfaceType.InterfaceIsIUnknown), Guid("D666063F-1587-4E43-81F1-B948E807363F")]
    private interface Device
    {
        [PreserveSig] int Activate(ref Guid iid, uint context, IntPtr parameters,
            [MarshalAs(UnmanagedType.IUnknown)] out object instance);
    }
    [ComImport, InterfaceType(ComInterfaceType.InterfaceIsIUnknown), Guid("77AA99A0-1BD6-484F-8BC7-2C654C9A9B6F")]
    private interface SessionManager
    {
        void GetAudioSessionControl();
        void GetSimpleAudioVolume();
        [PreserveSig] int GetSessionEnumerator(out SessionList sessions);
    }
    [ComImport, InterfaceType(ComInterfaceType.InterfaceIsIUnknown), Guid("E2F5BB11-0570-40CA-ACDD-3AA01277DEE8")]
    private interface SessionList
    {
        [PreserveSig] int GetCount(out int count);
        [PreserveSig] int GetSession(int index, [MarshalAs(UnmanagedType.IUnknown)] out object session);
    }
    [ComImport, InterfaceType(ComInterfaceType.InterfaceIsIUnknown), Guid("BFB7FF88-7239-4FC9-8FA2-07C950BE9C6D")]
    private interface SessionControl
    {
        void GetState();
        void GetDisplayName();
        void SetDisplayName();
        void GetIconPath();
        void SetIconPath();
        void GetGroupingParam();
        void SetGroupingParam();
        void RegisterAudioSessionNotification();
        void UnregisterAudioSessionNotification();
        void GetSessionIdentifier();
        void GetSessionInstanceIdentifier();
        [PreserveSig] int GetProcessId(out int pid);
    }
    [ComImport, InterfaceType(ComInterfaceType.InterfaceIsIUnknown), Guid("C02216F6-8C67-4B5B-9D00-D008E73E0064")]
    private interface AudioMeter
    {
        [PreserveSig] int GetPeakValue(out float value);
    }
}
