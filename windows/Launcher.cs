using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.Windows.Forms;

internal static class Launcher
{
    private static IEnumerable<string> Candidates()
    {
        string home = Environment.GetEnvironmentVariable("JAVA_HOME");
        if (!String.IsNullOrEmpty(home)) yield return Path.Combine(home, "bin", "javaw.exe");
        string java = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles), "Java");
        if (Directory.Exists(java))
        {
            foreach (string path in Directory.GetDirectories(java, "jdk-*"))
                yield return Path.Combine(path, "bin", "javaw.exe");
        }
        foreach (string directory in Environment.GetEnvironmentVariable("PATH").Split(';'))
            if (!String.IsNullOrWhiteSpace(directory)) yield return Path.Combine(directory.Trim('"'), "javaw.exe");
    }

    private static bool Compatible(string path)
    {
        if (!File.Exists(path)) return false;
        string release = Path.Combine(Path.GetDirectoryName(Path.GetDirectoryName(path)), "release");
        if (!File.Exists(release)) return true;
        foreach (string line in File.ReadLines(release))
        {
            if (!line.StartsWith("JAVA_VERSION=")) continue;
            int version;
            return Int32.TryParse(line.Split('"')[1].Split('.')[0], out version) && version >= 21;
        }
        return false;
    }

    [STAThread]
    private static void Main()
    {
        string root = AppDomain.CurrentDomain.BaseDirectory;
        string jar = Path.Combine(root, "MarkFlow.jar");
        if (!File.Exists(jar))
        {
            MessageBox.Show("Falta MarkFlow.jar. Vuelve a compilar el proyecto o restaura el archivo junto a MarkFlow.exe.", "MarkFlow");
            return;
        }
        foreach (string java in Candidates())
        {
            try
            {
                if (!Compatible(java)) continue;
                var options = new ProcessStartInfo(java, "-Xms16m -XX:TieredStopAtLevel=1 -jar \"" + jar + "\"");
                options.UseShellExecute = false;
                options.CreateNoWindow = true;
                options.WorkingDirectory = root;
                using (Process process = Process.Start(options))
                {
                    if (!process.WaitForExit(1500) || process.ExitCode == 0) return;
                }
            }
            catch (Exception) { }
        }
        MessageBox.Show("MarkFlow necesita Java 21 o posterior. Instala un JDK de 64 bits y configura JAVA_HOME o añade su carpeta bin a PATH.", "MarkFlow");
    }
}
