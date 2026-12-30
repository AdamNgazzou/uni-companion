package tn.horizon.unicompanion.app;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;

import tn.horizon.unicompanion.data.ApiException;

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
                if (!alive(owner)) {
                    return;
                }
                try {
                    done.accept(value);
                } catch (RuntimeException unexpected) {
                    // A response of an unexpected shape (null, an array…) is shown as an error.
                    failed.accept(new ApiException(502, "invalid_response"));
                }
            });
        });
    }

    private static boolean alive(LifecycleOwner owner) {
        return owner.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.CREATED);
    }
}
