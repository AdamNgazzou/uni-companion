package tn.horizon.unicompanion;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

import tn.horizon.unicompanion.data.ApiException;
import tn.horizon.unicompanion.data.Backend;

/** Canned /api/v1 answers shaped like the .NET API, so server-only screens can be captured. */
final class FixtureBackend implements Backend {
    private static final String CITE = "{\"chunkId\":\"c1\",\"materialId\":\"m1\",\"versionId\":\"v1\",\"fileName\":\"3f2a9c1d-1-ML_Chapter_2.pdf\",\"page\":4,\"quote\":\"Classification assigns a label from a fixed set; regression estimates a continuous value.\"}";

    static final String ME = "{\"id\":\"u1\",\"email\":\"amina.benali@horizon.tn\",\"displayName\":\"Amina Ben Ali\",\"university\":\"Horizon University\",\"roles\":[\"Student\"]}";

    @Override
    public Object request(String method, String path, JSONObject body, String key) throws ApiException {
        String route = path.split("\\?")[0];
        switch (route) {
            case "/accounts/me": return json(ME);
            case "/activity/count": return json("{\"count\":3}");
            case "/study-jobs": return json("{\"total\":2,\"data\":[" + job("j1", "summary", "succeeded") + "," + job("j2", "quiz", "running") + "]}");
            case "/study-jobs/j1": return json(job("j1", "summary", "succeeded"));
            case "/study-jobs/j2": return json(job("j2", "quiz", "succeeded"));
            case "/study-jobs/j3": return json(job("j3", "practice", "succeeded"));
            case "/quiz-attempts/a1": return json(attempt());
            case "/practice/j3/progress": return json("{\"tasks\":[{\"id\":\"t1\",\"hintLevel\":1,\"hintCount\":3,\"hints\":[\"Start from the type of the target variable.\"],\"solutionViewed\":false,\"attempts\":[]}]}");
            case "/tutor/conversations/c1": return json(conversation());
            case "/learning/progress": return json("{\"savedSessions\":7,\"quizAttempts\":4,\"quizzesAttempted\":3,\"writtenTasksAttempted\":2,\"codingLabsAttempted\":1,\"practiceAttempts\":5,\"assistedTasks\":2,\"selfCompletedTasks\":1,\"feedbackConversations\":2}");
            case "/learning/revision": return json("{\"total\":1,\"dueCount\":1,\"page\":1,\"data\":[{\"key\":\"k1\",\"kind\":\"quiz\",\"title\":\"Which task predicts a number?\",\"topic\":\"Regression\",\"note\":\"\",\"state\":\"active\",\"courseTitle\":\"Machine Learning\",\"attemptId\":\"a1\",\"questionId\":\"q2\",\"createdAt\":\"2026-12-28T10:00:00Z\"}]}");
            case "/activity": return json("{\"total\":2,\"unreadCount\":1,\"page\":1,\"limit\":20,\"data\":[{\"id\":\"e1\",\"kind\":\"reply\",\"title\":\"Sami replied to your question\",\"detail\":\"Classification or regression?\",\"createdAt\":\"2026-12-29T08:00:00Z\",\"updatedAt\":\"2026-12-29T08:00:00Z\"},{\"id\":\"e2\",\"kind\":\"study_completed\",\"title\":\"Your summary is ready\",\"detail\":\"ML Chapter 2\",\"createdAt\":\"2026-12-28T08:00:00Z\",\"updatedAt\":\"2026-12-28T08:00:00Z\",\"readAt\":\"2026-12-28T09:00:00Z\"}]}");
            default: throw new ApiException(404, "not_found");
        }
    }

    @Override
    public byte[] download(String path) throws ApiException {
        throw new ApiException(404, "not_found");
    }

