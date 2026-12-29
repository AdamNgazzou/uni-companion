#!/usr/bin/env python3
"""Build the mini-project hand-in: topic, actors, use cases, class diagram, EA diagram."""

from pathlib import Path

from reportlab.lib.colors import Color, white
from reportlab.lib.enums import TA_JUSTIFY, TA_LEFT
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle
from reportlab.lib.units import mm
from reportlab.platypus import (
    BaseDocTemplate,
    Frame,
    PageTemplate,
    Paragraph,
    Spacer,
    Flowable,
    PageBreak,
    KeepTogether,
)

OUT = str(Path(__file__).resolve().parent / "uni-companion-miniprojet.pdf")
BLUE = Color(7 / 255, 91 / 255, 1)
INK = Color(16 / 255, 21 / 255, 61 / 255)
MUTED = Color(98 / 255, 109 / 255, 140 / 255)
ORANGE = Color(1, 152 / 255, 46 / 255)
LINE = Color(0.78, 0.82, 0.89)
PAPER = Color(0.97, 0.98, 1)


def header_footer(canvas, doc):
    canvas.saveState()
    canvas.setFillColor(BLUE)
    canvas.rect(0, A4[1] - 16 * mm, A4[0], 16 * mm, fill=1, stroke=0)
    canvas.setFillColor(white)
    canvas.setFont("Times-Bold", 11)
    canvas.drawString(18 * mm, A4[1] - 10 * mm, "Uni Companion  —  mini-project")
    canvas.setFont("Times-Roman", 9)
    canvas.drawRightString(A4[0] - 18 * mm, A4[1] - 10 * mm, "Mobile development")
    canvas.setFillColor(MUTED)
    canvas.setFont("Times-Roman", 9)
    canvas.drawString(18 * mm, 10 * mm, "AdamNgazzou  ·  local course document")
    canvas.drawRightString(A4[0] - 18 * mm, 10 * mm, str(doc.page))
    canvas.restoreState()


def paint_box(c, title, lines, width, height):
    c.setStrokeColor(BLUE)
    c.setFillColor(white)
    c.setLineWidth(1)
    c.roundRect(0, 0, width, height, 4, fill=1, stroke=1)
    c.setFillColor(BLUE)
    c.rect(0, height - 16, width, 16, fill=1, stroke=0)
    c.setFillColor(white)
    c.setFont("Times-Bold", 9)
    c.drawString(6, height - 12, title)
    c.setFillColor(INK)
    c.setFont("Times-Roman", 8)
    y = height - 28
    for line in lines:
        c.drawString(6, y, line)
        y -= 11


class Diagram(Flowable):
    def __init__(self, painter, height):
        super().__init__()
        self.painter = painter
        self.diagram_height = height

    def wrap(self, aw, ah):
        self.available_width = aw
        return aw, self.diagram_height

    def draw(self):
        self.painter(self.canv, self.available_width, self.diagram_height)


def class_diagram(c, width, height):
    specs = [
        ("BaseActivity", ["account, role, language", "signOut(), load(work)"]),
        ("LoginActivity", ["welcome, sign in, register", "server first, then demo"]),
        ("MainActivity", ["Learn / Discuss / You", "Fragments + BottomNavigation"]),
        ("CourseActivity", ["preview, join, resources", "audio and video (demo)"]),
        ("ReaderActivity", ["PdfRenderer pages", "implicit intent: other app"]),
        ("ThreadActivity", ["replies, votes, options", "admin deletes any post"]),
        ("Backend", ["interface: request, download", "the /api/v1 contract"]),
        ("ApiClient", ["tokens, one shared refresh", "HttpURLConnection"]),
        ("DemoBackend", ["same paths from SQLite", "for the offline oral"]),
        ("Repository", ["per-account offline copy", "reads only when offline"]),
        ("CompanionDb", ["SQLiteOpenHelper v3", "demo data + response cache"]),
        ("AccessPolicy", ["canModerate(role)", "canAddCourse(role)"]),
    ]
    cols = 3
    gap_x = 8
    gap_y = 8
    box_w = (width - gap_x * (cols - 1)) / cols
    box_h = 48
    for index, (title, lines) in enumerate(specs):
        col = index % cols
        row = index // cols
        x = col * (box_w + gap_x)
        y = height - (row + 1) * (box_h + gap_y)
        c.saveState()
        c.translate(x, y)
        paint_box(c, title, lines, box_w, box_h)
        c.restoreState()
    c.setFillColor(MUTED)
    c.setFont("Times-Italic", 8)
    c.drawString(0, 8, "Every screen extends BaseActivity and reads through Repository, over ApiClient (server) or DemoBackend (SQLite).")


