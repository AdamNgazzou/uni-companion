package tn.horizon.unicompanion.study;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import tn.horizon.unicompanion.model.Study;
import tn.horizon.unicompanion.ui.Page;
import tn.horizon.unicompanion.ui.Ui;

/** study/presentation.tsx and study/citations.tsx. */
public final class StudyUi {
    private StudyUi() {
    }

    /** sourceName(): the stored file name without its upload prefix and extension. */
    public static String sourceName(String value) {
        return value.replaceFirst("(?i)^[a-f0-9]{8}-\\d+-", "").replaceFirst("(?i)\\.pdf$", "")
                .replace('_', ' ').trim();
    }

    public static String stateLabel(Context context, String state) {
        switch (state) {
            case "queued": return context.getString(R.string.state_queued);
            case "running": return context.getString(R.string.state_running);
            case "retry_wait": return context.getString(R.string.state_retry);
            case "succeeded": return context.getString(R.string.state_ready);
            case "failed": return context.getString(R.string.state_failed);
            case "cancelled": return context.getString(R.string.state_cancelled);
            default: return context.getString(R.string.state_saved);
        }
    }

    public static String kindLabel(Context context, Study.Job job) {
        switch (job.kind) {
            case "tutor": return context.getString(R.string.course_tutor);
            case "practice": return context.getString(R.string.written_coding);
            case "quiz": return context.getString(R.string.quiz_n, job.request.optInt("count", 5));
            case "summary": return context.getString(R.string.summary);
            default: return context.getString(R.string.explanation);
        }
    }

    /** Source links, one per page, then the quotes behind a toggle. */
    public static void citations(BaseActivity activity, Page page, List<Study.Citation> citations) {
        Map<String, Study.Citation> pages = new LinkedHashMap<>();
        for (Study.Citation citation : citations) {
            String key = citation.versionId + ":" + citation.page;
            if (!pages.containsKey(key)) {
                pages.put(key, citation);
            }
        }
        if (pages.isEmpty()) {
            return;
        }
        for (Study.Citation source : pages.values()) {
            View link = page.inflate(R.layout.view_link_row);
            String label = activity.getString(R.string.source_page, sourceName(source.fileName), source.page);
            ((TextView) link.findViewById(R.id.link_text)).setText(label);
            link.setContentDescription(activity.getString(R.string.open_x, label));
            link.setOnClickListener(v -> openReader(activity, source.materialId, source.versionId, source.page));
        }
        LinearLayout quotes = new LinearLayout(activity);
        quotes.setOrientation(LinearLayout.VERTICAL);
        quotes.setVisibility(View.GONE);
        TextView toggle = page.small(activity.getString(R.string.show_excerpts));
        toggle.setMinHeight(Ui.dp(toggle, 44));
        toggle.setGravity(android.view.Gravity.CENTER_VERTICAL);
        toggle.setOnClickListener(v -> {
            boolean show = quotes.getVisibility() != View.VISIBLE;
            quotes.setVisibility(show ? View.VISIBLE : View.GONE);
            toggle.setText(show ? R.string.hide_excerpts : R.string.show_excerpts);
        });
        page.add(quotes);
        Page inner = page.in(quotes);
        for (Study.Citation source : citations) {
            Page card = inner.in(inner.card(R.color.canvas));
            TextView quote = card.small("“" + source.quote + "”");
            quote.setTextIsSelectable(true);
            card.small(activity.getString(R.string.pdf_page_n, source.page))
                    .setTextColor(activity.getColor(R.color.blue));
        }
    }

    public static void openReader(Context context, String materialId, String versionId, int pageNumber) {
        context.startActivity(new Intent(context, ReaderActivity.class)
                .putExtra(Session.MATERIAL_ID, materialId)
                .putExtra(Session.VERSION_ID, versionId)
                .putExtra(ReaderActivity.START_PAGE, pageNumber));
    }

