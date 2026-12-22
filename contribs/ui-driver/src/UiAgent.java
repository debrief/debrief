import java.io.*;
import java.lang.instrument.Instrumentation;
import java.net.*;
import java.nio.charset.StandardCharsets;

/**
 * Java agent for exploring and checking the Debrief NG user interface. It answers one-line
 * commands on a loopback port, by running UiProbe inside the workbench's class loader. For test
 * copies only: it is not part of the product.
 */
public class UiAgent {
  public static void premain(final String args, final Instrumentation inst) {
    final int port = args == null || args.isEmpty() ? 9977 : Integer.parseInt(args);
    final Thread t = new Thread(() -> serve(port, inst), "ui-agent");
    t.setDaemon(true);
    t.start();
  }

  private static java.lang.reflect.Method probe;

  private static synchronized java.lang.reflect.Method probe(final Instrumentation inst) throws Exception {
    if (probe == null) {
      ClassLoader parent = null;
      for (final Class<?> c : inst.getAllLoadedClasses()) {
        if (c.getName().equals("org.eclipse.ui.internal.Workbench")) {
          parent = c.getClassLoader();
        }
      }
      if (parent == null) {
        throw new IllegalStateException("the workbench has not started yet");
      }
      // UiProbe is defined afresh here, so that it sees the workbench's SWT
      final URL jar = UiAgent.class.getProtectionDomain().getCodeSource().getLocation();
      final URLClassLoader loader = new URLClassLoader(new URL[] {jar}, parent);
      probe = loader.loadClass("UiProbe").getMethod("run", String.class);
    }
    return probe;
  }

  private static void serve(final int port, final Instrumentation inst) {
    try (ServerSocket server = new ServerSocket(port, 5, InetAddress.getLoopbackAddress())) {
      while (true) {
        answer(server, inst);
      }
    } catch (final IOException e) {
      System.err.println("ui-agent: " + e);
    }
  }

  private static void answer(final ServerSocket server, final Instrumentation inst) throws IOException {
    final Socket client = server.accept();
    try (client) {
      client.setSoTimeout(5000);
      final String line = new BufferedReader(new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8)).readLine();
      client.getOutputStream().write(reply(line, inst).getBytes(StandardCharsets.UTF_8));
    } catch (final IOException e) {
      System.err.println("ui-agent: a client went away: " + e);
    }
  }

  private static String reply(final String line, final Instrumentation inst) {
    try {
      return line == null ? "" : (String) probe(inst).invoke(null, line);
    } catch (final Throwable e) {
      return "ERROR " + (e.getCause() != null ? e.getCause() : e);
    }
  }
}
