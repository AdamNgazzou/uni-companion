package tn.horizon.unicompanion;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import tn.horizon.unicompanion.model.Study;

/**
 * jobPoller() in api/polling.ts: reads a study job every 2.5 s while it runs, backs off after
 * errors (at most five), and stops when the screen is not visible.
 */
final class JobPoller {
    interface Listener {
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

    void start() {
        stop();
        failures = 0;
        poll(generation);
    }

    void stop() {
        generation++;
        handler.removeCallbacksAndMessages(null);
    }

    private void poll(int current) {
        if (current != generation) {
            return;
        }
        activity.load(() -> activity.repository().get("/study-jobs/" + jobId).object(), (JSONObject json) -> {
            if (current != generation) {
                return;
            }
            failures = 0;
            Study.Job job = new Study.Job(json);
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
            if (failures < 5) {
                handler.postDelayed(() -> poll(current), Math.min(30000, 3000L << failures));
            }
        });
    }
}
