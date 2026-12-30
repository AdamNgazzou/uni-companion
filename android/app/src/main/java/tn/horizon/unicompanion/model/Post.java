package tn.horizon.unicompanion.model;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** CommunityPost in mobile/src/api/types.ts (a thread or a reply). */
public final class Post {
    public final String id;
    public final String parentId;
    public final String courseId;
    public final String courseTitle;
    public final String title;
    public final String body;
    public final String kind;
    public final boolean anonymous;
    public final boolean sample;
    public final String authorName;
    public final boolean mine;
    public final boolean originalPoster;
    public final boolean edited;
    public final boolean deleted;
    public final String acceptedReplyId;
    public final int score;
    public final int myVote;
    public final int replyCount;
    public final String createdAt;

    public Post(JSONObject json) {
        id = json.optString("id");
        parentId = text(json, "parentId");
        courseId = text(json, "courseId");
        courseTitle = text(json, "courseTitle");
        title = json.optString("title");
        body = json.optString("body");
        kind = json.optString("kind", "Discussion");
        anonymous = json.optBoolean("isAnonymous");
        sample = json.optBoolean("isSample");
        authorName = json.optString("authorName");
        mine = json.optBoolean("isMine");
        originalPoster = json.optBoolean("isOriginalPoster");
        edited = text(json, "editedAt") != null;
        deleted = json.optBoolean("isDeleted");
        acceptedReplyId = text(json, "acceptedReplyId");
        score = json.optInt("score");
        myVote = json.optInt("myVote");
        replyCount = json.optInt("replyCount");
        createdAt = json.optString("createdAt");
    }

    private static String text(JSONObject json, String key) {
        return json.isNull(key) || json.optString(key).isEmpty() ? null : json.optString(key);
    }

    /** CommunityPage: data, total, page, limit. */
    public static final class Page {
        public final List<Post> posts = new ArrayList<>();
        public final int total;

        public Page(JSONObject json) {
            JSONArray data = json.optJSONArray("data");
            for (int i = 0; data != null && i < data.length(); i++) {
                posts.add(new Post(data.optJSONObject(i)));
            }
            total = json.optInt("total", posts.size());
        }
    }
}
