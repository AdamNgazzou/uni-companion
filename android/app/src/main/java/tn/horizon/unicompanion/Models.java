package tn.horizon.unicompanion;

public final class Models {
    private Models() {
    }

    public static final class User {
        public final long id;
        public final String name;
        public final String email;
        public final String role;

        public User(long id, String name, String email, String role) {
            this.id = id;
            this.name = name;
            this.email = email;
            this.role = role;
        }

        @Override
        public String toString() {
            return name + " — " + role;
        }
    }

    public static final class Course {
        public final long id;
        public final String title;
        public final String description;
        public final int materialCount;
        public final boolean joined;

        public Course(long id, String title, String description, int materialCount, boolean joined) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.materialCount = materialCount;
            this.joined = joined;
        }

        @Override
        public String toString() {
            return title;
        }
    }

    public static final class Post {
        public final long id;
        public final String author;
        public final String body;
        public final long courseId;
        /** Set when the post is shown outside its course (the Discuss tab). */
        public final String courseTitle;

        public Post(long id, String author, String body, long courseId, String courseTitle) {
            this.id = id;
            this.author = author;
            this.body = body;
            this.courseId = courseId;
            this.courseTitle = courseTitle;
        }
    }

    public static final class Material {
        public final long id;
        public final String title;
        public final String kind;

        public Material(long id, String title, String kind) {
            this.id = id;
            this.title = title;
            this.kind = kind;
        }
    }
}
