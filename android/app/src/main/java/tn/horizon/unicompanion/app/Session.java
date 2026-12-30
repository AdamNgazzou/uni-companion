package tn.horizon.unicompanion.app;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

/** Intent extra keys passed between screens in explicit intents. */
public final class Session {
    public static final String COURSE_ID = "courseId";
    public static final String MATERIAL_ID = "materialId";
    public static final String VERSION_ID = "versionId";
    public static final String TITLE = "title";
    public static final String CHAPTER_ID = "chapterId";
    public static final String TAB = "tab";

    private Session() {
    }
}
