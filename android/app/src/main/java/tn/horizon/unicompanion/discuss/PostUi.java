package tn.horizon.unicompanion.discuss;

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
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import org.json.JSONObject;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

import tn.horizon.unicompanion.model.Post;
import tn.horizon.unicompanion.ui.Ui;

/** Identity, Votes and the course label from features/community.tsx. */
public final class PostUi {
    private static final int[] AVATARS = {R.color.blue_soft, R.color.orange_soft, R.color.green_soft};

    private PostUi() {
    }

    public static void identity(View view, Post post) {
        Context context = view.getContext();
        View avatar = view.findViewById(R.id.avatar);
        TextView initials = view.findViewById(R.id.avatar_initials);
        ImageView anonymous = view.findViewById(R.id.avatar_anonymous);
        String name = post.authorName.trim();
        int shade = name.isEmpty() ? 0 : name.charAt(0) % AVATARS.length;
        avatar.getBackground().mutate().setTint(ContextCompat.getColor(context,
                post.anonymous ? R.color.blue_soft : AVATARS[shade]));
        anonymous.setVisibility(post.anonymous ? View.VISIBLE : View.GONE);
        initials.setVisibility(post.anonymous ? View.GONE : View.VISIBLE);
        initials.setText(initials(name));
        StringBuilder label = new StringBuilder(post.authorName);
        if (post.mine) {
            label.append(context.getString(R.string.you_suffix));
        }
        if (post.originalPoster) {
            label.append(" · ").append(context.getString(R.string.author));
        }
        if (post.sample) {
            label.append(" · ").append(context.getString(R.string.sample));
        }
        ((TextView) view.findViewById(R.id.identity_name)).setText(label);
        ((TextView) view.findViewById(R.id.identity_age)).setText(age(context, post.createdAt));
    }

    private static String initials(String name) {
        StringBuilder result = new StringBuilder();
        for (String word : name.split("\\s+")) {
            if (!word.isEmpty() && result.length() < 2) {
                result.append(Character.toUpperCase(word.charAt(0)));
            }
        }
        return result.length() == 0 ? "?" : result.toString();
    }

    public static String where(Context context, Post post) {
        String course = post.courseTitle == null ? context.getString(R.string.campus_life) : post.courseTitle;
        return course + " · " + kindLabel(context, post.kind);
    }

    public static String kindLabel(Context context, String kind) {
        if ("Question".equals(kind)) {
            return context.getString(R.string.kind_question);
        }
        if ("Study tip".equals(kind)) {
            return context.getString(R.string.kind_tip);
        }
        return context.getString(R.string.kind_discussion);
    }

    /** age() in community.tsx: minutes, hours, then days. */
    public static String age(Context context, String iso) {
        long time = parse(iso);
        if (time == 0) {
            return "";
        }
        long minutes = Math.max(1, (System.currentTimeMillis() - time) / 60000);
        if (minutes < 60) {
            return context.getString(R.string.age_minutes, minutes);
        }
        if (minutes < 1440) {
            return context.getString(R.string.age_hours, minutes / 60);
        }
        return context.getString(R.string.age_days, minutes / 1440);
    }

    /** A short local date, such as "29 Dec". */
    public static String date(String iso) {
        long time = parse(iso);
        return time == 0 ? "" : new SimpleDateFormat("d MMM", Locale.getDefault()).format(new Date(time));
    }

    public static String dateTime(String iso) {
        long time = parse(iso);
        return time == 0 ? "" : new SimpleDateFormat("d MMM HH:mm", Locale.getDefault()).format(new Date(time));
    }

    public static long parse(String iso) {
        if (iso == null || iso.length() < 19) {
            return 0;
        }
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        try {
            Date date = format.parse(iso.substring(0, 19));
            long millis = date == null ? 0 : date.getTime();
            // The API writes offsets such as +01:00; correct for them when present.
            String rest = iso.substring(19).replaceFirst("^\\.\\d+", "");
            if (rest.matches("[+-]\\d{2}:\\d{2}")) {
                int sign = rest.charAt(0) == '-' ? -1 : 1;
                int offset = Integer.parseInt(rest.substring(1, 3)) * 60 + Integer.parseInt(rest.substring(4, 6));
                millis -= sign * offset * 60000L;
            }
            return millis;
        } catch (ParseException | NumberFormatException e) {
            return 0;
        }
    }

    /**
     * Votes: tapping the same arrow again clears the vote. The demo has no votes, so it shows
     * only the reply count.
     */
    public static void votes(BaseActivity activity, View view, Post post, boolean showReplies, View error) {
        Context context = view.getContext();
        View pill = view.findViewById(R.id.vote_pill);
        pill.setVisibility(activity.account().demo() || post.deleted ? View.GONE : View.VISIBLE);
        View replies = view.findViewById(R.id.vote_replies);
        replies.setVisibility(showReplies ? View.VISIBLE : View.GONE);
        if (showReplies) {
            String count = context.getResources().getQuantityString(R.plurals.replies, post.replyCount, post.replyCount);
            ((TextView) view.findViewById(R.id.vote_reply_count)).setText(count);
            replies.setContentDescription(context.getString(R.string.open_replies, count));
            replies.setOnClickListener(v -> openThread(context, post.id));
        }
        renderVote(view, post.score, post.myVote);
        // score, my vote, and 1 while a vote is being sent.
        int[] state = {post.score, post.myVote, 0};
        View.OnClickListener vote = v -> {
            int direction = v.getId() == R.id.vote_up ? 1 : -1;
            int value = state[1] == direction ? 0 : direction;
            if (state[2] == 1) {
                return;
            }
            state[2] = 1;
            activity.load(() -> activity.repository().send("PUT", "/community/posts/" + post.id + "/vote",
                    new JSONObject().put("value", value)), result -> {
                JSONObject updated = (JSONObject) result;
                state[0] = updated.optInt("score");
                state[1] = updated.optInt("myVote");
                state[2] = 0;
                renderVote(view, state[0], state[1]);
            }, failure -> {
                state[2] = 0;
                if (error != null) {
                    Ui.bindNotice(error, Errors.text(context, failure), Ui.Tone.ERROR);
                }
            });
        };
        view.findViewById(R.id.vote_up).setOnClickListener(vote);
        view.findViewById(R.id.vote_down).setOnClickListener(vote);
    }

    private static void renderVote(View view, int score, int myVote) {
        Context context = view.getContext();
        int active = ContextCompat.getColor(context, R.color.blue);
        int idle = ContextCompat.getColor(context, R.color.muted);
        view.findViewById(R.id.vote_pill).setSelected(myVote != 0);
        ImageButton up = view.findViewById(R.id.vote_up);
        ImageButton down = view.findViewById(R.id.vote_down);
        up.setColorFilter(myVote == 1 ? active : idle);
        down.setColorFilter(myVote == -1 ? active : idle);
        up.setSelected(myVote == 1);
        down.setSelected(myVote == -1);
        TextView text = view.findViewById(R.id.vote_score);
        text.setText(String.valueOf(score));
        text.setTextColor(myVote != 0 ? active : ContextCompat.getColor(context, R.color.ink));
        text.setContentDescription(context.getString(R.string.score, score));
    }

    public static void openThread(Context context, String id) {
        context.startActivity(new Intent(context, ThreadActivity.class).putExtra(ThreadActivity.ID, id));
    }
}