    /** StudyArticle: the answer or summary, its sources, and "Make it stick". */
    public static void article(BaseActivity activity, Page page, Study.Job job) {
        boolean summary = "summary".equals(job.kind);
        List<Study.Paragraph> paragraphs = job.result == null ? new ArrayList<>() : job.result.paragraphs;
        int words = 0;
        java.util.Set<String> sources = new java.util.HashSet<>();
        for (Study.Paragraph p : paragraphs) {
            words += p.text.split("\\s+").length;
            for (Study.Citation c : p.citations) {
                sources.add(c.versionId + ":" + c.page);
            }
        }
        page.hero(activity.getString(summary ? R.string.key_ideas : R.string.heres_the_idea));
        page.label(first(job.scopeTitle, job.courseTitle, activity.getString(R.string.your_materials)))
                .setTextColor(activity.getColor(R.color.muted));
        String meta = summary
                ? activity.getString(R.string.min_read, Math.max(1, (int) Math.ceil(words / 200.0)))
                + " · " + activity.getResources().getQuantityString(R.plurals.pages_count,
                job.result == null ? 0 : job.result.totalPages, job.result == null ? 0 : job.result.totalPages)
                : activity.getResources().getQuantityString(R.plurals.source_pages, sources.size(), sources.size());
        page.small(meta + " · " + activity.getString(R.string.saved));
        String question = job.requestText("question");
        if (question != null && !question.isEmpty()) {
            Page card = page.in(page.card(R.color.orange_soft));
            card.small(activity.getString(R.string.your_question)).setTextColor(0xFF795219);
            card.label(question).setPadding(0, 0, 0, 0);
        }
        if (job.result != null && job.result.insufficientEvidence) {
            page.notice(activity.getString(R.string.insufficient_evidence), Ui.Tone.INFO);
        } else {
            for (Study.Paragraph p : paragraphs) {
                if (p.heading != null && !p.heading.isEmpty()) {
                    page.title(p.heading);
                }
                page.study(p.text);
                citations(activity, page, p.citations);
            }
        }
        if (summary && job.result != null) {
            page.small(activity.getString(R.string.pages_reviewed, job.result.coveredPages, job.result.totalPages));
            if (job.result.coveredPages < job.result.totalPages) {
                page.notice(activity.getString(R.string.pages_need_ocr), Ui.Tone.INFO);
            }
        }
        boolean scoped = job.requestText("materialId") != null || job.requestText("chapterId") != null;
        if ((job.result == null || !job.result.insufficientEvidence) && scoped) {
            Page card = page.in(page.card(R.color.blue_soft));
            card.title(activity.getString(R.string.make_it_stick));
            card.body(activity.getString(R.string.make_it_stick_body));
            card.primary(activity.getString(R.string.practise_ideas), R.drawable.ic_arrow_right,
                    v -> activity.startActivity(StudySetupActivity.intent(activity, job.courseId, "quiz",
                            job.requestText("materialId"), job.requestText("chapterId"), job.scopeTitle,
                            job.requestText("language"))));
            card.quiet(activity.getString(R.string.ask_about_material), 0, v -> activity.startActivity(
                    TutorActivity.forScope(activity, job.courseId, job.requestText("materialId"),
                            job.requestText("chapterId"))));
        }
        page.small(activity.getString(R.string.companion_footnote));
    }

    /** StudyProgress: a running session, which keeps going if the person leaves. */
    public static void progress(BaseActivity activity, Page page, Study.Job job) {
        View hero = page.inflate(R.layout.view_hero);
        Ui.hero(hero, activity.getString("summary".equals(job.kind) ? R.string.pulling_together
                        : "quiz".equals(job.kind) ? R.string.practice_on_way : R.string.work_through),
                first(job.scopeTitle, activity.getString(R.string.grounded)), true);
        Page card = page.in(page.card(R.color.blue_soft));
        card.label(stateLabel(activity, job.state)).setPadding(0, 0, 0, 0);
        card.small(job.stage);
        page.notice(activity.getString(R.string.leave_screen), Ui.Tone.INFO);
    }

    /** HistoryEntry: kind and state, the title, the course and date. */
    public static void historyEntry(BaseActivity activity, Page page, Study.Job job) {
        String title = first(job.title, job.requestText("question"), job.scopeTitle,
                activity.getString(R.string.course_material));
        page.row(job.state.equals("succeeded") ? R.drawable.ic_check_circle2 : R.drawable.ic_history,
                kindLabel(activity, job) + " · " + title,
                first(job.courseTitle, activity.getString(R.string.your_course)) + " · "
                        + PostUi.date(job.createdAt) + " · " + stateLabel(activity, job.state),
                v -> open(activity, job));
    }

    /** openStudy(): tutor turns open their conversation; everything else its job. */
    public static void open(Context context, Study.Job job) {
        String conversation = job.requestText("conversationId");
        if ("tutor".equals(job.kind) && conversation != null) {
            context.startActivity(TutorActivity.forConversation(context, conversation));
        } else {
            context.startActivity(new Intent(context, JobActivity.class).putExtra(JobActivity.ID, job.id));
        }
    }

    public static String first(String... values) {
        for (String value : values) {
            if (value != null && !value.isEmpty()) {
                return value;
            }
        }
        return "";
    }
}
