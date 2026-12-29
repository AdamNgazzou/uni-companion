package tn.horizon.unicompanion;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public final class CompanionDb extends SQLiteOpenHelper {
    private static final String NAME = "unicompanion.db";
    private static final int VERSION = 1;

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
                + "FOREIGN KEY (course_id) REFERENCES courses(id),"
                + "FOREIGN KEY (author_id) REFERENCES users(id))");
        db.execSQL("CREATE TABLE materials ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "course_id INTEGER NOT NULL,"
                + "title TEXT NOT NULL,"
                + "kind TEXT NOT NULL,"
                + "FOREIGN KEY (course_id) REFERENCES courses(id))");
        db.execSQL("CREATE INDEX index_posts_course ON posts(course_id)");
        seed(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS materials");
        db.execSQL("DROP TABLE IF EXISTS posts");
        db.execSQL("DROP TABLE IF EXISTS enrollments");
        db.execSQL("DROP TABLE IF EXISTS courses");
        db.execSQL("DROP TABLE IF EXISTS users");
        onCreate(db);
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
        insertPost(db, learning, student, "What is the difference between classification and regression?");
        insertPost(db, learning, admin, "Classification predicts a category. Regression predicts a number.");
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

    private void insertPost(SQLiteDatabase db, long courseId, long authorId, String body) {
        ContentValues values = new ContentValues();
        values.put("course_id", courseId);
        values.put("author_id", authorId);
        values.put("body", body);
        db.insert("posts", null, values);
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

    /** Latest messages across every course, newest first, for the Discuss tab. */
    public List<Models.Post> recentPosts(int limit) {
        List<Models.Post> result = new ArrayList<Models.Post>();
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT posts.id, users.name, posts.body, courses.id, courses.title FROM posts "
                        + "JOIN users ON users.id = posts.author_id "
                        + "JOIN courses ON courses.id = posts.course_id "
                        + "ORDER BY posts.id DESC LIMIT ?",
                new String[]{Integer.toString(limit)});
        try {
            while (cursor.moveToNext()) {
                result.add(new Models.Post(cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                        cursor.getLong(3), cursor.getString(4)));
            }
        } finally {
            cursor.close();
        }
        return result;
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

    public List<Models.Post> posts(long courseId) {
        List<Models.Post> result = new ArrayList<Models.Post>();
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT posts.id, users.name, posts.body FROM posts "
                        + "JOIN users ON users.id = posts.author_id "
                        + "WHERE posts.course_id = ? ORDER BY posts.id",
                new String[]{Long.toString(courseId)});
        try {
            while (cursor.moveToNext()) {
                result.add(new Models.Post(cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                        courseId, null));
            }
        } finally {
            cursor.close();
        }
        return result;
    }

    public void addPost(long courseId, long authorId, String body) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("course_id", courseId);
        values.put("author_id", authorId);
        values.put("body", body.trim());
        db.insert("posts", null, values);
    }

    public void deletePost(long postId) {
        getWritableDatabase().delete("posts", "id = ?", new String[]{Long.toString(postId)});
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
