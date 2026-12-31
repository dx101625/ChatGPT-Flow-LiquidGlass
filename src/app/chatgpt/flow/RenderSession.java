package app.chatgpt.flow;

import java.lang.ref.WeakReference;

/** Pausing stops frame updates; it must not switch cached controls back to stock paints. */
public final class RenderSession {
    private WeakReference<Object> owner = new WeakReference<>(null);
    private boolean resumed;
    private long generation;

    /** The Activity hook and application callback can report the same transition. */
    public boolean resume(Object activity) {
        if (activity == null || (resumed && owner.get() == activity)) return false;
        owner = new WeakReference<>(activity);
        resumed = true;
        generation++;
        return true;
    }

    public boolean pause() {
        if (!resumed) return false;
        resumed = false;
        generation++;
        return true;
    }

    public void destroy() {
        resumed = false;
        owner.clear();
        generation++;
    }

    public boolean isResumed() {
        return resumed && owner.get() != null;
    }

    public boolean visualsAllowed(boolean enabled, boolean feature, boolean versionOk) {
        return enabled && feature && versionOk && owner.get() != null;
    }

    public boolean featureAllowed(boolean feature, boolean versionOk) {
        return feature && versionOk && owner.get() != null;
    }

    public long newRefresh() {
        return ++generation;
    }

    public boolean current(long ticket) {
        return isResumed() && generation == ticket;
    }
}
