using System;
using System.IO;
using System.Reflection;
using System.Text.RegularExpressions;
using System.Windows.Forms;
using Microsoft.Win32;

internal static class Setup
{
    private const string Version = "1.1.0";
    private const string RegistryPath = @"Software\Microsoft\Windows\CurrentVersion\Uninstall\MarkFlow";
    private static readonly string[] Files = {
        "MarkFlow.exe", "MarkFlow.jar", "MarkFlow.ico", "LICENSE", "THIRD-PARTY-NOTICES.md", "Uninstall.cmd"
    };

    internal static void InstallFiles(string directory)
    {
        Directory.CreateDirectory(directory);
        if (Directory.GetFileSystemEntries(directory).Length > 0 &&
            !File.Exists(Path.Combine(directory, "Uninstall.cmd")))
            throw new IOException("La carpeta de instalación ya contiene otros archivos.");

        // Comprueba los bloqueos antes de reemplazar ningún archivo de la instalación anterior.
        foreach (string file in Files)
        {
            string path = Path.Combine(directory, file);
            if (File.Exists(path))
                using (File.Open(path, FileMode.Open, FileAccess.ReadWrite, FileShare.None)) { }
        }

        foreach (string file in Files)
        {
            string path = Path.Combine(directory, file);
            string temp = path + "." + Guid.NewGuid().ToString("N") + ".tmp";
            try
            {
                using (Stream input = Assembly.GetExecutingAssembly().GetManifestResourceStream(file))
                {
                    if (input == null) throw new InvalidDataException("Falta el recurso " + file);
                    using (var output = new FileStream(temp, FileMode.CreateNew, FileAccess.Write, FileShare.None))
                        input.CopyTo(output);
                }
                if (File.Exists(path)) File.Replace(temp, path, null);
                else File.Move(temp, path);
            }
            finally
            {
                if (File.Exists(temp)) File.Delete(temp);
            }
        }
    }

    private static bool IsMarkFlow(dynamic shortcut, string exe)
    {
        string target = shortcut.TargetPath;
        if (String.Equals(target, exe, StringComparison.OrdinalIgnoreCase)) return true;
        string description = shortcut.Description;
        return String.Equals(Path.GetFileName(target), "MarkFlow.exe", StringComparison.OrdinalIgnoreCase)
            && description.StartsWith("MarkFlow | ", StringComparison.Ordinal)
            && File.Exists(Path.Combine(Path.GetDirectoryName(target), "MarkFlow.jar"));
    }

    private static void InstallShortcut(string directory, string desktop, string programs)
    {
        string exe = Path.Combine(directory, "MarkFlow.exe");
        string link = Path.Combine(desktop, "MarkFlow.lnk");
        dynamic shell = Activator.CreateInstance(Type.GetTypeFromProgID("WScript.Shell"));
        dynamic shortcut = shell.CreateShortcut(link);
        if (File.Exists(link) && !IsMarkFlow(shortcut, exe))
            throw new IOException("Ya existe un acceso directo de otra aplicación llamado MarkFlow.");

        shortcut.TargetPath = exe;
        shortcut.WorkingDirectory = directory;
        shortcut.IconLocation = Path.Combine(directory, "MarkFlow.ico") + ",0";
        shortcut.Description = "MarkFlow | Documentos, audio y video";
        shortcut.Save();

        foreach (string folder in new[] { desktop, programs })
        {
            foreach (string other in Directory.GetFiles(folder, "MarkFlow*.lnk"))
            {
                if (String.Equals(other, link, StringComparison.OrdinalIgnoreCase)) continue;
                if (!Regex.IsMatch(Path.GetFileName(other), @"^MarkFlow(?: v?\d+(?:\.\d+){1,2})?\.lnk$", RegexOptions.IgnoreCase))
                    continue;
                if (IsMarkFlow(shell.CreateShortcut(other), exe)) File.Delete(other);
            }
        }
    }

    [STAThread]
    private static void Main()
    {
        string directory = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
            "Programs", "MarkFlow");
        try
        {
            InstallFiles(directory);
            InstallShortcut(directory, Environment.GetFolderPath(Environment.SpecialFolder.DesktopDirectory),
                Environment.GetFolderPath(Environment.SpecialFolder.Programs));
            using (RegistryKey key = Registry.CurrentUser.CreateSubKey(RegistryPath))
            {
                key.SetValue("DisplayName", "MarkFlow");
                key.SetValue("DisplayVersion", Version);
                key.SetValue("Publisher", "Edison Johab Fuel Casagallo");
                key.SetValue("DisplayIcon", Path.Combine(directory, "MarkFlow.exe"));
                key.SetValue("InstallLocation", directory);
                key.SetValue("UninstallString", "cmd.exe /d /c \"\"" + Path.Combine(directory, "Uninstall.cmd") + "\"\"");
                key.SetValue("NoModify", 1);
                key.SetValue("NoRepair", 1);
            }
            MessageBox.Show("MarkFlow " + Version + " instalado para el usuario actual.\n\n" +
                "Abre MarkFlow desde el escritorio. Necesitas Java 21 o posterior. " +
                "En Configuración puedes indicar las rutas de MarkItDown, Whisper.cpp, sus modelos y FFmpeg.",
                "MarkFlow", MessageBoxButtons.OK, MessageBoxIcon.Information);
        }
        catch (Exception ex)
        {
            MessageBox.Show("No se pudo instalar MarkFlow. Cierra la aplicación y comprueba los permisos.\n" +
                ex.Message, "MarkFlow", MessageBoxButtons.OK, MessageBoxIcon.Error);
            Environment.ExitCode = 1;
        }
    }
}
