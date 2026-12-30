using System;
using System.IO;
using System.Reflection;
using System.Windows.Forms;
using Microsoft.Win32;

internal static class Setup
{
    private const string Version = "1.0.0";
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

        foreach (string file in Files)
        {
            string path = Path.Combine(directory, file);
            using (Stream input = Assembly.GetExecutingAssembly().GetManifestResourceStream(file))
            {
                if (input == null) throw new InvalidDataException("Falta el recurso " + file);
                using (var output = new FileStream(path, FileMode.Create, FileAccess.Write, FileShare.None))
                    input.CopyTo(output);
            }
        }
    }

    private static void Shortcut(Environment.SpecialFolder destination, string directory)
    {
        string exe = Path.Combine(directory, "MarkFlow.exe");
        string link = Path.Combine(Environment.GetFolderPath(destination), "MarkFlow.lnk");
        dynamic shell = Activator.CreateInstance(Type.GetTypeFromProgID("WScript.Shell"));
        dynamic shortcut = shell.CreateShortcut(link);
        if (File.Exists(link) && !String.Equals(shortcut.TargetPath, exe, StringComparison.OrdinalIgnoreCase))
        {
            link = Path.Combine(Environment.GetFolderPath(destination), "MarkFlow " + Version + ".lnk");
            if (File.Exists(link)) return;
            shortcut = shell.CreateShortcut(link);
        }
        shortcut.TargetPath = exe;
        shortcut.WorkingDirectory = directory;
        shortcut.IconLocation = Path.Combine(directory, "MarkFlow.ico") + ",0";
        shortcut.Description = "MarkFlow | Markdown y texto";
        shortcut.Save();
    }

    [STAThread]
    private static void Main()
    {
        string directory = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
            "Programs", "MarkFlow");
        try
        {
            InstallFiles(directory);
            Shortcut(Environment.SpecialFolder.DesktopDirectory, directory);
            Shortcut(Environment.SpecialFolder.Programs, directory);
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
                "Abre MarkFlow desde el menú Inicio. Necesitas Java 21 o posterior y MarkItDown. " +
                "Si el conversor no se detecta, elige markitdown.exe en Configuración.",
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
