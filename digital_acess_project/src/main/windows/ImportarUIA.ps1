param([Parameter(Mandatory=$true)][string]$Destino)
$ErrorActionPreference = 'Stop'
$fonte = @'
using System;
using System.Reflection;
using System.Runtime.InteropServices;
public sealed class ImportadorUIA : ITypeLibImporterNotifySink {
    [DllImport("oleaut32.dll", CharSet=CharSet.Unicode, PreserveSig=false)]
    private static extern void LoadTypeLibEx(string path, int mode,
        [MarshalAs(UnmanagedType.Interface)] out object library);
    public void ReportEvent(ImporterEventKind kind, int code, string message) {}
    public Assembly ResolveRef(object library) { throw new NotSupportedException("Referencia COM inesperada."); }
    public static void Importar(string output) {
        object library;
        LoadTypeLibEx(System.IO.Path.Combine(Environment.SystemDirectory, "UIAutomationCore.dll"), 2, out library);
        try {
            var builder = new TypeLibConverter().ConvertTypeLibToAssembly(library, output,
                TypeLibImporterFlags.None, new ImportadorUIA(), null, null, "NativeUIA", null);
            builder.Save(System.IO.Path.GetFileName(output));
        } finally { Marshal.ReleaseComObject(library); }
    }
}
'@
Add-Type -TypeDefinition $fonte
[ImportadorUIA]::Importar([IO.Path]::GetFullPath($Destino))
