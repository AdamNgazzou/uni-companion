package tn.horizon.unicompanion.data;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.content.Context;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import tn.horizon.unicompanion.auth.AccessPolicy;
import tn.horizon.unicompanion.data.demo.CompanionDb;
import tn.horizon.unicompanion.app.LocaleHelper;
import tn.horizon.unicompanion.data.demo.Models;
import tn.horizon.unicompanion.R;

/**
 * Answers the /api/v1 paths the screens use from the course app's SQLite database, so the oral
 * works with no server. Shapes match the .NET responses; anything the demo can't do (AI study,
 * bookmarks…) answers 501 "demo_unavailable".
 */
public final class DemoBackend implements Backend {
    public static final String UNAVAILABLE = "demo_unavailable";

    private static final Pattern COURSE = Pattern.compile("^/courses/(\\d+)(/preview|/join)?$");
    private static final Pattern POST = Pattern.compile("^/community/posts/(\\d+)(/entry|/replies)?$");
    private static final int THREAD_PAGE = 15;
    private static final int REPLY_PAGE = 30;
    private static final Pattern MATERIAL = Pattern.compile("^/materials/(pdf|audio|video)-(\\d+)(/versions/[^/]+)?/content$");

    private final Context context;
    private final CompanionDb database;
    private final Models.User user;

    public DemoBackend(Context context, CompanionDb database, Models.User user) {
        this.context = context.getApplicationContext();
        this.database = database;
        this.user = user;
    }

    /** Checks the demo accounts; null when the email or password doesn't match. */
    public static Models.User signIn(CompanionDb database, String email, String password) {
        return database.findUser(email, password);
    }

    public Profile profile() {
        return Profile.from(profileObject());
    }

    private JSONObject profileObject() {
        JSONObject json = new JSONObject();
        put(json, "id", "demo-" + user.id);
        put(json, "email", user.email);
        put(json, "displayName", user.name);
        put(json, "university", "Horizon University");
        put(json, "roles", new JSONArray().put(AccessPolicy.isAdmin(user.role) ? "Admin" : "Student"));
        return json;
    }

    @Override
    public Object request(String method, String path, JSONObject body, String idempotencyKey) throws ApiException {
        String route = path.split("\\?")[0];
        if ("GET".equals(method) && "/accounts/me".equals(route)) {
            return profileObject();
        }
        if ("GET".equals(method) && "/courses".equals(route)) {
            JSONArray data = new JSONArray();
            for (Models.Course course : database.courses(user.id)) {
                data.put(course(course));
            }
            JSONObject page = new JSONObject();
            put(page, "data", data);
            put(page, "total", data.length());
            return page;
        }
        if ("POST".equals(method) && "/courses".equals(route)) {
            String title = body == null ? "" : body.optString("title").trim();
            String description = body == null ? "" : body.optString("description").trim();
            if (!AccessPolicy.canAddCourse(user.role)) {
                throw new ApiException(403, "forbidden");
            }
            if (title.isEmpty() || description.isEmpty()) {
                throw new ApiException(400, "Provide a title up to 180 characters and description up to 5000 characters.");
            }
            long id = database.addCourse(title, description);
            JSONObject created = new JSONObject();
            put(created, "id", Long.toString(id));
            put(created, "title", title);
            return created;
        }
        if (route.startsWith("/community/posts")) {
            return community(method, route, query(path), body);
        }
        Matcher match = COURSE.matcher(route);
        if (match.matches()) {
            long id = Long.parseLong(match.group(1));
            Models.Course course = database.course(id, user.id);
            if (course == null) {
                throw new ApiException(404, "not_found");
            }
            String action = match.group(2);
            if ("/join".equals(action) && "POST".equals(method)) {
                database.enroll(user.id, id);
                return null;
            }
            if ("GET".equals(method) && "/preview".equals(action)) {
                return course(course);
            }
            if ("GET".equals(method) && action == null) {
                if (!canRead(course)) {
                    throw new ApiException(404, "not_found");
                }
                return detail(course);
            }
        }
        throw new ApiException(501, UNAVAILABLE);
    }

