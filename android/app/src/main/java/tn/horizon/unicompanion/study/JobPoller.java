package tn.horizon.unicompanion.study;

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

import tn.horizon.unicompanion.model.Study;

/**
 * jobPoller() in api/polling.ts: reads a study job every 2.5 s while it runs, backs off after
 * errors (at most five), and stops when the screen is not visible.
 */
public final class JobPoller {
    public interface Listener {
        void onJob(Study.Job job);

        void onError(Exception error);
    }

    private final BaseActivity activity;
    private final String jobId;
    private final Listener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int generation;
    private int failures;

    JobPoller(BaseActivity activity, String jobId, Listener listener) {
        this.activity = activity;
        this.jobId = jobId;
        this.listener = listener;
    }

    public void start() {
        stop();
        failures = 0;
        poll(generation);
    }

    public void stop() {
        generation++;
        handler.removeCallbacksAndMessages(null);
    }

    private void poll(int current) {
        if (current != generation) {
            return;
        }
        activity.load(() -> activity.repository().get("/study-jobs/" + jobId), result -> {
            if (current != generation) {
                return;
            }
            Study.Job job = new Study.Job(result.object());
            if (result.offline) {
                // A saved copy can't tell whether the session finished: show it, and say so.
                listener.onJob(job);
                listener.onError(new tn.horizon.unicompanion.data.OfflineException("offline", null));
                return;
            }
            failures = 0;
            listener.onJob(job);
            if (Study.pending(job.state)) {
                handler.postDelayed(() -> poll(current), 2500);
            }
        }, error -> {
            if (current != generation) {
                return;
            }
            listener.onError(error);
            failures++;
            // After five failures the screen shows Reconnect (JobActivity.onError).
            if (failures < 5) {
                handler.postDelayed(() -> poll(current), Math.min(30000, 3000L << failures));
            }
        });
    }
}
