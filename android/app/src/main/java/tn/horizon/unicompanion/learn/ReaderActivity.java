package tn.horizon.unicompanion.learn;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import tn.horizon.unicompanion.ui.Ui;

/**
 * ReaderScreen in features/study.tsx. Downloads the PDF (kept for offline reading), draws one
 * page with Android's PdfRenderer, and can show the page's extracted text instead.
 */
public class ReaderActivity extends BaseActivity {
    private static final String PAGE = "page";
    /** Citations open the reader on their page. */
    public static final String START_PAGE = "startPage";
    private static final float[] ZOOMS = {1f, 1.5f, 2f, 3f};

    private String path;
    private File file;
    private PdfRenderer renderer;
    private ParcelFileDescriptor descriptor;
    private int page = 1;
    private int zoom;
    private boolean showText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reader);
        if (!readSession()) {
            return;
        }
        path = "/materials/" + getIntent().getStringExtra(Session.MATERIAL_ID)
                + "/versions/" + getIntent().getStringExtra(Session.VERSION_ID);
        page = savedInstanceState != null ? savedInstanceState.getInt(PAGE, 1)
                : Math.max(1, getIntent().getIntExtra(START_PAGE, 1));
        Ui.header(this, getString(R.string.original_source));
        findViewById(R.id.previous).setOnClickListener(v -> show(page - 1));
        findViewById(R.id.next).setOnClickListener(v -> show(page + 1));
        findViewById(R.id.zoom_in).setOnClickListener(v -> setZoom(zoom + 1));
        findViewById(R.id.zoom_out).setOnClickListener(v -> setZoom(zoom - 1));
        findViewById(R.id.toggle_text).setOnClickListener(v -> {
            showText = !showText;
            show(page);
        });
        findViewById(R.id.open_external).setOnClickListener(v -> openElsewhere());
        setControlsEnabled(false);
        download();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(PAGE, page);
    }

    private void download() {
        View state = findViewById(R.id.state);
        Ui.loading(state);
        load(() -> {
            byte[] bytes = repository().document(path + "/content");
            if (bytes.length < 5 || !"%PDF-".equals(new String(bytes, 0, 5, StandardCharsets.US_ASCII))) {
                throw new IOException("not_pdf");
            }
            // One file per document; sign-out empties this folder.
            File target = new File(new File(getCacheDir(), "reader"),
                    Integer.toHexString(path.hashCode()) + ".pdf");
            File directory = target.getParentFile();
            if (directory != null && !directory.exists() && !directory.mkdirs()) {
                throw new IOException("cache");
            }
            try (FileOutputStream out = new FileOutputStream(target)) {
                out.write(bytes);
            }
            return target;
        }, downloaded -> {
            Ui.loaded(state, false);
            file = downloaded;
            try {
                descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
                renderer = new PdfRenderer(descriptor);
                setControlsEnabled(true);
                show(Math.min(page, renderer.getPageCount()));
            } catch (IOException e) {
                Ui.failed(state, getString(R.string.pdf_unreadable), v -> download());
            }
        }, error -> Ui.failed(state, Errors.text(this, error), v -> download()));
    }

    private void show(int requested) {
        if (renderer == null) {
            return;
        }
        int total = renderer.getPageCount();
        page = Math.max(1, Math.min(requested, total));
        ((TextView) findViewById(R.id.page_number)).setText(getString(R.string.pdf_page_of, page, total));
        findViewById(R.id.previous).setEnabled(page > 1);
        findViewById(R.id.next).setEnabled(page < total);
        ((Button) findViewById(R.id.toggle_text)).setText(showText ? R.string.show_pdf : R.string.read_page_text);
        findViewById(R.id.page_scroll).setVisibility(showText ? View.GONE : View.VISIBLE);
        findViewById(R.id.page_text).setVisibility(showText ? View.VISIBLE : View.GONE);
        findViewById(R.id.zoom_in).setEnabled(!showText);
        findViewById(R.id.zoom_out).setEnabled(!showText);
        if (showText) {
            loadText();
        } else {
            draw();
        }
    }

    private void setControlsEnabled(boolean enabled) {
        for (int id : new int[] {R.id.zoom_in, R.id.zoom_out, R.id.toggle_text, R.id.open_external,
                R.id.previous, R.id.next}) {
            findViewById(id).setEnabled(enabled);
        }
    }

    private void draw() {
        if (renderer == null) {
            return;
        }
        int width = findViewById(R.id.page_scroll).getWidth();
        if (width == 0) {
            findViewById(R.id.page_scroll).post(this::draw);
            return;
        }
        try (PdfRenderer.Page current = renderer.openPage(page - 1)) {
            int target = Math.round(width * ZOOMS[zoom]);
            int height = Math.round(target * (current.getHeight() / (float) current.getWidth()));
            Bitmap bitmap = Bitmap.createBitmap(target, height, Bitmap.Config.ARGB_8888);
            bitmap.eraseColor(Color.WHITE);
            current.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
            ImageView image = findViewById(R.id.page);
            image.setImageBitmap(bitmap);
            image.setContentDescription(getString(R.string.pdf_page_of, page, renderer.getPageCount()));
        }
    }

    private void loadText() {
        TextView text = findViewById(R.id.page_text);
        text.setText(R.string.loading);
        int requested = page;
        load(() -> repository().get(path + "/pages/" + requested), result -> {
            if (requested != page || !showText) {
                return;
            }
            String body = result.object().optString("text").trim();
            text.setText(body.isEmpty() ? getString(R.string.no_page_text) : body);
        }, error -> {
            if (requested == page) {
                text.setText(Errors.text(this, error));
            }
        });
    }

    private void setZoom(int level) {
        zoom = Math.max(0, Math.min(level, ZOOMS.length - 1));
        findViewById(R.id.zoom_out).setAlpha(zoom == 0 ? 0.35f : 1f);
        findViewById(R.id.zoom_in).setAlpha(zoom == ZOOMS.length - 1 ? 0.35f : 1f);
        draw();
    }

    /** Implicit intent: any PDF app on the phone can open the same file. */
    private void openElsewhere() {
        if (file == null) {
            return;
        }
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".files", file);
        Intent intent = new Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/pdf")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(Intent.createChooser(intent, getString(R.string.open_in_app)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.manual_missing, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onDestroy() {
        if (renderer != null) {
            renderer.close();
            renderer = null;
        }
        try {
            if (descriptor != null) {
                descriptor.close();
            }
        } catch (IOException ignored) {
            // Nothing to do: the file is in the app's cache.
        }
        super.onDestroy();
    }
}
