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

/** Course in mobile/src/api/types.ts: a list item, a preview, or (with materials) the detail. */
public final class Course {
    public final String id;
    public final String title;
    public final String description;
    public final boolean curated;
    public final boolean recognized;
    public final boolean joined;
    public final boolean canRead;
    public final int materialCount;
    public final List<Material> materials = new ArrayList<>();
    public final List<Chapter> chapters = new ArrayList<>();

    public Course(JSONObject json) {
        id = json.optString("id");
        title = json.optString("title");
        description = json.isNull("description") ? "" : json.optString("description");
        curated = json.optBoolean("isCurated");
        recognized = json.optBoolean("isRecognized");
        joined = json.optBoolean("joined");
        canRead = json.optBoolean("canRead");
        JSONArray list = json.optJSONArray("materials");
        for (int i = 0; list != null && i < list.length(); i++) {
            materials.add(new Material(list.optJSONObject(i)));
        }
        materialCount = json.has("materialCount") ? json.optInt("materialCount") : materials.size();
        JSONObject structure = json.optJSONObject("structure");
        JSONArray chapterList = structure == null ? null : structure.optJSONArray("chapters");
        for (int i = 0; chapterList != null && i < chapterList.length(); i++) {
            JSONObject chapter = chapterList.optJSONObject(i);
            chapters.add(new Chapter(chapter.optString("id"), chapter.optString("title")));
        }
    }

    public static List<Course> list(JSONObject page) {
        List<Course> result = new ArrayList<>();
        JSONArray data = page == null ? null : page.optJSONArray("data");
        for (int i = 0; data != null && i < data.length(); i++) {
            result.add(new Course(data.optJSONObject(i)));
        }
        return result;
    }

    /** resourceGroups() in course-resources.ts: materials by chapter, then "Other resources". */
    public List<Group> groups(String otherTitle) {
        List<Group> groups = new ArrayList<>();
        for (Material material : materials) {
            String key = material.lessonId == null ? "other" : material.lessonId;
            Group group = null;
            for (Group existing : groups) {
                if (existing.id.equals(key)) {
                    group = existing;
                }
            }
            if (group == null) {
                String title = otherTitle;
                for (Chapter chapter : chapters) {
                    if (chapter.id.equals(key)) {
                        title = chapter.title;
                    }
                }
                group = new Group(key, title);
                groups.add(group);
            }
            group.materials.add(material);
        }
        return groups;
    }

    public static final class Chapter {
        public final String id;
        public final String title;

        Chapter(String id, String title) {
            this.id = id;
            this.title = title;
        }
    }

    public static final class Group {
        public final String id;
        public final String title;
        public final List<Material> materials = new ArrayList<>();

        Group(String id, String title) {
            this.id = id;
            this.title = title;
        }
    }
}