    /** The community API's threads and replies, over the demo's posts table. */
    private Object community(String method, String route, Map<String, String> query, JSONObject body)
            throws ApiException {
        if ("/community/posts".equals(route)) {
            if ("POST".equals(method)) {
                String title = body == null ? "" : body.optString("title").trim();
                String text = body == null ? "" : body.optString("body").trim();
                String courseId = body == null || body.isNull("courseId") ? "" : body.optString("courseId");
                if (title.isEmpty() || text.isEmpty()) {
                    throw new ApiException(400, "Add a title up to 180 characters and a message up to 8000 characters.");
                }
                // The demo database files every thread under a course.
                if (courseId.isEmpty()) {
                    throw new ApiException(400, UNAVAILABLE);
                }
                long id = database.addPost(Long.parseLong(courseId), user.id, null, title, text,
                        body.optString("kind", "Discussion"), body.optBoolean("isAnonymous"));
                return post(database.post(id));
            }
            int page = Math.max(1, parseInt(query.get("page"), 1));
            String course = query.get("courseId");
            Long courseId = course == null || course.isEmpty() ? null : Long.parseLong(course);
            String kind = query.get("kind");
            JSONArray data = new JSONArray();
            for (Models.Post post : database.threads(courseId, kind, (page - 1) * THREAD_PAGE, THREAD_PAGE)) {
                data.put(post(post));
            }
            return page(data, database.threadCount(courseId, kind), page, THREAD_PAGE);
        }
        Matcher match = POST.matcher(route);
        if (!match.matches()) {
            throw new ApiException(501, UNAVAILABLE);
        }
        long id = Long.parseLong(match.group(1));
        Models.Post post = database.post(id);
        if (post == null) {
            throw new ApiException(404, "not_found");
        }
        String action = match.group(2);
        if ("DELETE".equals(method) && action == null) {
            // The author, or an administrator moderating, as the API allows.
            if (post.deleted || (post.authorId != user.id && !AccessPolicy.canModerate(user.role))) {
                throw new ApiException(404, "not_found");
            }
            database.deletePost(id);
            return null;
        }
        if ("/replies".equals(action)) {
            if ("POST".equals(method)) {
                String text = body == null ? "" : body.optString("body").trim();
                if (text.isEmpty() || post.parentId != null) {
                    throw new ApiException(400, "Add a message up to 8000 characters.");
                }
                long reply = database.addPost(post.courseId, user.id, id, null, text, "Discussion",
                        body.optBoolean("isAnonymous"));
                return post(database.post(reply));
            }
            int page = Math.max(1, parseInt(query.get("page"), 1));
            JSONArray data = new JSONArray();
            for (Models.Post reply : database.replies(id, (page - 1) * REPLY_PAGE, REPLY_PAGE)) {
                data.put(post(reply));
            }
            return page(data, database.replyCount(id), page, REPLY_PAGE);
        }
        if ("GET".equals(method)) {
            return post(post);
        }
        throw new ApiException(501, UNAVAILABLE);
    }

    private JSONObject post(Models.Post post) {
        JSONObject json = new JSONObject();
        put(json, "id", Long.toString(post.id));
        put(json, "parentId", post.parentId == null ? JSONObject.NULL : Long.toString(post.parentId));
        put(json, "courseId", Long.toString(post.courseId));
        put(json, "courseTitle", post.courseTitle);
        Context localized = LocaleHelper.wrap(context);
        // Messages from before threads existed have no title: their first words stand in.
        String title = post.title.isEmpty() && post.parentId == null
                ? post.body.substring(0, Math.min(60, post.body.length())) : post.title;
        // Redacted like the API: the text goes, the place in the conversation stays.
        put(json, "title", post.deleted ? localized.getString(R.string.deleted_discussion) : title);
        put(json, "body", post.deleted ? localized.getString(R.string.deleted_body) : post.body);
        put(json, "kind", post.kind);
        put(json, "isAnonymous", post.anonymous);
        put(json, "isSample", false);
        put(json, "authorName", post.deleted ? localized.getString(R.string.deleted_student)
                : post.anonymous ? localized.getString(R.string.anonymous_student) : post.author);
        put(json, "isMine", post.authorId == user.id);
        // Same identity mode too, so an anonymous reply never reveals the named asker.
        put(json, "isOriginalPoster", post.parentId != null && post.authorId == post.threadAuthorId
                && post.anonymous == post.threadAnonymous);
        put(json, "isDeleted", post.deleted);
        put(json, "score", 0);
        put(json, "myVote", 0);
        put(json, "replyCount", post.replyCount);
        put(json, "createdAt", iso(post.createdAt));
        return json;
    }

