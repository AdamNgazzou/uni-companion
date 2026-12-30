package tn.horizon.unicompanion;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import tn.horizon.unicompanion.data.Account;
import tn.horizon.unicompanion.data.Profile;
import tn.horizon.unicompanion.data.Repository;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

import static org.junit.Assert.assertNotNull;

/**
 * Opens each screen with the seeded demo data and saves a screenshot, so the design can be
 * compared with the React Native app without a phone. CI uploads the PNGs as an artifact.
 */
@RunWith(AndroidJUnit4.class)
public class ScreensTest {
    private final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
    private final Context context = instrumentation.getTargetContext();

    @After
    public void resetLanguage() {
        LocaleHelper.setLanguage(context, "en");
    }

    @Test
    public void welcomeAndSignIn() throws IOException {
        CompanionApp.of(context).signOut();
        try (ActivityScenario<LoginActivity> scenario = ActivityScenario.launch(LoginActivity.class)) {
            capture("01-welcome");
            scenario.onActivity(a -> a.findViewById(R.id.have_account).performClick());
            capture("02-sign-in");
            scenario.onActivity(a -> a.findViewById(R.id.back).performClick());
            scenario.onActivity(a -> a.findViewById(R.id.start).performClick());
            capture("02-register");
        }
    }

    @Test
    public void studentTabs() throws IOException {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(student(MainActivity.class))) {
            capture("03-learn");
            scenario.onActivity(a -> a.findViewById(R.id.filter_all).performClick());
            capture("04-learn-discover");
            selectTab(scenario, R.id.tab_discuss);
            capture("05-discuss");
            selectTab(scenario, R.id.tab_you);
            capture("06-you");
            scrollToEnd(scenario);
            capture("06-you-end");
        }
    }

    @Test
    public void courseSpace() throws IOException {
        Intent intent = student(CourseActivity.class).putExtra(Session.COURSE_ID, "2");
        try (ActivityScenario<CourseActivity> scenario = ActivityScenario.launch(intent)) {
            capture("07-course");
            scrollToEnd(scenario);
            capture("07-course-end");
        }
    }

    @Test
    public void administrator() throws IOException {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(admin(MainActivity.class))) {
            selectTab(scenario, R.id.tab_you);
            capture("08-you-admin");
        }
        try (ActivityScenario<AdminActivity> scenario = ActivityScenario.launch(admin(AdminActivity.class))) {
            capture("09-admin");
        }
    }

    @Test
    public void discussion() throws IOException {
        try (ActivityScenario<ThreadActivity> scenario = ActivityScenario.launch(
                student(ThreadActivity.class).putExtra(ThreadActivity.ID, "1"))) {
            capture("11-thread");
        }
        try (ActivityScenario<ComposeActivity> scenario = ActivityScenario.launch(student(ComposeActivity.class))) {
            capture("12-compose");
        }
        Intent reader = student(ReaderActivity.class)
                .putExtra(Session.MATERIAL_ID, "pdf-2").putExtra(Session.VERSION_ID, "demo");
        try (ActivityScenario<ReaderActivity> scenario = ActivityScenario.launch(reader)) {
            capture("13-reader");
        }
        Intent material = student(MaterialActivity.class).putExtra(Session.MATERIAL_ID, "pdf-2")
                .putExtra(Session.VERSION_ID, "demo").putExtra(Session.TITLE, "Course manual (PDF)");
        try (ActivityScenario<MaterialActivity> scenario = ActivityScenario.launch(material)) {
            capture("14-material");
        }
    }

    @Test
    public void studyScreens() throws Exception {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(server(MainActivity.class))) {
            capture("15-learn-server");
            selectTab(scenario, R.id.tab_you);
            capture("16-you-server");
        }
        capture(JobActivity.class, "17-summary", JobActivity.ID, "j1");
        capture(JobActivity.class, "18-quiz", JobActivity.ID, "j2");
        capture(JobActivity.class, "19-practice", JobActivity.ID, "j3");
        capture(AttemptActivity.class, "20-attempt", AttemptActivity.ID, "a1");
        try (ActivityScenario<TutorActivity> scenario = ActivityScenario.launch(
                TutorActivity.forConversation(context, "c1").setClass(context, TutorActivity.class))) {
            server(TutorActivity.class);
            capture("21-tutor");
        }
        capture(ProgressActivity.class, "22-progress", null, null);
        capture(RevisionActivity.class, "23-revision", null, null);
        capture(ActivityActivity.class, "24-activity", null, null);
    }

    /** A server account whose answers come from {@link FixtureBackend}. */
    private Intent server(Class<? extends Activity> screen) throws Exception {
        CompanionApp app = CompanionApp.of(context);
        app.useAccount(new Account(Account.Mode.SERVER, Profile.from(new org.json.JSONObject(FixtureBackend.ME)),
                new Repository(new FixtureBackend(), null, "u1")));
        return new Intent(context, screen);
    }

    private void capture(Class<? extends Activity> screen, String name, String key, String value) throws Exception {
        Intent intent = server(screen);
        if (key != null) {
            intent.putExtra(key, value);
        }
        try (ActivityScenario<Activity> scenario = ActivityScenario.launch(intent)) {
            capture(name);
        }
    }

    @Test
    public void french() throws IOException {
        LocaleHelper.setLanguage(context, "fr");
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(student(MainActivity.class))) {
            capture("10-learn-fr");
        }
    }

    /** The demo accounts, signed in the way LoginActivity does when no server answers. */
    private Intent student(Class<? extends Activity> screen) {
        return session(screen, "amina.benali@horizon.tn", "Student123");
    }

    private Intent admin(Class<? extends Activity> screen) {
        return session(screen, "sami.trabelsi@horizon.tn", "Admin123");
    }

    private Intent session(Class<? extends Activity> screen, String email, String password) {
        CompanionApp app = CompanionApp.of(context);
        app.signedInToDemo(app.database().findUser(email, password));
        return new Intent(context, screen);
    }

    private static void selectTab(ActivityScenario<MainActivity> scenario, int tab) {
        scenario.onActivity(a -> ((BottomNavigationView) a.findViewById(R.id.tabs)).setSelectedItemId(tab));
    }

    private static <A extends Activity> void scrollToEnd(ActivityScenario<A> scenario) {
        scenario.onActivity(a -> {
            ScrollView scroll = findScroll(a.getWindow().getDecorView());
            if (scroll != null) {
                scroll.fullScroll(View.FOCUS_DOWN);
            }
        });
    }

    private static ScrollView findScroll(View view) {
        if (view instanceof ScrollView) {
            return (ScrollView) view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                ScrollView found = findScroll(group.getChildAt(i));
                if (found != null && found.isShown()) {
                    return found;
                }
            }
        }
        return null;
    }

    private void capture(String name) throws IOException {
        instrumentation.waitForIdleSync();
        SystemClock.sleep(700);
        Bitmap bitmap = instrumentation.getUiAutomation().takeScreenshot();
        assertNotNull(bitmap);
        File directory = outputDirectory();
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("Cannot create " + directory);
        }
        try (FileOutputStream out = new FileOutputStream(new File(directory, name + ".png"))) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    /** AGP pulls this directory into build/outputs/connected_android_test_additional_output. */
    private File outputDirectory() {
        Bundle arguments = InstrumentationRegistry.getArguments();
        String additional = arguments.getString("additionalTestOutputDir");
        return additional != null ? new File(additional) : new File(context.getExternalFilesDir(null), "screens");
    }
}
