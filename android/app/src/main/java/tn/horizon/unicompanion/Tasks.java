package tn.horizon.unicompanion;

import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;

/**
 * Runs network and database work off the main thread, then hands the result back on it,
 * unless the screen that asked has been destroyed meanwhile.
 */
public final class Tasks {
    public interface Work<T> {
        T run() throws Exception;
    }

    public interface Done<T> {
        void accept(T value);
    }

    public interface Failed {
        void accept(Exception error);
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private Tasks() {
    }

    public static <T> void run(LifecycleOwner owner, CompanionApp app, Work<T> work, Done<T> done, Failed failed) {
        app.executor().execute(() -> {
            T value;
            try {
                value = work.run();
            } catch (Exception e) {
                MAIN.post(() -> {
                    if (alive(owner)) {
                        failed.accept(e);
                    }
                });
                return;
            }
            MAIN.post(() -> {
                if (alive(owner)) {
                    done.accept(value);
                }
            });
        });
    }

    private static boolean alive(LifecycleOwner owner) {
        return owner.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.CREATED);
    }
}
