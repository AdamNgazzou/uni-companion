package tn.horizon.unicompanion;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class CourseActivity extends BaseActivity {
    private CompanionDb database;
    private long courseId = -1;
    private MediaPlayer player;
    private List<Models.Post> posts = new ArrayList<Models.Post>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_course);
        if (!readSession()) {
            return;
        }
        courseId = getIntent().getLongExtra(Session.COURSE_ID, -1);
        database = new CompanionDb(this);
        Models.Course course = database.course(courseId);
        if (course == null) {
            finish();
            return;
        }
        TextView title = findViewById(R.id.title);
        TextView description = findViewById(R.id.description);
        title.setText(course.title);
        description.setText(course.description);
        setTitle(course.title);
        bindEnroll();
        bindMaterials();
        findViewById(R.id.send).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                sendPost();
            }
        });
        reloadPosts();
    }

    private void bindEnroll() {
        final Button enroll = findViewById(R.id.enroll);
        refreshEnrollLabel(enroll);
        enroll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (!AccessPolicy.canEnroll(role)) {
                    return;
                }
                database.enroll(userId, courseId);
                refreshEnrollLabel(enroll);
            }
        });
    }

    private void refreshEnrollLabel(Button enroll) {
        enroll.setText(database.isEnrolled(userId, courseId) ? R.string.enrolled : R.string.enroll);
    }

    private void bindMaterials() {
        LinearLayout container = findViewById(R.id.materials);
        container.removeAllViews();
        List<Models.Material> materials = database.materials(courseId);
        for (int index = 0; index < materials.size(); index++) {
            final Models.Material material = materials.get(index);
            Button button = (Button) LayoutInflater.from(this).inflate(R.layout.material_button, container, false);
            button.setText(labelFor(material.kind));
            button.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    openMaterial(material);
                }
            });
            container.addView(button);
        }
    }

    private int labelFor(String kind) {
        if ("audio".equals(kind)) {
            return R.string.material_audio;
        }
        if ("video".equals(kind)) {
            return R.string.material_video;
        }
        return R.string.material_pdf;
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
        EditText body = findViewById(R.id.body);
        String text = body.getText().toString().trim();
        if (text.length() == 0) {
            return;
        }
        database.addPost(courseId, userId, text);
        body.setText("");
        reloadPosts();
    }

    private void reloadPosts() {
        posts = database.posts(courseId);
        ListView list = findViewById(R.id.posts);
        list.setAdapter(new PostAdapter());
    }

    private void confirmDelete(final long postId) {
        if (!AccessPolicy.canModerate(role)) {
            return;
        }
        new AlertDialog.Builder(this)
                .setMessage(R.string.confirm_delete)
                .setPositiveButton(R.string.delete, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        if (AccessPolicy.canModerate(role)) {
                            database.deletePost(postId);
                            reloadPosts();
                        }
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

    private final class PostAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return posts.size();
        }

        @Override
        public Object getItem(int position) {
            return posts.get(position);
        }

        @Override
        public long getItemId(int position) {
            return posts.get(position).id;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View row = convertView;
            if (row == null) {
                row = LayoutInflater.from(CourseActivity.this).inflate(R.layout.row_post, parent, false);
            }
            final Models.Post post = posts.get(position);
            TextView text = row.findViewById(R.id.post_text);
            text.setText(post.author + ": " + post.body);
            Button delete = row.findViewById(R.id.delete);
            delete.setVisibility(AccessPolicy.canModerate(role) ? View.VISIBLE : View.GONE);
            delete.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    confirmDelete(post.id);
                }
            });
            return row;
        }
    }
}
