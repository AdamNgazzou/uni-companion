package tn.horizon.unicompanion.data.demo;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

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

    /** A demo discussion message: a thread (no parent) or a reply. */
    public static final class Post {
        public final long id;
        public final Long parentId;
        public final long courseId;
        public final String courseTitle;
        public final long authorId;
        public final String author;
        public final String title;
        public final String body;
        public final String kind;
        public final boolean anonymous;
        public final long createdAt;
        public final int replyCount;
        /** Author of the thread this post belongs to (itself for a thread). */
        public final long threadAuthorId;
        public final boolean threadAnonymous;
        public final boolean deleted;

        public Post(long id, Long parentId, long courseId, String courseTitle, long authorId, String author,
                    String title, String body, String kind, boolean anonymous, long createdAt, int replyCount,
                    long threadAuthorId, boolean threadAnonymous, boolean deleted) {
            this.id = id;
            this.parentId = parentId;
            this.courseId = courseId;
            this.courseTitle = courseTitle;
            this.authorId = authorId;
            this.author = author;
            this.title = title;
            this.body = body;
            this.kind = kind;
            this.anonymous = anonymous;
            this.createdAt = createdAt;
            this.replyCount = replyCount;
            this.threadAuthorId = threadAuthorId;
            this.threadAnonymous = threadAnonymous;
            this.deleted = deleted;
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
