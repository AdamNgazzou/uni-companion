package tn.horizon.unicompanion.data.demo;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public final class CompanionDb extends SQLiteOpenHelper {
    private static final String NAME = "unicompanion.db";
    private static final int VERSION = 3;

    public CompanionDb(Context context) {
        super(context.getApplicationContext(), NAME, null, VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "name TEXT NOT NULL,"
                + "email TEXT NOT NULL UNIQUE,"
                + "password_hash TEXT NOT NULL,"
                + "role TEXT NOT NULL)");
        db.execSQL("CREATE TABLE courses ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "title TEXT NOT NULL,"
                + "description TEXT NOT NULL)");
        db.execSQL("CREATE TABLE enrollments ("
                + "user_id INTEGER NOT NULL,"
                + "course_id INTEGER NOT NULL,"
                + "PRIMARY KEY (user_id, course_id),"
                + "FOREIGN KEY (user_id) REFERENCES users(id),"
                + "FOREIGN KEY (course_id) REFERENCES courses(id))");
        db.execSQL("CREATE TABLE posts ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "course_id INTEGER NOT NULL,"
                + "author_id INTEGER NOT NULL,"
                + "body TEXT NOT NULL,"
                + "parent_id INTEGER,"
                + "title TEXT,"
                + "kind TEXT NOT NULL DEFAULT 'Discussion',"
                + "anonymous INTEGER NOT NULL DEFAULT 0,"
                + "created_at INTEGER NOT NULL DEFAULT 0,"
                + "deleted INTEGER NOT NULL DEFAULT 0,"
                + "FOREIGN KEY (course_id) REFERENCES courses(id),"
                + "FOREIGN KEY (author_id) REFERENCES users(id))");
        db.execSQL("CREATE TABLE materials ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "course_id INTEGER NOT NULL,"
                + "title TEXT NOT NULL,"
                + "kind TEXT NOT NULL,"
                + "FOREIGN KEY (course_id) REFERENCES courses(id))");
        db.execSQL("CREATE INDEX index_posts_course ON posts(course_id)");
        createResponseCache(db);
        seed(db);
    }

    /** Version 2: the server responses kept per account for offline reading. */
    private static void createResponseCache(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE response_cache ("
                + "account_id TEXT NOT NULL,"
                + "path TEXT NOT NULL,"
                + "body TEXT NOT NULL,"
                + "fetched_at INTEGER NOT NULL,"
                + "PRIMARY KEY (account_id, path))");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Adds tables only, so the demo accounts, courses and messages survive an update.
        if (oldVersion < 2) {
            createResponseCache(db);
        }
        // Version 3: messages become threads and replies, as in the community API.
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE posts ADD COLUMN parent_id INTEGER");
            db.execSQL("ALTER TABLE posts ADD COLUMN title TEXT");
            db.execSQL("ALTER TABLE posts ADD COLUMN kind TEXT NOT NULL DEFAULT 'Discussion'");
            db.execSQL("ALTER TABLE posts ADD COLUMN anonymous INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE posts ADD COLUMN created_at INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE posts ADD COLUMN deleted INTEGER NOT NULL DEFAULT 0");
        }
    }

    public void putResponse(String account, String path, String body) {
        ContentValues values = new ContentValues();
        values.put("account_id", account);
        values.put("path", path);
        values.put("body", body);
        values.put("fetched_at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("response_cache", null, values,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    public String response(String account, String path) {
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT body FROM response_cache WHERE account_id = ? AND path = ?",
                new String[]{account, path});
        try {
            return cursor.moveToFirst() ? cursor.getString(0) : null;
        } finally {
            cursor.close();
        }
    }

    public void clearResponses(String account) {
        getWritableDatabase().delete("response_cache", "account_id = ?", new String[]{account});
    }

    private void seed(SQLiteDatabase db) {
        long student = insertUser(db, "Amina Ben Ali", "amina.benali@horizon.tn", "Student123", AccessPolicy.STUDENT);
        long admin = insertUser(db, "Sami Trabelsi", "sami.trabelsi@horizon.tn", "Admin123", AccessPolicy.ADMIN);
        long mobile = insertCourse(db, "Mobile Development",
                "Activities, views, intents, qualified resources, and a local SQLite database.");
        long learning = insertCourse(db, "Machine Learning",
                "Supervised learning: classification predicts a category, regression predicts a number.");
        addMaterials(db, mobile);
        addMaterials(db, learning);
        long question = insertPost(db, learning, student, null, "Classification or regression?",
                "What is the difference between classification and regression?", "Question");
        insertPost(db, learning, admin, question, null,
                "Classification predicts a category. Regression predicts a number.", "Discussion");
        enroll(db, student, learning);
    }

    private long insertUser(SQLiteDatabase db, String name, String email, String password, String role) {
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("email", email);
        values.put("password_hash", PasswordHasher.sha256(password));
        values.put("role", role);
        return db.insert("users", null, values);
    }

    private long insertCourse(SQLiteDatabase db, String title, String description) {
        ContentValues values = new ContentValues();
        values.put("title", title);
        values.put("description", description);
        return db.insert("courses", null, values);
    }

    private void addMaterials(SQLiteDatabase db, long courseId) {
        insertMaterial(db, courseId, "Course manual (PDF)", "pdf");
        insertMaterial(db, courseId, "Welcome audio", "audio");
        insertMaterial(db, courseId, "Introduction video", "video");
    }

    private void insertMaterial(SQLiteDatabase db, long courseId, String title, String kind) {
        ContentValues values = new ContentValues();
        values.put("course_id", courseId);
        values.put("title", title);
        values.put("kind", kind);
        db.insert("materials", null, values);
    }

    private static long insertPost(SQLiteDatabase db, long courseId, long authorId, Long parentId, String title,
                                   String body, String kind) {
        return insertPost(db, courseId, authorId, parentId, title, body, kind, false);
    }

    private static long insertPost(SQLiteDatabase db, long courseId, long authorId, Long parentId, String title,
                                   String body, String kind, boolean anonymous) {
        ContentValues values = new ContentValues();
        values.put("course_id", courseId);
        values.put("author_id", authorId);
        values.put("parent_id", parentId);
        values.put("title", title);
        values.put("body", body);
        values.put("kind", kind);
        values.put("anonymous", anonymous ? 1 : 0);
        values.put("created_at", System.currentTimeMillis());
        return db.insert("posts", null, values);
    }

    public Models.User findUser(String email, String password) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT id, name, email, role, password_hash FROM users WHERE email = ?",
                new String[]{email.trim().toLowerCase()});
        try {
            if (!cursor.moveToFirst()) {
                return null;
            }
            String hash = cursor.getString(4);
            if (!hash.equals(PasswordHasher.sha256(password))) {
                return null;
            }
            return new Models.User(cursor.getLong(0), cursor.getString(1), cursor.getString(2), cursor.getString(3));
        } finally {
            cursor.close();
        }
    }

    private static final String COURSE_COLUMNS = "courses.id, courses.title, courses.description, "
            + "(SELECT COUNT(*) FROM materials WHERE materials.course_id = courses.id), "
            + "EXISTS (SELECT 1 FROM enrollments WHERE enrollments.course_id = courses.id "
            + "AND enrollments.user_id = ?)";

    /** Every course, with its resource count and whether this person joined it. */
    public List<Models.Course> courses(long userId) {
        List<Models.Course> result = new ArrayList<Models.Course>();
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT " + COURSE_COLUMNS + " FROM courses ORDER BY courses.title",
                new String[]{Long.toString(userId)});
        try {
            while (cursor.moveToNext()) {
                result.add(readCourse(cursor));
            }
        } finally {
            cursor.close();
        }
        return result;
    }

    public Models.Course course(long id, long userId) {
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT " + COURSE_COLUMNS + " FROM courses WHERE courses.id = ?",
                new String[]{Long.toString(userId), Long.toString(id)});
        try {
            return cursor.moveToFirst() ? readCourse(cursor) : null;
        } finally {
            cursor.close();
        }
    }

    private static Models.Course readCourse(Cursor cursor) {
        return new Models.Course(cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                cursor.getInt(3), cursor.getInt(4) == 1);
    }

    public int enrollmentCount(long userId) {
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM enrollments WHERE user_id = ?",
                new String[]{Long.toString(userId)});
        try {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        } finally {
            cursor.close();
        }
    }

    public List<Models.User> users() {
        List<Models.User> result = new ArrayList<Models.User>();
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT id, name, email, role FROM users ORDER BY name", null);
        try {
            while (cursor.moveToNext()) {
                result.add(new Models.User(
                        cursor.getLong(0), cursor.getString(1), cursor.getString(2), cursor.getString(3)));
            }
        } finally {
            cursor.close();
        }
        return result;
    }

    public boolean isEnrolled(long userId, long courseId) {
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT 1 FROM enrollments WHERE user_id = ? AND course_id = ?",
                new String[]{Long.toString(userId), Long.toString(courseId)});
        try {
            return cursor.moveToFirst();
        } finally {
            cursor.close();
        }
    }

    public void enroll(long userId, long courseId) {
        enroll(getWritableDatabase(), userId, courseId);
    }

    private void enroll(SQLiteDatabase db, long userId, long courseId) {
        ContentValues values = new ContentValues();
        values.put("user_id", userId);
        values.put("course_id", courseId);
        db.insertWithOnConflict("enrollments", null, values, SQLiteDatabase.CONFLICT_IGNORE);
    }

    public List<Models.Material> materials(long courseId) {
        List<Models.Material> result = new ArrayList<Models.Material>();
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT id, title, kind FROM materials WHERE course_id = ? ORDER BY id",
                new String[]{Long.toString(courseId)});
        try {
            while (cursor.moveToNext()) {
                result.add(new Models.Material(cursor.getLong(0), cursor.getString(1), cursor.getString(2)));
            }
        } finally {
            cursor.close();
        }
        return result;
    }

    private static final String POST_COLUMNS = "posts.id, posts.parent_id, posts.course_id, courses.title, "
            + "posts.author_id, users.name, COALESCE(posts.title, ''), posts.body, posts.kind, posts.anonymous, "
            + "posts.created_at, (SELECT COUNT(*) FROM posts AS replies WHERE replies.parent_id = posts.id), "
            + "COALESCE((SELECT thread.author_id FROM posts AS thread WHERE thread.id = posts.parent_id), posts.author_id), "
            + "COALESCE((SELECT thread.anonymous FROM posts AS thread WHERE thread.id = posts.parent_id), posts.anonymous), "
            + "posts.deleted "
            + "FROM posts JOIN users ON users.id = posts.author_id JOIN courses ON courses.id = posts.course_id ";

    /** Threads, newest first, optionally for one course or kind. Old messages have no title. */
    public List<Models.Post> threads(Long courseId, String kind, int offset, int limit) {
        List<String> args = new ArrayList<>();
        String where = threadFilter(courseId, kind, args);
        args.add(Integer.toString(limit));
        args.add(Integer.toString(offset));
        return readPosts(getReadableDatabase().rawQuery("SELECT " + POST_COLUMNS + where
                + " ORDER BY posts.id DESC LIMIT ? OFFSET ?", args.toArray(new String[0])));
    }

    public int threadCount(Long courseId, String kind) {
        List<String> args = new ArrayList<>();
        String where = threadFilter(courseId, kind, args);
        return count("SELECT COUNT(*) FROM posts " + where, args);
    }

    private static String threadFilter(Long courseId, String kind, List<String> args) {
        StringBuilder where = new StringBuilder("WHERE posts.parent_id IS NULL");
        if (courseId != null) {
            where.append(" AND posts.course_id = ?");
            args.add(Long.toString(courseId));
        }
        if (kind != null && !kind.isEmpty()) {
            where.append(" AND posts.kind = ?");
            args.add(kind);
        }
        return where.toString();
    }

    public Models.Post post(long id) {
        List<Models.Post> found = readPosts(getReadableDatabase().rawQuery(
                "SELECT " + POST_COLUMNS + "WHERE posts.id = ?", new String[]{Long.toString(id)}));
        return found.isEmpty() ? null : found.get(0);
    }

    public List<Models.Post> replies(long threadId, int offset, int limit) {
        return readPosts(getReadableDatabase().rawQuery("SELECT " + POST_COLUMNS
                + "WHERE posts.parent_id = ? ORDER BY posts.id LIMIT ? OFFSET ?",
                new String[]{Long.toString(threadId), Integer.toString(limit), Integer.toString(offset)}));
    }

    public int replyCount(long threadId) {
        List<String> args = new ArrayList<>();
        args.add(Long.toString(threadId));
        return count("SELECT COUNT(*) FROM posts WHERE parent_id = ?", args);
    }

    private int count(String sql, List<String> args) {
        Cursor cursor = getReadableDatabase().rawQuery(sql, args.toArray(new String[0]));
        try {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        } finally {
            cursor.close();
        }
    }

    private static List<Models.Post> readPosts(Cursor cursor) {
        List<Models.Post> result = new ArrayList<>();
        try {
            while (cursor.moveToNext()) {
                result.add(new Models.Post(cursor.getLong(0), cursor.isNull(1) ? null : cursor.getLong(1),
                        cursor.getLong(2), cursor.getString(3), cursor.getLong(4), cursor.getString(5),
                        cursor.getString(6), cursor.getString(7), cursor.getString(8), cursor.getInt(9) == 1,
                        cursor.getLong(10), cursor.getInt(11), cursor.getLong(12), cursor.getInt(13) == 1,
                        cursor.getInt(14) == 1));
            }
        } finally {
            cursor.close();
        }
        return result;
    }

    public long addPost(long courseId, long authorId, Long parentId, String title, String body, String kind,
                        boolean anonymous) {
        return insertPost(getWritableDatabase(), courseId, authorId, parentId, title, body.trim(), kind, anonymous);
    }

    /**
     * Redacts one contribution, as the community API does: its text goes, the conversation and
     * everyone else's replies stay.
     */
    public void deletePost(long postId) {
        ContentValues values = new ContentValues();
        values.put("deleted", 1);
        values.put("body", "");
        getWritableDatabase().update("posts", values, "id = ?", new String[]{Long.toString(postId)});
    }

    public long addCourse(String title, String description) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            long id = insertCourse(db, title.trim(), description.trim());
            addMaterials(db, id);
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }
}
