package tn.horizon.unicompanion.learn;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.content.Intent;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.VideoView;

import org.json.JSONObject;

import tn.horizon.unicompanion.model.Course;
import tn.horizon.unicompanion.model.Material;
import tn.horizon.unicompanion.ui.Ui;

/**
 * CourseScreen in features/courses.tsx. The preview says what the course holds; joining (or
 * being an administrator) opens its resources, grouped by chapter. The demo courses also carry
 * the course app's audio and video.
 */
public class CourseActivity extends BaseActivity {
    private String courseId;
    private MediaPlayer player;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_course);
        if (!readSession()) {
            return;
        }
        courseId = getIntent().getStringExtra(Session.COURSE_ID);
        Ui.header(this, getString(R.string.explore_course));
        findViewById(R.id.enroll).setOnClickListener(v -> join());
        loadPreview();
    }

    private void loadPreview() {
        View state = findViewById(R.id.state);
        Ui.loading(state);
        load(() -> repository().get("/courses/" + courseId + "/preview"), result -> {
            Ui.loaded(state, result.offline);
            showPreview(new Course(result.object()));
        }, error -> Ui.failed(state, Errors.text(this, error), v -> loadPreview()));
    }

    private void showPreview(Course course) {
        findViewById(R.id.content).setVisibility(View.VISIBLE);
        Ui.header(this, getString(course.canRead ? R.string.course_space : R.string.explore_course));
        Ui.hero(findViewById(R.id.hero), course.title, getString(course.curated
                ? R.string.course_curated_subtitle : course.recognized
                ? R.string.recognised_student : R.string.student_course), false);
        TextView description = findViewById(R.id.description);
        description.setText(course.description);
        description.setVisibility(course.description.isEmpty() ? View.GONE : View.VISIBLE);
        findViewById(R.id.join_block).setVisibility(course.canRead ? View.GONE : View.VISIBLE);
        ((TextView) findViewById(R.id.join_hint)).setText(getResources().getQuantityString(
                R.plurals.join_hint, course.materialCount, course.materialCount));

        LinearLayout rows = findViewById(R.id.rows);
        rows.removeAllViews();
        Ui.row(rows, R.drawable.ic_message_circle, getString(R.string.course_discussions),
                getString(R.string.course_discussions_detail), v -> openDiscussion());
        if (AccessPolicy.isAdmin(role) && !course.curated) {
            Ui.row(rows, R.drawable.ic_shield_check, getString(course.recognized
                            ? R.string.remove_recognition : R.string.recognise_course),
                    getString(R.string.recognise_detail), v -> setRecognised(!course.recognized));
        }
        if (course.canRead) {
            if (!account.demo()) {
                Ui.row(rows, R.drawable.ic_code2, getString(R.string.exercises_labs), getString(R.string.exercises_labs_detail),
                        v -> startActivity(new Intent(this, PracticeSetupActivity.class).putExtra(Session.COURSE_ID, courseId)));
                Ui.row(rows, R.drawable.ic_sparkle, getString(R.string.course_tutor), getString(R.string.course_tutor_detail),
                        v -> startActivity(TutorActivity.forScope(this, courseId, null, null)));
            }
            loadDetail();
        }
    }

    private void loadDetail() {
        View state = findViewById(R.id.detail_state);
        Ui.loading(state);
        load(() -> repository().get("/courses/" + courseId), result -> {
            Ui.loaded(state, result.offline);
            showMaterials(new Course(result.object()));
        }, error -> Ui.failed(state, Errors.text(this, error), v -> loadDetail()));
    }

    private void showMaterials(Course course) {
        LinearLayout container = findViewById(R.id.materials);
        container.removeAllViews();
        if (course.materials.isEmpty()) {
            Ui.empty(container, getString(R.string.no_materials), getString(R.string.no_materials_body), null, null);
        }
        for (Course.Group group : course.groups(getString(R.string.other_resources))) {
            Ui.section(container, group.title);
            for (Material material : group.materials) {
                Ui.row(container, iconFor(material), material.title, format(material), action(material));
            }
        }
        findViewById(R.id.footnote).setVisibility(View.VISIBLE);
        if (!account.demo()) {
            Button history = findViewById(R.id.course_history);
            history.setVisibility(View.VISIBLE);
            history.setOnClickListener(v -> startActivity(new Intent(this, HistoryActivity.class)
                    .putExtra(Session.COURSE_ID, courseId)));
        }
    }

    /** resourceFormat() in course-resources.ts, plus the demo's audio and video. */
    private String format(Material material) {
        if (material.audio()) {
            return getString(R.string.material_audio_detail);
        }
        if (material.video()) {
            return getString(R.string.material_video_detail);
        }
        if (!material.pdf()) {
            return getString("text/csv".equals(material.contentType) ? R.string.format_csv : R.string.format_attachment);
        }
        String pages = material.pageCount > 0
                ? getResources().getQuantityString(R.plurals.pages, material.pageCount, material.pageCount) : "";
        return getString(R.string.format_pdf, pages,
                getString(material.indexed ? R.string.ready_for_ai : R.string.indexing_pending));
    }

    private static int iconFor(Material material) {
        if (material.audio()) {
            return R.drawable.ic_headphones;
        }
        if (material.video()) {
            return R.drawable.ic_video;
        }
        return material.pdf() ? R.drawable.ic_file_text : R.drawable.ic_database;
    }

    private View.OnClickListener action(Material material) {
        if (material.audio() && account.demo()) {
            return v -> playAudio();
        }
        if (material.video() && account.demo()) {
            return v -> playVideo();
        }
        if (material.pdf() && material.currentVersionId != null) {
            return v -> startActivity(new Intent(this, MaterialActivity.class)
                    .putExtra(Session.COURSE_ID, courseId)
                    .putExtra(Session.MATERIAL_ID, material.id)
                    .putExtra(Session.VERSION_ID, material.currentVersionId)
                    .putExtra(Session.TITLE, material.title)
                    .putExtra(Session.CHAPTER_ID, material.lessonId == null ? "" : material.lessonId));
        }
        return null;
    }

    private void join() {
        if (!AccessPolicy.canEnroll(role)) {
            return;
        }
        Button enroll = findViewById(R.id.enroll);
        enroll.setEnabled(false);
        load(() -> repository().send("POST", "/courses/" + courseId + "/join", null), result -> {
            enroll.setEnabled(true);
            Ui.bindNotice(findViewById(R.id.joined), getString(R.string.joined_notice), Ui.Tone.SUCCESS);
            loadPreview();
        }, error -> {
            enroll.setEnabled(true);
            Ui.bindNotice(findViewById(R.id.join_error), Errors.text(this, error), Ui.Tone.ERROR);
        });
    }

    private void setRecognised(boolean recognised) {
        if (!AccessPolicy.isAdmin(role)) {
            return;
        }
        load(() -> repository().send("PUT", "/courses/" + courseId + "/recognition",
                new JSONObject().put("recognized", recognised)), result -> loadPreview(),
                error -> Ui.bindNotice(findViewById(R.id.join_error), Errors.text(this, error), Ui.Tone.ERROR));
    }

    private void openDiscussion() {
        startActivity(new Intent(this, MainActivity.class)
                .putExtra(Session.TAB, R.id.tab_discuss)
                .putExtra(Session.COURSE_ID, courseId)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
    }

    private void playAudio() {
        releasePlayer();
        player = MediaPlayer.create(this, R.raw.welcome);
        if (player != null) {
            player.start();
        }
    }

    private void playVideo() {
        VideoView video = findViewById(R.id.video);
        video.setVisibility(View.VISIBLE);
        video.setVideoURI(Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.intro));
        video.start();
    }

    private void releasePlayer() {
        if (player != null) {
            player.release();
            player = null;
        }
    }

    @Override
    protected void onPause() {
        releasePlayer();
        VideoView video = findViewById(R.id.video);
        if (video != null) {
            video.pause();
        }
        super.onPause();
    }
}