def entity(c, x, y, w, h, title, lines):
    c.setStrokeColor(BLUE)
    c.setFillColor(white)
    c.setLineWidth(1.2)
    c.rect(x, y, w, h, fill=1, stroke=1)
    c.setFillColor(BLUE)
    c.rect(x, y + h - 16, w, 16, fill=1, stroke=0)
    c.setFillColor(white)
    c.setFont("Times-Bold", 9)
    c.drawCentredString(x + w / 2, y + h - 12, title)
    c.setFillColor(INK)
    c.setFont("Times-Roman", 8)
    text_y = y + h - 28
    for line in lines:
        c.drawCentredString(x + w / 2, text_y, line)
        text_y -= 11


def diamond(c, x, y, w, h, label):
    cx, cy = x + w / 2, y + h / 2
    c.setStrokeColor(ORANGE)
    c.setFillColor(Color(1, 0.95, 0.86))
    c.setLineWidth(1.2)
    path = c.beginPath()
    path.moveTo(cx, y + h)
    path.lineTo(x + w, cy)
    path.lineTo(cx, y)
    path.lineTo(x, cy)
    path.close()
    c.drawPath(path, fill=1, stroke=1)
    c.setFillColor(INK)
    c.setFont("Times-Bold", 8)
    c.drawCentredString(cx, cy - 3, label)


def ea_diagram(c, width, height):
    entity_w, entity_h = 150, 78
    left = 8
    right = width - entity_w - 8
    user_y = height - entity_h - 8
    course_y = user_y
    post_y = 36
    material_y = 36
    entity(c, left, user_y, entity_w, entity_h, "USER", ["id", "name, email", "password_hash, role"])
    entity(c, right, course_y, entity_w, entity_h, "COURSE", ["id", "title", "description"])
    entity(c, left, post_y, entity_w, entity_h, "POST", ["id, title, body, kind", "author_id → USER, anonymous", "parent_id → POST (reply)"])
    entity(c, right, material_y, entity_w, entity_h, "MATERIAL", ["id, title, kind", "kind: pdf | audio | video", "course_id → COURSE"])

    c.setStrokeColor(BLUE)
    c.setLineWidth(1)
    mid_x = width / 2 - 28
    enroll_y = user_y + 18
    c.line(left + entity_w, user_y + 40, mid_x, user_y + 38)
    c.line(mid_x + 56, user_y + 38, right, user_y + 40)
    write_y = (user_y + post_y + entity_h) / 2 - 10
    user_cx = left + entity_w / 2
    c.line(user_cx, user_y, user_cx, write_y + 36)
    c.line(user_cx, write_y, user_cx, post_y + entity_h)
    course_cx = right + entity_w / 2
    offer_y = (course_y + material_y + entity_h) / 2 - 10
    c.line(course_cx, course_y, course_cx, offer_y + 36)
    c.line(course_cx, offer_y, course_cx, material_y + entity_h)

    diamond(c, mid_x, enroll_y, 56, 40, "enrolls")
    diamond(c, left + 46, write_y, 58, 36, "writes")
    diamond(c, right + 46, offer_y, 58, 36, "offers")
    c.setFillColor(INK)
    c.setFont("Times-Roman", 8)
    c.drawString(left + entity_w + 4, user_y + 46, "0,N")
    c.drawRightString(right - 4, user_y + 46, "0,N")
    c.drawString(user_cx + 8, user_y - 14, "1,1")
    c.drawString(user_cx + 8, post_y + entity_h + 6, "0,N")
    c.drawString(course_cx + 8, course_y - 14, "1,1")
    c.drawString(course_cx + 8, material_y + entity_h + 6, "1,N")

    c.setFillColor(MUTED)
    c.setFont("Times-Italic", 8)
    c.drawString(0, 24, "enrolls is stored as enrollments(user_id, course_id), primary key of both columns.")
    c.drawString(0, 12, "A course contains posts (COURSE 1,1 — 0,N POST); a thread has replies (POST 0,1 — 0,N POST).")
    c.drawString(0, 0, "response_cache(account_id, path, body) keeps the server's answers per account for offline reading.")


def styles():
    body = ParagraphStyle(
        "body",
        fontName="Times-Roman",
        fontSize=11,
        leading=14,
        textColor=INK,
        alignment=TA_JUSTIFY,
        spaceAfter=8,
    )
    h1 = ParagraphStyle(
        "h1",
        fontName="Times-Bold",
        fontSize=16,
        leading=20,
        textColor=BLUE,
        spaceBefore=6,
        spaceAfter=8,
    )
    h2 = ParagraphStyle(
        "h2",
        fontName="Times-Bold",
        fontSize=12,
        leading=15,
        textColor=INK,
        spaceBefore=8,
        spaceAfter=3,
    )
    small = ParagraphStyle(
        "small",
        fontName="Times-Roman",
        fontSize=10,
        leading=13,
        textColor=INK,
        alignment=TA_LEFT,
        spaceAfter=2,
    )
    return body, h1, h2, small