    private static String job(String id, String kind, String state) {
        String result;
        if ("quiz".equals(kind)) {
            result = "{\"kind\":\"quiz\",\"insufficientEvidence\":false,\"coveredPages\":6,\"totalPages\":6,\"questions\":["
                    + "{\"id\":\"q1\",\"question\":\"Which task predicts a category?\",\"options\":[{\"id\":\"o1\",\"text\":\"Classification\"},{\"id\":\"o2\",\"text\":\"Regression\"},{\"id\":\"o3\",\"text\":\"Clustering\"}],\"citations\":[" + CITE + "]},"
                    + "{\"id\":\"q2\",\"question\":\"Which task predicts a number?\",\"options\":[{\"id\":\"o4\",\"text\":\"Classification\"},{\"id\":\"o5\",\"text\":\"Regression\"}],\"citations\":[" + CITE + "]}]}";
        } else if ("practice".equals(kind)) {
            result = "{\"kind\":\"practice\",\"insufficientEvidence\":false,\"coveredPages\":6,\"totalPages\":6,\"practice\":{\"mode\":\"mixed\",\"language\":\"en\",\"objectives\":[\"Tell classification from regression\",\"Choose a loss for each\"],\"prerequisites\":[\"Python 3\"],\"tasks\":[{\"id\":\"t1\",\"kind\":\"written\",\"title\":\"Pick the right task\",\"prompt\":\"A bank wants to predict whether a loan will be repaid. Which task is it, and why?\",\"given\":\"Past loans with a repaid / defaulted label.\",\"citations\":[" + CITE + "],\"steps\":[],\"checks\":[]}]}}";
        } else {
            result = "{\"kind\":\"summary\",\"insufficientEvidence\":false,\"coveredPages\":5,\"totalPages\":6,\"paragraphs\":["
                    + "{\"heading\":\"Two kinds of prediction\",\"text\":\"**Classification** predicts a category, such as spam or not spam. **Regression** predicts a number, such as a price.\",\"citations\":[" + CITE + "]},"
                    + "{\"heading\":\"How they learn\",\"text\":\"Both learn from labelled examples and are judged on data they have not seen.\",\"citations\":[" + CITE + "]}]}";
        }
        return "{\"id\":\"" + id + "\",\"courseId\":\"c1\",\"title\":\"ML Chapter 2\",\"courseTitle\":\"Machine Learning\",\"scopeTitle\":\"ML Chapter 2\","
                + "\"kind\":\"" + kind + "\",\"state\":\"" + state + "\",\"stage\":\"Reading your sources\",\"createdAt\":\"2026-12-28T10:00:00Z\","
                + "\"request\":{\"kind\":\"" + kind + "\",\"language\":\"en\",\"materialId\":\"m1\",\"count\":5},"
                + "\"result\":" + ("succeeded".equals(state) ? result : "null") + "}";
    }

    private static String attempt() {
        return "{\"id\":\"a1\",\"jobId\":\"j2\",\"title\":\"ML Chapter 2\",\"courseTitle\":\"Machine Learning\",\"createdAt\":\"2026-12-28T10:00:00Z\",\"correct\":1,\"total\":2,\"corrections\":["
                + "{\"questionId\":\"q1\",\"question\":\"Which task predicts a category?\",\"options\":[{\"id\":\"o1\",\"text\":\"Classification\"},{\"id\":\"o2\",\"text\":\"Regression\"}],\"selectedOptionId\":\"o1\",\"correctOptionId\":\"o1\",\"explanation\":\"A category is a label from a fixed set.\",\"citations\":[" + CITE + "]},"
                + "{\"questionId\":\"q2\",\"question\":\"Which task predicts a number?\",\"options\":[{\"id\":\"o4\",\"text\":\"Classification\"},{\"id\":\"o5\",\"text\":\"Regression\"}],\"selectedOptionId\":\"o4\",\"correctOptionId\":\"o5\",\"explanation\":\"Regression estimates a continuous value.\",\"citations\":[" + CITE + "]}]}";
    }

    private static String conversation() {
        return "{\"id\":\"c1\",\"title\":\"Classification\",\"courseId\":\"c1\",\"courseTitle\":\"Machine Learning\",\"scopeTitle\":\"ML Chapter 2\",\"language\":\"en\",\"isFeedback\":false,\"turnLimit\":40,\"turns\":["
                + "{\"id\":\"t1\",\"ordinal\":1,\"question\":\"Why is spam detection classification?\",\"action\":\"explain\",\"jobId\":\"x1\",\"state\":\"succeeded\",\"stage\":\"\",\"result\":{\"kind\":\"tutor\",\"insufficientEvidence\":false,\"coveredPages\":1,\"totalPages\":1,\"paragraphs\":[{\"text\":\"Because the answer is one of two **labels**: spam or not spam.\",\"basis\":\"course_sources\",\"citations\":[" + CITE + "]}]}}]}";
    }

    private static Object json(String text) {
        try {
            return new JSONTokener(text).nextValue();
        } catch (JSONException e) {
            throw new IllegalStateException(text, e);
        }
    }
}
