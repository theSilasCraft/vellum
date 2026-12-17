package dev.vellum;

/**
 * Minimal logger for old Minecraft versions whose compile classpath has no SLF4J. Implements the
 * small {@code {}}-placeholder subset used by Vellum and the platform layer.
 */
public final class VellumLog {

    private final String name;

    public VellumLog(String name) {
        this.name = name;
    }

    public void info(String message, Object... args) {
        log("INFO", message, args);
    }

    public void warn(String message, Object... args) {
        log("WARN", message, args);
    }

    private void log(String level, String message, Object... args) {
        StringBuilder out = new StringBuilder();
        int arg = 0;
        int i = 0;
        if (message != null) {
            while (i < message.length()) {
                int hit = message.indexOf("{}", i);
                if (hit < 0) {
                    out.append(message.substring(i));
                    break;
                }
                out.append(message, i, hit);
                if (args != null && arg < args.length) {
                    out.append(String.valueOf(args[arg++]));
                } else {
                    out.append("{}");
                }
                i = hit + 2;
            }
        }
        String line = "[" + name + "/" + level + "] " + out;
        if ("WARN".equals(level)) {
            System.err.println(line);
        } else {
            System.out.println(line);
        }
        if (args != null) {
            for (int a = arg; a < args.length; a++) {
                if (args[a] instanceof Throwable) {
                    ((Throwable) args[a]).printStackTrace(System.err);
                }
            }
        }
    }
}