def use_case(h2, small, name, actor, pre, flow, post, alt):
    return KeepTogether([
        Paragraph(name, h2),
        Paragraph(f"<b>Actor.</b> {actor}", small),
        Paragraph(f"<b>Precondition.</b> {pre}", small),
        Paragraph(f"<b>Main flow.</b> {flow}", small),
        Paragraph(f"<b>Postcondition.</b> {post}", small),
        Paragraph(f"<b>Alternative.</b> {alt}", small),
        Spacer(1, 4),
    ])


def main():
    body, h1, h2, small = styles()
    doc = BaseDocTemplate(
        OUT,
        pagesize=A4,
        leftMargin=18 * mm,
        rightMargin=18 * mm,
        topMargin=22 * mm,
        bottomMargin=16 * mm,
        title="Uni Companion mini-project",
        author="AdamNgazzou",
    )
    frame = Frame(doc.leftMargin, doc.bottomMargin, doc.width, doc.height, id="main")
    doc.addPageTemplates([PageTemplate(id="main", frames=[frame], onPage=header_footer)])

    story = [
        Paragraph("1. Project topic", h1),
        Paragraph(
            "Uni Companion is a university study application for Horizon University. "
            "A student signs in, joins courses, reads the course PDFs, asks the AI tutor, takes "
            "quizzes and practice labs, and talks with classmates in the discussions, by name or "
            "anonymously. An administrator does the same and can also add a course, recognise a "
            "student course, review reports and delete any message.",
            body,
        ),
        Paragraph(
            "The same topic exists twice in the project folder. <b>mobile/</b> is the React Native "
            "application (Expo SDK 58, Expo Router on top of React Navigation, remote PostgreSQL "
            "through the .NET API). <b>android/</b> is the Android version required by the native "
            "labs, with the same screens and design. It is written in Java, with XML views, "
            "explicit and implicit intents, resource qualifiers, and SQLite. Signed in to the .NET "
            "server it shows the same data and keeps a copy per account for offline reading; with "
            "no server, the two demo accounts run entirely from the local SQLite database.",
            body,
        ),
        Paragraph(
            "The Android version follows the labs: Lab 1 (activity), Lab 2 (views and click events), "
            "Lab 3 (explicit and implicit intents), and the chapters on menus, alternative resources "
            "(values-fr, drawable density folders) and SQLite. The three tabs are Fragments under a "
            "BottomNavigationView; every other screen is an Activity reached by an explicit intent.",
            body,
        ),
        Paragraph("2. Actors", h1),
        Paragraph(
            "<b>Student.</b> A registered learner. The seeded account is Amina Ben Ali, "
            "amina.benali@horizon.tn. A student can sign in, browse and join courses, read materials, "
            "study with the AI tools, and post or reply in the discussions, even anonymously. A "
            "student can delete only their own messages, and cannot add a course or review reports.",
            body,
        ),
        Paragraph(
            "<b>Administrator.</b> A staff account. The seeded account is Sami Trabelsi, "
            "sami.trabelsi@horizon.tn. An administrator can do everything a student can do, and "
            "can also add a course, recognise a student course, review reports and delete anyone's "
            "message. The role comes from the server account (or the users table in the demo). "
            "AccessPolicy checks it before showing those rows and options and again before the "
            "request, and the server checks it once more.",
            body,
        ),
        Paragraph("3. Use-case specifications", h1),
    ]
    cases = [
        ("UC1 — Sign in",
         "Student or administrator.",
         "The application is installed. A server address is set, or the demo database exists.",
         "The person types an email and a password and presses Sign in. ApiClient posts them to /accounts/login and keeps the refresh token in encrypted storage. If the server can't be reached, or doesn't know the two demo addresses, CompanionDb checks the SHA-256 hash of a demo account instead.",
         "MainActivity opens on Learn with the person's first name. The You tab shows the administrator rows only for the admin role.",
         "A wrong password shows an error and stays on the sign-in page. Register, email confirmation and password reset use the server."),
        ("UC2 — Browse and join courses",
         "Student or administrator.",
         "The person is signed in.",
         "Learn lists My courses or Discover, with a search field. A course card opens CourseActivity with an explicit intent carrying the course id. The preview says how many resources it holds; Join this course posts /courses/{id}/join.",
         "Resources, grouped by chapter, and the course discussions open once the person has joined. An administrator can open them without joining.",
         "Offline, the last saved copy is shown with a note. Joining needs the server or the demo database."),
        ("UC3 — Read a material",
         "Student or administrator.",
         "The person can read the course.",
         "A PDF row opens MaterialActivity, then ReaderActivity, which downloads the PDF and draws one page at a time with PdfRenderer. Open in another app sends an implicit ACTION_VIEW intent through FileProvider. In the demo, audio and video rows play the raw resources.",
         "The page shows, with zoom and Previous / Next. The PDF stays available offline.",
         "If no application can open a PDF, a message says so."),
        ("UC4 — Study with the AI",
         "Student or administrator, signed in to the server.",
         "The course has indexed PDFs.",
         "From a material the person asks for a summary, a quiz, a practice set or the course tutor. The request is sent once with an Idempotency-Key; JobActivity polls the session every 2.5 seconds until it is ready.",
         "The summary links each paragraph to its PDF pages. The quiz is scored by the server and missed questions join the revision queue.",
         "The demo answers that this needs the server. A failed session can be started again."),
        ("UC5 — Discuss",
         "Student or administrator.",
         "The person is signed in.",
         "Discuss lists threads by course, recent or top, and kind. Start a conversation or Add your reply opens ComposeActivity, which saves a draft while the person types and can post anonymously.",
         "The thread or reply appears. An anonymous post shows Anonymous student to everyone else.",
         "An empty title or message is refused. Offline, posting fails with a message; nothing is queued."),
        ("UC6 — Delete a message",
         "The author, or an administrator.",
         "A post is visible.",
         "Post options shows Delete for the author and Delete as moderator for an administrator (AccessPolicy.canModerate). After confirming, DELETE /community/posts/{id} redacts it.",
         "The post shows Deleted contribution; other replies stay.",
         "A student never sees the moderator option on someone else's post, and the server refuses it anyway."),
        ("UC7 — Add a course",
         "Administrator.",
         "The person opened You, Add a course. A student who reaches the screen is sent back.",
         "The person types a title and a description and presses Add course (POST /courses, or an insert with its three demo materials in one transaction).",
         "The course appears in Learn, Discover.",
         "A missing title or description shows an error and writes nothing."),
        ("UC8 — Switch language",
         "Student or administrator.",
         "Strings exist in res/values and res/values-fr.",
         "You, Language opens a PopupMenu from res/menu/language.xml. The choice is saved and the activity is recreated with the matching resources.",
         "Every label is in the chosen language, including the demo's material titles.",
         "Images have density qualifiers (drawable-mdpi to drawable-xxxhdpi), chosen by the screen."),
    ]
    for case in cases:
        story.append(use_case(h2, small, *case))

    story.append(Paragraph("4. Class diagram", h1))
    story.append(Paragraph(
        "The diagram matches the Java types in android/app/src/main/java/tn/horizon/unicompanion. "
        "Rules that must be tested without a phone (AccessPolicy, PasswordHasher) do not import Android.",
        body,
    ))
    story.append(Diagram(class_diagram, 250))
    story.append(Spacer(1, 8))
    story.append(Paragraph("5. Database design — entity-association model", h1))
    story.append(Paragraph(
        "SQLite database unicompanion.db, created by CompanionDb. Foreign keys are enabled. "
        "Passwords are stored as SHA-256 hashes. The React Native application uses the remote "
        "PostgreSQL model of the same idea (users, courses, membership, messages); this diagram "
        "is the local Android schema used in the oral.",
        body,
    ))
    story.append(Diagram(ea_diagram, 280))
    story.append(PageBreak())
    story.append(Paragraph("Annex — ten-minute Android walkthrough", h1))
    story.append(Paragraph(
        "Android Studio is not required to have written the project. The JDK 21 and the Android "
        "SDK are already installed on the lab PC. Open the android folder, or install the debug APK. "
        "The sign-in screen prints the accounts.",
        body,
    ))
    for line in [
        "1. I already have an account. Sign in as amina.benali@horizon.tn / Student123. You has no Add a course row.",
        "2. Learn, Discover, Mobile Development. Join. Play the audio and the video, open the PDF, then Open in another app.",
        "3. Discuss: open the Machine Learning thread and reply. Sami's reply has no Delete for a student.",
        "4. You, Language, Français, then English. The strings change.",
        "5. Sign out. Sign in as sami.trabelsi@horizon.tn / Admin123.",
        "6. You, Add a course; Learn, Discover shows it. In the thread, Post options, Delete as moderator.",
    ]:
        story.append(Paragraph(line, small))
    story.append(Spacer(1, 8))
    story.append(Paragraph(
        "Navigation in the React Native application is the external library React Navigation, used "
        "through Expo Router. Navigation in the Android application is explicit intents between "
        "activities, which is what Lab 3 teaches, Fragments for the three tabs, and one implicit "
        "intent to open a PDF in another application.",
        body,
    ))

    doc.build(story)
    print(OUT)


if __name__ == "__main__":
    main()