    private static JSONObject page(JSONArray data, int total, int page, int limit) {
        JSONObject json = new JSONObject();
        put(json, "data", data);
        put(json, "total", total);
        put(json, "page", page);
        put(json, "limit", limit);
        return json;
    }

    private static String iso(long millis) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.ROOT);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        return format.format(new Date(millis));
    }

    private static Map<String, String> query(String path) {
        Map<String, String> result = new HashMap<>();
        int start = path.indexOf('?');
        if (start < 0) {
            return result;
        }
        for (String pair : path.substring(start + 1).split("&")) {
            int equals = pair.indexOf('=');
            if (equals > 0) {
                result.put(pair.substring(0, equals), Uri.decode(pair.substring(equals + 1)));
            }
        }
        return result;
    }

    private static int parseInt(String value, int fallback) {
        try {
            return value == null ? fallback : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    @Override
    public byte[] download(String path) throws ApiException {
        Matcher match = MATERIAL.matcher(path);
        if (!match.matches() || !"pdf".equals(match.group(1))) {
            throw new ApiException(404, "not_found");
        }
        try (InputStream in = context.getAssets().open("manual.pdf");
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[16384];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        } catch (IOException e) {
            throw new ApiException(404, "not_found");
        }
    }

    private boolean canRead(Models.Course course) {
        return course.joined || AccessPolicy.isAdmin(user.role);
    }

    private JSONObject course(Models.Course course) {
        JSONObject json = new JSONObject();
        put(json, "id", Long.toString(course.id));
        put(json, "title", course.title);
        put(json, "description", course.description);
        put(json, "isCurated", true);
        put(json, "isRecognized", false);
        put(json, "joined", course.joined);
        put(json, "canRead", canRead(course));
        put(json, "materialCount", course.materialCount);
        return json;
    }

    private JSONObject detail(Models.Course course) {
        JSONObject json = course(course);
        JSONArray materials = new JSONArray();
        Context localized = LocaleHelper.wrap(context);
        List<Models.Material> list = database.materials(course.id);
        for (Models.Material material : list) {
            JSONObject item = new JSONObject();
            String kind = material.kind;
            put(item, "id", kind + "-" + course.id);
            // Titles follow the app language, as the course app's buttons did.
            put(item, "title", localized.getString("pdf".equals(kind) ? R.string.material_pdf
                    : "audio".equals(kind) ? R.string.material_audio : R.string.material_video));
            put(item, "fileName", "pdf".equals(kind) ? "manual.pdf" : "audio".equals(kind) ? "welcome.wav" : "intro.mp4");
            put(item, "contentType", "pdf".equals(kind) ? "application/pdf"
                    : "audio".equals(kind) ? "audio/wav" : "video/mp4");
            put(item, "currentVersionId", "demo");
            put(item, "indexed", false);
            put(item, "pageCount", "pdf".equals(kind) ? 1 : 0);
            materials.put(item);
        }
        put(json, "materials", materials);
        JSONObject structure = new JSONObject();
        put(structure, "chapters", new JSONArray());
        put(json, "structure", structure);
        return json;
    }

    private static void put(JSONObject object, String key, Object value) {
        try {
            object.put(key, value);
        } catch (JSONException e) {
            throw new IllegalArgumentException(e);
        }
    }
}
