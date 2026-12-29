package tn.horizon.unicompanion;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import tn.horizon.unicompanion.ui.FieldView;
import tn.horizon.unicompanion.ui.Ui;

/** CourseScreen in features/courses.tsx, with the course app's audio, video and PDF manual. */
public class CourseActivity extends BaseActivity {
    private CompanionDb database;
    private long courseId = -1;
    private MediaPlayer player;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_course);
        if (!readSession()) {
            return;
        }
        courseId = getIntent().getLongExtra(Session.COURSE_ID, -1);
        database = new CompanionDb(this);
        Models.Course course = database.course(courseId, userId);
        if (course == null) {
            finish();
            return;
        }
        Ui.hero(findViewById(R.id.hero), course.title, getString(R.string.course_curated_subtitle), false);
        ((TextView) findViewById(R.id.description)).setText(course.description);
        ((TextView) findViewById(R.id.section_resources)).setText(R.string.resources);
        ((TextView) findViewById(R.id.section_discussion)).setText(R.string.discussion);
        setTitle(course.title);
        bindEnroll();
        bindMaterials();
        findViewById(R.id.send).setOnClickListener(view -> sendPost());
        reloadPosts();
    }

    private void bindEnroll() {
        Button enroll = findViewById(R.id.enroll);
        refreshEnrollment(enroll);
        enroll.setOnClickListener(view -> {
            if (!AccessPolicy.canEnroll(role)) {
                return;
            }
            database.enroll(userId, courseId);
            refreshEnrollment(enroll);
        });
    }

    /**
     * Joining opens the resources and discussion, as canRead does in the RN course preview.
     * Administrators read every course without joining.
     */
    private void refreshEnrollment(Button enroll) {
        boolean joined = database.isEnrolled(userId, courseId);
        boolean canRead = joined || AccessPolicy.isAdmin(role);
        enroll.setVisibility(joined ? View.GONE : View.VISIBLE);
        Ui.bindNotice(findViewById(R.id.joined), joined ? getString(R.string.joined_notice) : null,
                Ui.Tone.SUCCESS);
        Ui.header(this, getString(canRead ? R.string.course_space : R.string.explore_course));
        int visibility = canRead ? View.VISIBLE : View.GONE;
        for (int id : new int[] {R.id.section_resources, R.id.materials, R.id.section_discussion,
                R.id.posts, R.id.body, R.id.send}) {
            findViewById(id).setVisibility(visibility);
        }
        if (!canRead) {
            findViewById(R.id.video).setVisibility(View.GONE);
        }
    }

    private void bindMaterials() {
        LinearLayout container = findViewById(R.id.materials);
        container.removeAllViews();
        for (Models.Material material : database.materials(courseId)) {
            Ui.row(container, iconFor(material.kind), getString(labelFor(material.kind)),
                    getString(detailFor(material.kind)), view -> openMaterial(material));
        }
    }

    private static int labelFor(String kind) {
        if ("audio".equals(kind)) {
            return R.string.material_audio;
        }
        if ("video".equals(kind)) {
            return R.string.material_video;
        }
        return R.string.material_pdf;
    }

    private static int detailFor(String kind) {
        if ("audio".equals(kind)) {
            return R.string.material_audio_detail;
        }
        if ("video".equals(kind)) {
            return R.string.material_video_detail;
        }
        return R.string.material_pdf_detail;
    }

    private static int iconFor(String kind) {
        if ("audio".equals(kind)) {
            return R.drawable.ic_headphones;
        }
        if ("video".equals(kind)) {
            return R.drawable.ic_video;
        }
        return R.drawable.ic_file_text;
    }

    private void openMaterial(Models.Material material) {
        if ("audio".equals(material.kind)) {
            playAudio();
        } else if ("video".equals(material.kind)) {
            playVideo();
        } else if ("pdf".equals(material.kind)) {
            openManual();
        }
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
        String uri = "android.resource://" + getPackageName() + "/" + R.raw.intro;
        video.setVideoURI(Uri.parse(uri));
        video.start();
    }

    private void openManual() {
        try {
            File directory = new File(getCacheDir(), "manuals");
            if (!directory.exists() && !directory.mkdirs()) {
                throw new IOException("cache");
            }
            File file = new File(directory, "manual.pdf");
            InputStream input = getAssets().open("manual.pdf");
            FileOutputStream output = new FileOutputStream(file);
            byte[] buffer = new byte[4096];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            output.close();
            input.close();
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".files", file);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/pdf");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, getString(R.string.open_manual)));
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, R.string.manual_missing, Toast.LENGTH_LONG).show();
        } catch (IOException exception) {
            Toast.makeText(this, R.string.manual_missing, Toast.LENGTH_LONG).show();
        }
    }

    private void sendPost() {
        FieldView body = findViewById(R.id.body);
        String text = body.text();
        if (text.isEmpty()) {
            return;
        }
        database.addPost(courseId, userId, text);
        body.setText("");
        reloadPosts();
    }

    private void reloadPosts() {
        LinearLayout list = findViewById(R.id.posts);
        list.removeAllViews();
        List<Models.Post> posts = database.posts(courseId);
        boolean canDelete = AccessPolicy.canModerate(role);
        for (Models.Post post : posts) {
            list.addView(PostViews.inflate(list, post, canDelete, view -> confirmDelete(post.id)));
        }
        if (posts.isEmpty()) {
            Ui.empty(list, getString(R.string.no_posts), getString(R.string.no_posts_body), null, null);
        }
    }

    private void confirmDelete(final long postId) {
        if (!AccessPolicy.canModerate(role)) {
            return;
        }
        new AlertDialog.Builder(this)
                .setMessage(R.string.confirm_delete)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    if (AccessPolicy.canModerate(role)) {
                        database.deletePost(postId);
                        reloadPosts();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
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

    @Override
    protected void onDestroy() {
        releasePlayer();
        if (database != null) {
            database.close();
        }
        super.onDestroy();
    }
}
