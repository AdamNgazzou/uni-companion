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

/** The study, quiz, practice and tutor shapes of mobile/src/api/types.ts. */
public final class Study {
    private Study() {
    }

    static String text(JSONObject json, String key) {
        return json == null || json.isNull(key) ? null : json.optString(key, null);
    }

    static List<String> strings(JSONArray array) {
        List<String> result = new ArrayList<>();
        for (int i = 0; array != null && i < array.length(); i++) {
            result.add(array.optString(i));
        }
        return result;
    }

    public static boolean pending(String state) {
        return "queued".equals(state) || "running".equals(state) || "retry_wait".equals(state);
    }

    public static final class Citation {
        public final String chunkId;
        public final String materialId;
        public final String versionId;
        public final String fileName;
        public final int page;
        public final String quote;

        Citation(JSONObject json) {
            chunkId = json.optString("chunkId");
            materialId = json.optString("materialId");
            versionId = json.optString("versionId");
            fileName = json.optString("fileName");
            page = json.optInt("page", 1);
            quote = json.optString("quote");
        }

        static List<Citation> list(JSONArray array) {
            List<Citation> result = new ArrayList<>();
            for (int i = 0; array != null && i < array.length(); i++) {
                result.add(new Citation(array.optJSONObject(i)));
            }
            return result;
        }
    }

    public static final class Paragraph {
        public final String heading;
        public final String text;
        public final String basis;
        public final List<Citation> citations;

        Paragraph(JSONObject json) {
            heading = text(json, "heading");
            this.text = json.optString("text");
            basis = text(json, "basis");
            citations = Citation.list(json.optJSONArray("citations"));
        }
    }

    public static final class Option {
        public final String id;
        public final String text;

        Option(JSONObject json) {
            id = json.optString("id");
            text = json.optString("text");
        }
    }

    public static class Question {
        public final String id;
        public final String question;
        public final List<Option> options = new ArrayList<>();
        public final List<Citation> citations;

        Question(JSONObject json) {
            id = json.has("questionId") ? json.optString("questionId") : json.optString("id");
            question = json.optString("question");
            JSONArray list = json.optJSONArray("options");
            for (int i = 0; list != null && i < list.length(); i++) {
                options.add(new Option(list.optJSONObject(i)));
            }
            citations = Citation.list(json.optJSONArray("citations"));
        }

        public String optionText(String optionId) {
            for (Option option : options) {
                if (option.id.equals(optionId)) {
                    return option.text;
                }
            }
            return "";
        }
    }

    /** Job.result in types.ts. */
    public static final class Result {
        public final boolean insufficientEvidence;
        public final List<Paragraph> paragraphs = new ArrayList<>();
        public final List<Question> questions = new ArrayList<>();
        public final Practice practice;
        public final int coveredPages;
        public final int totalPages;

        Result(JSONObject json) {
            insufficientEvidence = json.optBoolean("insufficientEvidence");
            JSONArray list = json.optJSONArray("paragraphs");
            for (int i = 0; list != null && i < list.length(); i++) {
                paragraphs.add(new Paragraph(list.optJSONObject(i)));
            }
            JSONArray qs = json.optJSONArray("questions");
            for (int i = 0; qs != null && i < qs.length(); i++) {
                questions.add(new Question(qs.optJSONObject(i)));
            }
            JSONObject p = json.optJSONObject("practice");
            practice = p == null ? null : new Practice(p);
            coveredPages = json.optInt("coveredPages");
            totalPages = json.optInt("totalPages");
        }
    }

    public static final class Job {
        public final String id;
        public final String courseId;
        public final String title;
        public final String courseTitle;
        public final String scopeTitle;
        public final String kind;
        public final String state;
        public final String stage;
        public final String errorCode;
        public final boolean stale;
        public final String createdAt;
        public final JSONObject request;
        public final Result result;

        public Job(JSONObject json) {
            id = json.optString("id");
            courseId = json.optString("courseId");
            title = text(json, "title");
            courseTitle = text(json, "courseTitle");
            scopeTitle = text(json, "scopeTitle");
            kind = json.optString("kind");
            state = json.optString("state");
            stage = json.optString("stage");
            errorCode = text(json, "errorCode");
            stale = json.optBoolean("stale");
            createdAt = json.optString("createdAt");
            JSONObject req = json.optJSONObject("request");
            request = req == null ? new JSONObject() : req;
            JSONObject res = json.optJSONObject("result");
            result = res == null ? null : new Result(res);
        }

        public String requestText(String key) {
            return text(request, key);
        }

        public static List<Job> list(JSONObject page) {
            List<Job> result = new ArrayList<>();
            JSONArray data = page == null ? null : page.optJSONArray("data");
            for (int i = 0; data != null && i < data.length(); i++) {
                result.add(new Job(data.optJSONObject(i)));
            }
            return result;
        }
    }

    public static final class Correction extends Question {
        public final String selectedOptionId;
        public final String correctOptionId;
        public final String explanation;

        Correction(JSONObject json) {
            super(json);
            selectedOptionId = json.optString("selectedOptionId");
            correctOptionId = json.optString("correctOptionId");
            explanation = json.optString("explanation");
        }

        public boolean right() {
            return selectedOptionId.equals(correctOptionId);
        }
    }

    public static final class Attempt {
        public final String id;
        public final String jobId;
        public final String title;
        public final String courseTitle;
        public final String createdAt;
        public final int correct;
        public final int total;
        public final List<Correction> corrections = new ArrayList<>();

