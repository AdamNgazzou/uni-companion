package tn.horizon.unicompanion.app;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.content.Context;

import tn.horizon.unicompanion.data.ApiException;
import tn.horizon.unicompanion.data.DemoBackend;

/** errorText() from mobile/src/api/client.ts, with French translations. */
public final class Errors {
    private Errors() {
    }

    public static String text(Context context, Throwable error) {
        if (error instanceof ApiException) {
            ApiException api = (ApiException) error;
            String code = api.code;
            if (DemoBackend.UNAVAILABLE.equals(code)) {
                return context.getString(R.string.error_demo);
            }
            if (api.status == 401) {
                return context.getString(R.string.error_401);
            }
            if (api.status == 404) {
                return context.getString(R.string.error_404);
            }
            if (api.status == 429) {
                return context.getString("study_limit".equals(code) ? R.string.error_study_limit : R.string.error_429);
            }
            int known = known(code);
            if (known != 0) {
                return context.getString(known);
            }
            if (api.status >= 500) {
                return context.getString(R.string.error_500);
            }
            return code.replace('_', ' ');
        }
        if (error instanceof IllegalStateException && "secure_storage_unavailable".equals(error.getMessage())) {
            return context.getString(R.string.error_secure_storage);
        }
        return context.getString(R.string.error_offline);
    }

    private static int known(String code) {
        switch (code) {
            case "conversation_busy": return R.string.error_conversation_busy;
            case "reminder_in_quiet_hours": return R.string.error_quiet_hours;
            case "invalid_timezone": return R.string.error_timezone;
            case "invalid_reminder": return R.string.error_reminder;
            case "revision_limit": return R.string.error_revision_limit;
            case "submit_before_completion": return R.string.error_submit_first;
            case "conversation_turn_limit": return R.string.error_turn_limit;
            case "conversation_limit": return R.string.error_conversation_limit;
            case "feedback_scope_too_large": return R.string.error_feedback_scope;
            case "question_too_long": return R.string.error_question_long;
            case "material_processing": return R.string.error_material_processing;
            case "scope_too_large": return R.string.error_scope_large;
            default: return 0;
        }
    }
}
