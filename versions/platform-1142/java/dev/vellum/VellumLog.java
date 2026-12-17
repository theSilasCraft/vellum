package dev.vellum;

/**
 * Tiny self-contained logger for Minecraft 1.14. Fabric Loader's slf4j bridge is not on the 1.14
 * compile classpath, so the platform keeps its own {@code {}} placeholder formatter.
 */
public final class VellumLog {

    private final String name;

    public VellumLog(String name) {
        this.name = name;
    }

    public void info(String message, Object... args) {
        write("INFO", message, args);
    }

    public void warn(String message, Object... args) {
        write("WARN", message, args);
    }

    private void write(String level, String message, Object... args) {
        StringBuilder out = new StringBuilder();
        out.append('[').append(name).append("] ").append(level).append(": ");
        int start = 0;
        if (message != null) {
            if (args != null) {
                for (Object arg : args) {
                    int mark = message.indexOf("{}", start);
                    if (mark < 0) {
                        break;
                    }
                    out.append(message, start, mark).append(String.valueOf(arg));
                    start = mark + 2;
                }
            }
            out.append(message, start, message.length());
        }
        System.out.println(out.toString());
    }
}
