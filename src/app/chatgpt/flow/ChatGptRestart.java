package app.chatgpt.flow;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

final class ChatGptRestart {
    static final String PACKAGE = "com.openai.chatgpt";
    private static final int PER_USER_RANGE = 100_000;

    enum Result { STOPPED, NO_ROOT, DENIED, STOP_FAILED, TIMED_OUT, INTERRUPTED }

    static Result forceStop(int uid) {
        // The root manager sees a request from this module's package. Only stop the target
        // in the Android user that owns the settings activity, including secondary users.
        String command = "[ \"$(id -u)\" = 0 ] || exit 73; "
                + "am force-stop --user " + (uid / PER_USER_RANGE) + " " + PACKAGE + " || exit 74";
        Process process;
        try {
            process = new ProcessBuilder("su", "-c", command).redirectErrorStream(true).start();
        } catch (IOException | SecurityException error) {
            return Result.NO_ROOT;
        }
        try {
            if (!process.waitFor(60, TimeUnit.SECONDS)) return Result.TIMED_OUT;
            switch (process.exitValue()) {
                case 0: return Result.STOPPED;
                case 74: return Result.STOP_FAILED;
                default: return Result.DENIED;
            }
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            return Result.INTERRUPTED;
        } finally {
            if (process.isAlive()) process.destroyForcibly();
            try { process.getInputStream().close(); } catch (IOException ignored) {}
        }
    }
}