        public Attempt(JSONObject json) {
            id = json.optString("id");
            jobId = json.optString("jobId");
            title = text(json, "title");
            courseTitle = text(json, "courseTitle");
            createdAt = json.optString("createdAt");
            correct = json.optInt("correct");
            total = json.optInt("total");
            JSONArray list = json.optJSONArray("corrections");
            for (int i = 0; list != null && i < list.length(); i++) {
                corrections.add(new Correction(list.optJSONObject(i)));
            }
        }

        public static List<Attempt> list(JSONObject page) {
            List<Attempt> result = new ArrayList<>();
            JSONArray data = page == null ? null : page.optJSONArray("data");
            for (int i = 0; data != null && i < data.length(); i++) {
                result.add(new Attempt(data.optJSONObject(i)));
            }
            return result;
        }
    }

    public static final class Task {
        public final String id;
        public final String kind;
        public final String title;
        public final String prompt;
        public final String given;
        public final List<Citation> citations;
        public final String starterCode;
        public final String runInstructions;
        public final String expectedOutput;
        public final List<String> steps;
        public final List<String[]> checks = new ArrayList<>();

        Task(JSONObject json) {
            id = json.optString("id");
            kind = json.optString("kind");
            title = json.optString("title");
            prompt = json.optString("prompt");
            given = json.optString("given");
            citations = Citation.list(json.optJSONArray("citations"));
            starterCode = text(json, "starterCode");
            runInstructions = text(json, "runInstructions");
            expectedOutput = text(json, "expectedOutput");
            steps = strings(json.optJSONArray("steps"));
            JSONArray list = json.optJSONArray("checks");
            for (int i = 0; list != null && i < list.length(); i++) {
                JSONObject check = list.optJSONObject(i);
                checks.add(new String[] {check.optString("input"), check.optString("expected")});
            }
        }

        public boolean coding() {
            return "coding".equals(kind);
        }
    }

    public static final class Practice {
        public final List<String> objectives;
        public final List<String> prerequisites;
        public final List<Task> tasks = new ArrayList<>();

        Practice(JSONObject json) {
            objectives = strings(json.optJSONArray("objectives"));
            prerequisites = strings(json.optJSONArray("prerequisites"));
            JSONArray list = json.optJSONArray("tasks");
            for (int i = 0; list != null && i < list.length(); i++) {
                tasks.add(new Task(list.optJSONObject(i)));
            }
        }
    }

    /** PracticeState in types.ts: hints, solution and attempts for one task. */
    public static final class TaskState {
        public final String id;
        public final int hintLevel;
        public final int hintCount;
        public final List<String> hints;
        public final boolean solutionViewed;
        public final boolean completed;
        public final String solution;
        public final String solutionCode;
        public final List<String> rubric;
        public final List<JSONObject> attempts = new ArrayList<>();

        TaskState(JSONObject json) {
            id = json.optString("id");
            hintLevel = json.optInt("hintLevel");
            hintCount = json.optInt("hintCount");
            hints = strings(json.optJSONArray("hints"));
            solutionViewed = json.optBoolean("solutionViewed");
            completed = text(json, "completedAt") != null;
            solution = text(json, "solution");
            solutionCode = text(json, "solutionCode");
            rubric = strings(json.optJSONArray("rubric"));
            JSONArray list = json.optJSONArray("attempts");
            for (int i = 0; list != null && i < list.length(); i++) {
                attempts.add(list.optJSONObject(i));
            }
        }

        public static TaskState find(JSONObject progress, String taskId) {
            JSONArray tasks = progress == null ? null : progress.optJSONArray("tasks");
            for (int i = 0; tasks != null && i < tasks.length(); i++) {
                JSONObject task = tasks.optJSONObject(i);
                if (taskId.equals(task.optString("id"))) {
                    return new TaskState(task);
                }
            }
            return null;
        }
    }

    public static final class Turn {
        public final String id;
        public final String question;
        public final String action;
        public final String jobId;
        public final String state;
        public final String stage;
        public final String errorCode;
        public final Result result;

        Turn(JSONObject json) {
            id = json.optString("id");
            question = json.optString("question");
            action = json.optString("action", "explain");
            jobId = json.optString("jobId");
            state = json.optString("state");
            stage = json.optString("stage");
            errorCode = text(json, "errorCode");
            JSONObject res = json.optJSONObject("result");
            result = res == null ? null : new Result(res);
        }
    }

    public static final class Conversation {
        public final String id;
        public final String title;
        public final String courseId;
        public final String courseTitle;
        public final String scopeTitle;
        public final String language;
        public final boolean feedback;
        public final JSONObject practice;
        public final List<Turn> turns = new ArrayList<>();
        public final int turnLimit;

        public Conversation(JSONObject json) {
            id = json.optString("id");
            title = json.optString("title");
            courseId = json.optString("courseId");
            courseTitle = json.optString("courseTitle");
            scopeTitle = json.optString("scopeTitle");
            language = json.optString("language", "en");
            feedback = json.optBoolean("isFeedback");
            practice = json.optJSONObject("practice");
            JSONArray list = json.optJSONArray("turns");
            for (int i = 0; list != null && i < list.length(); i++) {
                turns.add(new Turn(list.optJSONObject(i)));
            }
            turnLimit = json.optInt("turnLimit", 40);
        }

        public boolean busy() {
            for (Turn turn : turns) {
                if (pending(turn.state)) {
                    return true;
                }
            }
            return false;
        }
    }
}
