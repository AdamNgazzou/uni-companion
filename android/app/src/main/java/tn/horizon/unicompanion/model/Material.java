package tn.horizon.unicompanion.model;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import org.json.JSONObject;

/** Material in mobile/src/api/types.ts. */
public final class Material {
    public final String id;
    public final String title;
    public final String fileName;
    public final String contentType;
    public final String lessonId;
    public final String currentVersionId;
    public final boolean indexed;
    public final int pageCount;

    public Material(JSONObject json) {
        id = json.optString("id");
        title = json.optString("title");
        fileName = json.optString("fileName");
        contentType = json.optString("contentType");
        lessonId = json.isNull("lessonId") || json.optString("lessonId").isEmpty() ? null : json.optString("lessonId");
        currentVersionId = json.isNull("currentVersionId") ? null : json.optString("currentVersionId", null);
        indexed = json.optBoolean("indexed");
        pageCount = json.optInt("pageCount");
    }

    public boolean pdf() {
        return "application/pdf".equals(contentType);
    }

    public boolean audio() {
        return contentType.startsWith("audio/");
    }

    public boolean video() {
        return contentType.startsWith("video/");
    }
}
