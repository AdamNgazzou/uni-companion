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
        ("BaseActivity", ["session extras", "language menu, logout"]),
        ("LoginActivity", ["login(View)", "explicit intent to Home"]),
        ("HomeActivity", ["course list", "admin button if role allows"]),
        ("CourseActivity", ["enroll, posts, materials", "implicit intent for the PDF"]),
        ("AdminActivity", ["addCourse()", "refuses a student"]),
        ("CompanionDb", ["SQLiteOpenHelper", "users, courses, posts"]),
        ("AccessPolicy", ["canModerate(role)", "canAddCourse(role)"]),
        ("PasswordHasher", ["sha256(password)", "no Android dependency"]),
        ("User", ["id, name, email, role"]),
        ("Course", ["id, title, description"]),
        ("Post", ["id, author, body"]),
        ("Material", ["id, title, kind"]),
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
    c.drawString(0, 8, "Activities inherit BaseActivity. CompanionDb stores User, Course, Post and Material.")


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
    entity(c, left, post_y, entity_w, entity_h, "POST", ["id, body", "author_id → USER", "course_id → COURSE"])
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
    c.drawString(0, 12, "enrolls is stored as enrollments(user_id, course_id), primary key of both columns.")
    c.drawString(0, 0, "A course also contains posts: COURSE 1,1 —— contains —— 0,N POST.")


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
            "A student signs in, opens a course, reads a manual, listens to a short audio clip, "
            "watches a short video, and writes in the course discussion. An administrator does "
            "the same and can also add a course and delete a message.",
            body,
        ),
        Paragraph(
            "The same topic exists twice in the project folder. <b>mobile/</b> is the React Native "
            "application (Expo SDK 58, Expo Router on top of React Navigation, remote PostgreSQL "
            "through the .NET API). <b>android/</b> is the Android version required by the native "
            "labs. It is written in Java, with XML views, explicit and implicit intents, resource "
            "qualifiers, and a local SQLite database. The Android demo does not need the server: "
            "the database is created and filled on the phone the first time the application opens.",
            body,
        ),
        Paragraph(
            "The Android version follows the labs: Lab 1 (activity), Lab 2 (views and click events), "
            "Lab 3 (explicit and implicit intents), and the chapters on menus, alternative resources "
            "(values-fr, drawable density folders) and SQLite. It is the course-sized version of the "
            "product, not a copy of the AI tutor.",
            body,
        ),
        Paragraph("2. Actors", h1),
        Paragraph(
            "<b>Student.</b> A registered learner. The seeded account is Amina Ben Ali, "
            "amina.benali@horizon.tn. A student can sign in, browse courses, join a course, open "
            "materials, and post a message. A student cannot open the administrator screen, add a "
            "course, or delete a message.",
            body,
        ),
        Paragraph(
            "<b>Administrator.</b> A staff account. The seeded account is Sami Trabelsi, "
            "sami.trabelsi@horizon.tn. An administrator can do everything a student can do, and "
            "can also add a course and delete a discussion message. The role is a column in the "
            "users table. The application checks it before showing the administrator button and "
            "again before the insert or the delete.",
            body,
        ),
        Paragraph("3. Use-case specifications", h1),
    ]
    cases = [
        ("UC1 — Sign in",
         "Student or administrator.",
         "The application has created the SQLite database and the two seeded accounts.",
         "The person types an email and a password and presses Sign in. LoginActivity reads the users table, compares the SHA-256 hash, and starts HomeActivity with an explicit intent that carries the user id, name and role.",
         "HomeActivity shows the person's name and role. The administrator button is visible only when the role is admin.",
         "An empty form or a wrong password leaves the person on the login screen and shows an error. The password itself is not stored."),
        ("UC2 — Browse courses",
         "Student or administrator.",
         "The person is signed in.",
         "HomeActivity queries the courses table and shows the titles in a list. A click builds an explicit intent to CourseActivity with the course id.",
         "The course title and description come from the database.",
         "If the course id is missing, CourseActivity closes."),
        ("UC3 — Join a course",
         "Student or administrator.",
         "A course is open.",
         "The person presses Join this course. CompanionDb inserts a row in enrollments. The button label becomes Joined.",
         "The pair (user id, course id) is stored. Repeating the action does not create a second row.",
         "A role that is neither student nor admin cannot enroll. AccessPolicy.canEnroll decides that."),
        ("UC4 — Open a material",
         "Student or administrator.",
         "The course has material rows. kind is pdf, audio or video.",
         "CourseActivity builds one button per material row. Audio starts the raw welcome clip. Video starts the raw introduction clip. PDF copies assets/manual.pdf into the cache and sends an implicit ACTION_VIEW intent through FileProvider.",
         "The person hears the clip, sees the video, or the phone opens a PDF viewer.",
         "If no application can display a PDF, a message says so. The file remains in the application assets."),
        ("UC5 — Post a message",
         "Student or administrator.",
         "A course is open.",
         "The person types a message and presses Send. CompanionDb inserts a post linked to the course and the author.",
         "The message appears in the list with the author's name.",
         "An empty message is ignored."),
        ("UC6 — Delete a message",
         "Administrator.",
         "The person is signed in as an administrator and a post is visible.",
         "A Delete button is shown only when AccessPolicy.canModerate is true. The person confirms in a dialog. CompanionDb deletes that post id.",
         "The message disappears from the list.",
         "A student does not see the button. The delete method is not called for a student."),
        ("UC7 — Add a course",
         "Administrator.",
         "The person opened AdminActivity. A student who reaches this screen is sent back.",
         "The person types a title and a description and presses Add course. The insert of the course and its three material rows is one transaction.",
         "The new course is in the list when the person returns home.",
         "A missing title or description shows an error and writes nothing."),
        ("UC8 — Switch language",
         "Student or administrator, including the login screen.",
         "strings exist in res/values and res/values-fr.",
         "The person chooses English or Français in the options menu. The choice is saved and the activity is recreated. Android loads the matching string resources.",
         "Labels, buttons and errors are in the chosen language. Material buttons use those strings too.",
         "The logo file also has density qualifiers (drawable-mdpi through drawable-xxxhdpi), chosen by the screen, not by this menu."),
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
        "1. Sign in as amina.benali@horizon.tn / Student123. There is no Administrator button.",
        "2. Open Mobile Development. Join the course. Play the audio, play the video, open the PDF.",
        "3. Send a message. A student has no Delete button.",
        "4. Menu, Français, then English. The strings change.",
        "5. Log out. Sign in as sami.trabelsi@horizon.tn / Admin123.",
        "6. Add a course, go back, and see it in the list. Open Machine Learning and delete a message.",
    ]:
        story.append(Paragraph(line, small))
    story.append(Spacer(1, 8))
    story.append(Paragraph(
        "Navigation in the React Native application is the external library React Navigation, used "
        "through Expo Router. Navigation in the Android application is explicit intents between "
        "activities, which is what Lab 3 teaches, plus one implicit intent to view the manual.",
        body,
    ))

    doc.build(story)
    print(OUT)


if __name__ == "__main__":
    main()
