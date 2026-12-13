"""Run against a disposable local backend: python3 scripts/e2e_api.py.

Uses synthetic accounts and study data. AI checks use the backend's configured
provider and quota. Never point this at a production database.
"""
import json
import os
import time
import unittest
import urllib.error
import urllib.request
import uuid
from pathlib import Path

BASE = os.environ.get("E2E_API_URL", "http://127.0.0.1:8080/api")


def pdf_bytes(text):
    content = ("BT /F1 18 Tf 40 750 Td (" + text.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)") + ") Tj ET").encode()
    objects = [b"<< /Type /Catalog /Pages 2 0 R >>", b"<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
               b"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>",
               b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>", b"<< /Length " + str(len(content)).encode() + b" >>\nstream\n" + content + b"\nendstream"]
    data = b"%PDF-1.4\n"
    offsets = [0]
    for index, obj in enumerate(objects, 1):
        offsets.append(len(data))
        data += str(index).encode() + b" 0 obj\n" + obj + b"\nendobj\n"
    xref = len(data)
    data += b"xref\n0 6\n0000000000 65535 f \n"
    data += b"".join(f"{offset:010} 00000 n \n".encode() for offset in offsets[1:])
    return data + f"trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n{xref}\n%%EOF\n".encode()


def upload(path, name, content, mime, token):
    boundary = "qa-" + uuid.uuid4().hex
    body = (f"--{boundary}\r\nContent-Disposition: form-data; name=\"file\"; filename=\"{name}\"\r\nContent-Type: {mime}\r\n\r\n").encode() + content + f"\r\n--{boundary}--\r\n".encode()
    return request("POST", path, body, token, "multipart/form-data; boundary=" + boundary)


def request(method, path, body=None, token=None, content_type="application/json"):
    headers = {"Content-Type": content_type}
    if token:
        headers["Authorization"] = "Bearer " + token
    data = json.dumps(body).encode() if body is not None and content_type == "application/json" else body
    req = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    try:
        response = urllib.request.urlopen(req, timeout=120)
    except urllib.error.HTTPError as error:
        response = error
    with response:
        raw = response.read().decode(errors="replace")
        try:
            value = json.loads(raw) if raw else None
        except json.JSONDecodeError:
            value = raw
        return response.code, value


class Features(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.password = "StudyE2E_2026!"
        cls.email = f"qa-{uuid.uuid4().hex[:12]}@example.test"
        status, account = request("POST", "/auth/register", {"name": "QA Alice", "email": cls.email, "password": cls.password})
        assert status == 200, (status, account)
        cls.token = account["token"]
        cls.user_id = account["user"]["id"]
        status, other = request("POST", "/auth/register", {"name": "QA Bob", "email": "other-" + cls.email, "password": cls.password})
        assert status == 200, (status, other)
        cls.other_token = other["token"]

    def api(self, method, path, body=None, expected=200, token=None):
        status, value = request(method, path, body, token or self.token)
        self.assertEqual(status, expected, f"{method} {path}: {str(value)[:350]}")
        return value

    def study_set(self):
        return self.api("POST", "/study-sets", {"title": "QA Biology", "description": "Synthetic photosynthesis material", "tags": ["biology", "qa"], "isPublic": False})

    def test_01_authentication(self):
        account = self.api("POST", "/auth/login", {"email": self.email, "password": self.password})
        self.assertTrue(account["token"])
        self.assertEqual(self.api("GET", "/users/me")["email"], self.email)
        fresh = self.api("POST", "/auth/refresh", {"refreshToken": self.token})
        self.assertTrue(fresh["accessToken"])
        self.api("POST", "/auth/login", {"email": self.email, "password": "wrong"}, expected=401)

    def test_02_anonymous_private_data(self):
        item = self.study_set()
        status, _ = request("GET", "/study-sets/" + item["id"])
        self.assertEqual(status, 401, "A private study set must require authentication")

    def test_03_user_isolation(self):
        item = self.study_set()
        for method, body in (("GET", None), ("PUT", {"title": "Unauthorized edit"}), ("DELETE", None)):
            with self.subTest(method=method):
                status, _ = request(method, "/study-sets/" + item["id"], body, self.other_token)
                self.assertIn(status, (403, 404), "Another user must not access this private set")

    def test_04_study_set_crud(self):
        item = self.study_set()
        item_id = item["id"]
        self.assertIn(item_id, [s["id"] for s in self.api("GET", "/study-sets")])
        self.assertEqual(self.api("PUT", "/study-sets/" + item_id, {"title": "QA Updated"})["title"], "QA Updated")
        self.assertEqual(self.api("GET", "/study-sets/" + item_id)["title"], "QA Updated")
        self.api("PUT","/study-sets/"+item_id,{"examDate":"2030-07-12","examSubject":"Biology"})
        self.assertEqual(self.api("GET","/study-sets/"+item_id+"/study-schedule")["examDate"],"2030-07-12")
        self.api("DELETE", "/study-sets/" + item_id)
        self.assertNotIn(item_id, [s["id"] for s in self.api("GET", "/study-sets")])

    def test_05_flashcards_and_review(self):
        item = self.study_set()
        path = "/study-sets/" + item["id"] + "/flashcards"
        card = self.api("POST", path, {"front": "What absorbs light?", "back": "Chlorophyll", "tags": ["biology"]})
        self.assertEqual(len(self.api("GET", path)), 1)
        updated = self.api("PUT", "/flashcards/" + card["id"], {"back": "Chlorophyll pigments"})
        self.assertEqual(updated["back"], "Chlorophyll pigments")
        self.assertIn(card["id"], [c["id"] for c in self.api("GET", "/flashcards/due")])
        reviewed = self.api("POST", "/flashcards/" + card["id"] + "/review", {"quality": 4})
        self.assertEqual(reviewed["intervalDays"], 1)
        reviewed = self.api("POST", "/flashcards/" + card["id"] + "/review", {"quality": 4})
        self.assertEqual(reviewed["intervalDays"], 6)
        self.assertNotIn(card["id"], [c["id"] for c in self.api("GET", "/flashcards/due")])
        self.api("DELETE", "/flashcards/" + card["id"])
        self.assertEqual(self.api("GET", path), [])

    def test_06_notes_and_pinning(self):
        item = self.study_set()
        path = "/study-sets/" + item["id"] + "/notes"
        note = self.api("POST", path, {"title": "QA Note", "content": "Chlorophyll absorbs light.", "tags": ["biology"]})
        self.assertEqual(len(self.api("GET", path)), 1)
        note_path = "/notes/" + note["id"]
        self.assertTrue(self.api("POST", note_path + "/pin", {})["isPinned"])
        self.assertEqual(self.api("PUT", note_path, {"content": "Updated synthetic note"})["content"], "Updated synthetic note")
        self.api("DELETE", note_path)
        self.assertEqual(self.api("GET", path), [])

    def test_07_dashboard_profile_preferences(self):
        for path in ("/users/me/stats", "/users/me/gamification", "/analytics/me", "/analytics/me/activity", "/analytics/me/performance", "/notifications", "/notifications/preferences"):
            with self.subTest(path=path):
                self.api("GET", path)
        updated = self.api("PUT", "/users/me", {"name": "QA Updated Alice", "bio": "Synthetic test biography"})
        self.assertEqual(updated["name"], "QA Updated Alice")
        self.api("PUT", "/users/preferences", {"language": "en", "theme": "dark"})
        self.assertEqual(self.api("GET", "/users/preferences")["theme"], "dark")
        self.api("PUT", "/notifications/preferences", {"emailNotifications": False})
        self.assertFalse(self.api("GET", "/notifications/preferences")["emailNotifications"])
        before = self.api("GET", "/users/me")["xpPoints"]
        awarded = self.api("POST", "/users/me/xp", {"type": "card_review", "xp": 10})
        self.assertEqual(awarded["xpPoints"], before)
        self.assertGreaterEqual(self.api("GET","/users/me/gamification")["dailyXp"],20)

    def test_08_blog(self):
        posts = self.api("GET", "/blog")
        self.assertTrue(posts)
        self.api("GET", "/blog/" + posts[0]["slug"])
        path = "/blog/" + posts[0]["id"]
        self.assertTrue(self.api("GET", "/blog/categories"))
        self.api("POST",path+"/rating",{"rating":4})
        rating = self.api("POST",path+"/rating",{"rating":5})
        self.assertEqual(rating["userRating"],5)
        self.assertIsNone(self.api("GET",path+"/rating",token=self.other_token)["userRating"])
        comment = self.api("POST",path+"/comments",{"content":"Synthetic QA"})
        self.assertEqual(self.api("GET",path+"/comments")["data"][0]["id"],comment["id"])
        self.api("DELETE","/blog/comments/"+comment["id"],token=self.other_token,expected=404)
        self.api("DELETE","/blog/comments/"+comment["id"])

    def test_09_document_association(self):
        item = self.study_set()
        doc = self.api("POST", "/documents", {"title": "QA Document", "fileName": "qa.txt", "text": "QA document text", "studySetId": item["id"]})
        status, stored = upload("/documents?studySetId="+item["id"], "test.txt", b"Private file", "text/plain", self.token)
        self.assertEqual(status,200)
        download = "/documents/"+stored["id"]+"/download-url"
        self.assertEqual(self.api("GET",download),"Private file")
        self.api("GET",download,token=self.other_token,expected=404)
        source = self.api("POST","/documents/sources",{"studySetId":item["id"],"type":"file","extractedText":"Source","flashcardsGenerated":3})
        self.assertEqual(source["flashcardsGenerated"],3)
        linked = self.api("GET", "/documents/study-set/" + item["id"])
        self.assertIn(doc["id"], [d["id"] for d in linked], "Uploaded documents must remain associated with their study set")

    def test_10_text_file_import(self):
        boundary = "qa-" + uuid.uuid4().hex
        marker = "E2E_PHOTOSYNTHESIS_1979"
        data = (f"--{boundary}\r\nContent-Disposition: form-data; name=\"file\"; filename=\"qa.txt\"\r\nContent-Type: text/plain\r\n\r\n{marker}: chlorophyll absorbs light.\r\n--{boundary}--\r\n").encode()
        status, result = request("POST", "/content/extract", data, self.token, "multipart/form-data; boundary=" + boundary)
        self.assertEqual(status, 200)
        self.assertIn(marker, result["text"], "Import must read the uploaded bytes")

    def test_11_chat_crud_and_ai(self):
        conv = self.api("POST", "/chat/conversations", {"title": "QA Algebra"})
        path = "/chat/conversations/" + conv["id"]
        self.api("GET", path + "/messages", token=self.other_token, expected=404)
        self.api("PUT", path, {"title": "QA Renamed"})
        answer = self.api("POST", path + "/messages", {"content": "What is 2 + 2? Reply with the number."})
        self.assertIn("4", answer["content"])
        self.assertEqual(len(self.api("GET", path + "/messages")), 2)
        self.api("DELETE", path, expected=204)

    def test_12_ai_flashcards(self):
        result = self.api("POST", "/ai/generate-flashcards", {"content": "Photosynthesis uses chlorophyll to convert light energy into chemical energy.", "count": 2})
        cards = result["flashcards"]
        self.assertEqual(len(cards), 2)
        self.assertNotIn("Dependency Injection", json.dumps(cards))
        self.assertIn("light", json.dumps(cards).lower())

    def test_13_quiz_workflow(self):
        item = self.study_set()
        self.api("POST", "/study-sets/" + item["id"] + "/flashcards", {"front": "What powers photosynthesis?", "back": "Sunlight"})
        quiz = self.api("POST", "/quizzes", {"studySetId": item["id"], "title": "Quiz - today", "questionCount": 2, "questionTypes":["true_false","fill_blank"]})
        path = "/quizzes/" + quiz["id"]
        questions = self.api("GET", path + "/questions")
        self.api("GET", path + "/questions", token=self.other_token, expected=404)
        self.assertEqual(len(questions), 2)
        self.assertIn("photo", json.dumps(questions).lower(), "Quiz must use the study-set material, not its generic UI title")
        self.assertEqual({q["type"] for q in questions},{"true_false","fill_blank"})
        answers = [{"questionId":q["id"],"answer":q["options"][q["correctAnswer"]]} for q in questions]
        attempt = self.api("POST", path + "/attempts", {"answers": answers, "totalTimeSpent": 20})
        self.assertEqual(attempt["score"], 100)
        self.assertGreater(self.api("GET","/analytics/me")["quizzesTaken"],0)
        notice = self.api("GET","/notifications")[0]
        self.assertNotIn("user",notice)
        notice_path = "/notifications/"+notice["id"]
        self.api("POST",notice_path+"/read",token=self.other_token,expected=404)
        self.assertTrue(self.api("POST",notice_path+"/read")["isRead"])
        self.api("DELETE",notice_path)
        self.api("POST", path + "/attempts", {},expected=400)
        detail = self.api("GET", "/quizzes/attempts/" + attempt["id"])
        self.api("GET", "/quizzes/attempts/" + attempt["id"], token=self.other_token, expected=404)
        self.assertEqual(detail["attempt"]["totalQuestions"], 2)
        self.assertEqual(len(detail["answers"]), 2)
        self.assertTrue(all(answer["isCorrect"] for answer in detail["answers"]))
        history = self.api("GET", path + "/attempts")
        self.assertEqual(history[0]["id"], attempt["id"])
        self.assertEqual(history[0]["totalQuestions"], 2)
        self.api("GET", path + "/attempts", token=self.other_token, expected=404)
        self.assertIn(quiz["id"], [q["id"] for q in self.api("GET", "/quizzes/study-set/" + item["id"])])
        self.api("POST", "/study-sets/" + item["id"] + "/notes", {"title": "Child note", "content": "Synthetic"})
        self.api("POST", "/documents", {"title": "Child source", "fileName": "qa.txt", "text": "Synthetic", "studySetId": item["id"]})
        saved_set = self.api("GET", "/study-sets/" + item["id"])
        self.assertEqual(saved_set["flashcardsCount"], 1)
        self.assertEqual(saved_set["documentsCount"], 1)
        self.api("DELETE", "/study-sets/" + item["id"])
        self.api("GET", path, expected=404)

    def test_14_problem_solver(self):
        session = self.api("POST", "/problem-solver", {"problem": "Solve 2x + 4 = 10", "subject": "Mathematics"})
        path = "/problem-solver/" + session["id"]
        self.assertIn("3", json.dumps(session))
        self.assertIn("3", session["finalAnswer"])
        self.assertIn("Step 1:", session["solutionResult"]["output"])
        self.assertEqual(session["problem"], "Solve 2x + 4 = 10")
        self.assertNotIn("user", session)
        self.api("GET", path, token=self.other_token, expected=404)
        self.api("GET", path)
        self.assertEqual(self.api("POST","/problem-solver/batch/extract",{"text":"1. Find x\n2. Find y"}),["Find x","Find y"])
        self.assertEqual(self.api("POST",path+"/hint")["hintNumber"],1)
        self.assertEqual(self.api("POST",path+"/hint")["hintNumber"],2)
        self.api("POST",path+"/hint/reset")
        self.api("POST",path+"/chat",{"message":"What is x?"})
        self.assertEqual(len(self.api("GET",path+"/chat/messages")),2)
        q = self.api("POST",path+"/practice-quiz",{"count":1})[0]
        self.assertTrue(self.api("POST","/problem-solver/quiz/"+q["id"]+"/answer",{"answer":q["correctAnswer"]})["isCorrect"])
        self.assertTrue(self.api("GET",path+"/practice-quiz")[0]["isCorrect"])
        self.api("POST", path + "/bookmark", {})
        self.assertTrue(self.api("GET", path + "/bookmark/status")["isBookmarked"])
        self.api("DELETE", path + "/bookmark", expected=204)
        self.api("DELETE", path, expected=204)

    def test_15_teach_back(self):
        session = self.api("POST", "/teach-back", {"topic": "Photosynthesis", "referenceContent": "Plants convert light into chemical energy with chlorophyll."})
        path = "/teach-back/" + session["id"]
        self.api("POST", path + "/submit", {"userExplanation": "Plants use chlorophyll to absorb sunlight, turning water and carbon dioxide into glucose and oxygen."})
        evaluated = self.api("POST", path + "/evaluate", {})
        self.assertEqual(evaluated["status"], "evaluated")
        self.assertIn("overallScore", evaluated["evaluation"])
        self.assertTrue(0 <= evaluated["evaluation"]["overallScore"] <= 100)
        self.api("DELETE", path, expected=204)

    def test_16_learning_path(self):
        path = self.api("POST", "/learning-paths/generate", {"title": "QA Basic Algebra", "topic": "linear equations", "subject": "Mathematics", "currentLevel": "beginner", "targetLevel": "intermediate", "estimatedHours": 2})
        self.assertTrue(path.get("stepsJson") or path.get("steps"))
        self.api("GET", "/learning-paths/" + path["id"])
        self.api("DELETE", "/learning-paths/" + path["id"], expected=204)

    def test_17_research(self):
        session = self.api("POST", "/research", {"query": "Explain photosynthesis for a high school biology student", "depth": "quick", "outputFormat": "report"})
        path = "/research/" + session["id"]
        result = self.api("POST", path + "/start", {})
        self.assertEqual(result["status"], "completed")
        self.assertIn("photosynthesis", result["synthesis"].lower())
        self.api("DELETE", path, expected=204)

    def test_18_pdf_import(self):
        marker = "PHOTOSYNTHESIS TEST 1979"
        status, result = upload("/content/extract", "qa.pdf", pdf_bytes(marker), "application/pdf", self.token)
        self.assertEqual(status, 200, result)
        self.assertIn(marker, result["text"])

    def test_19_exam_workflow(self):
        exam = self.api("POST", "/exam-clones", {"title": "QA Arithmetic", "subject": "Mathematics", "originalText": "1. What is 2 + 2? A) 3 B) 4 C) 5 D) 6. Correct answer: B.", "questionCount": 2})
        path = "/exam-clones/" + exam["id"]
        questions = self.api("GET", path + "/questions")
        self.assertTrue(questions)
        answers = {question["id"]: question["correctAnswer"] for question in questions}
        result = self.api("POST", path + "/attempt", {"answers": answers, "totalTimeSpent": 15})
        self.assertEqual(result["percentageScore"], 100)
        self.api("GET", path + "/analytics")
        self.api("GET",path+"/attempt",token=self.other_token,expected=404)
        qid = questions[0]["id"]
        bookmark = "/exam-clones/bookmarks/"+qid
        self.api("POST",bookmark,{"note":"Example"})
        self.assertEqual(self.api("GET","/exam-clones/bookmarks")[0]["bookmarkNote"],"Example")
        self.api("POST",bookmark,token=self.other_token,expected=404)
        self.api("POST","/exam-clones/review/"+qid,{"correct":True})
        self.assertNotIn(qid,[q["id"] for q in self.api("GET","/exam-clones/review-queue")])
        self.assertGreaterEqual(len(self.api("GET","/exam-clones/badges/user")),2)
        self.assertEqual(self.api("GET","/exam-clones/leaderboard")["userRank"]["avgScore"],100)
        self.api("DELETE",bookmark)
        self.api("POST",bookmark)
        self.api("DELETE", path)

    def test_20_plain_ai_and_slides(self):
        result = self.api("POST", "/ai/summarize", {"content": "Photosynthesis converts sunlight into chemical energy. Chlorophyll absorbs light in plant chloroplasts."})
        self.assertIn("photosynthesis", result["summary"].lower())
        self.assertNotIn("Core concepts extracted accurately", result["summary"])
        slides = self.api("POST", "/ai/generate-slides", {"title": "Photosynthesis", "content": "Plants use chlorophyll to convert light into chemical energy.", "slideCount": 2})
        self.assertTrue(slides.get("slides"), slides)

    def test_21_password_change(self):
        changed = "ChangedStudy_2026!"
        self.api("POST", "/auth/change-password", {"oldPassword": "wrong", "newPassword": changed}, expected=401)
        self.api("POST", "/auth/change-password", {"oldPassword": self.password, "newPassword": changed}, expected=204)
        self.api("POST", "/auth/login", {"email": self.email, "password": self.password}, expected=401)
        self.api("POST", "/auth/login", {"email": self.email, "password": changed})
        self.api("POST", "/auth/change-password", {"oldPassword": changed, "newPassword": self.password}, expected=204)

    def test_22_invalid_input(self):
        self.api("POST", "/study-sets", {"title": ""}, expected=400)
        self.api("POST", "/auth/register", {"name": "", "email": "invalid", "password": "x"}, expected=400)
        status, _ = upload("/content/extract", "empty.txt", b"", "text/plain", self.token)
        self.assertEqual(status, 400)

    def test_23_chat_stream(self):
        # Pace the second group of provider requests when using a low token-per-minute quota.
        time.sleep(float(os.environ.get("E2E_QUOTA_PAUSE", "0")))
        conv = self.api("POST", "/chat/conversations", {"title": "QA Streaming"})
        path = "/chat/conversations/" + conv["id"]
        result = self.api("POST", path + "/messages/stream", {"content": "Reply exactly: STREAM_OK"})
        self.assertIsInstance(result, str)
        self.assertIn("data: ", result)
        self.assertIn("[DONE]", result)
        self.assertIn("STREAM_OK", result)
        self.assertEqual(len(self.api("GET", path + "/messages")), 2)
        self.api("DELETE", path, expected=204)


    def test_24_history(self):
        stats = self.api("GET","/analytics/me")
        self.assertGreaterEqual(stats["cardsReviewed"],2)
        self.assertTrue(self.api("GET","/analytics/me/performance")["retentionCurve"])
        self.assertGreater(self.api("GET","/analytics/me/activity")[-1]["sessions"],0)
        self.assertEqual(self.api("GET","/analytics/me",token=self.other_token)["cardsReviewed"],0)

    def test_25_delete_account(self):
        self.api("DELETE","/users/me")
        self.api("GET","/users/me",expected=401)
        self.api("GET","/users/me",token=self.other_token)
        self.api("DELETE","/users/me",token=self.other_token)


if __name__ == "__main__":
    unittest.main(verbosity=2)
