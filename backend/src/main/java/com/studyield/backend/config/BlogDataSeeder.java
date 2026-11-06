package com.studyield.backend.config;

import com.studyield.backend.entity.BlogPost;
import com.studyield.backend.repository.BlogPostRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Seeds the blog with sample posts on startup so the Blog page is never empty.
 * Idempotent: only inserts when the blog_posts table is empty (count == 0).
 */
@Component
@Order(1)
public class BlogDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(BlogDataSeeder.class);
    private static final String AUTHOR = "Learnyx Team";

    private final BlogPostRepository blogPostRepository;

    public BlogDataSeeder(BlogPostRepository blogPostRepository) {
        this.blogPostRepository = blogPostRepository;
    }

    @Override
    public void run(String... args) {
        if (blogPostRepository.count() > 0) {
            log.info("BlogDataSeeder: {} post(s) already present, skipping seed.", blogPostRepository.count());
            return;
        }

        List<BlogPost> posts = seedPosts();
        blogPostRepository.saveAll(posts);
        log.info("BlogDataSeeder: seeded {} blog post(s).", posts.size());
    }

    private List<BlogPost> seedPosts() {
        return List.of(
            // ---------- study-tips ----------
            post(
                "pomodoro-technique-study-smarter",
                "The Pomodoro Technique: Study Smarter, Not Longer",
                "More hours does not mean more learning. The Pomodoro Technique uses short, bounded focus "
                    + "blocks to help you finish more material with far less mental fatigue.",
                "The Pomodoro Technique is one of the most widely used study methods for a simple reason: it "
                    + "turns an intimidating to-do list into a series of small, finishable commitments. Instead "
                    + "of staring at a blank page and promising yourself three hours of focus, you commit to "
                    + "just twenty-five minutes. That single shift lowers the activation energy of starting, "
                    + "which is usually the hardest part of studying.\n\n"
                    + "### How it works\n\n"
                    + "Pick one task and write it down. Set a timer for twenty-five minutes and work on nothing "
                    + "else until it rings. When the timer ends, take a five-minute break away from your screen. "
                    + "After four of these cycles, take a longer break of fifteen to thirty minutes. Each block "
                    + "is called a pomodoro, and the whole point is that you measure focus blocks rather than "
                    + "hours spent in the library.\n\n"
                    + "### Why it works\n\n"
                    + "A hard deadline makes your brain allocate attention efficiently, and the guaranteed break "
                    + "means you are far less likely to drift into half-work: checking messages, re-reading the "
                    + "same paragraph, reorganising your desk. Knowing that a break is coming makes it much "
                    + "easier to resist the urge to switch tasks mid-session.\n\n"
                    + "### Make it yours\n\n"
                    + "Twenty-five minutes is a starting point, not a rule. Try fifty minutes on and ten off for "
                    + "deep reading, or fifteen minutes on and five off when you are cramming new vocabulary. "
                    + "Track how many pomodoros a task actually takes for a week and you will quickly learn to "
                    + "estimate your workload realistically instead of optimistically.\n\n"
                    + "### Common pitfalls\n\n"
                    + "The most frequent mistake is breaking a pomodoro to answer a quick question. A single "
                    + "interruption can cost another ten minutes to regain context. Keep a scratchpad beside you "
                    + "for intrusive thoughts, and if an emergency really does arrive, start a fresh pomodoro "
                    + "afterwards rather than resuming a broken one.",
                "study-tips",
                7,
                LocalDateTime.of(2026, 1, 12, 9, 0)
            ),

            post(
                "active-recall-number-one-technique",
                "Active Recall: The #1 Technique Backed by Science",
                "Re-reading notes feels productive but barely moves the needle. Active recall, pulling "
                    + "information out of your own head, is the most reliable way to remember what you study.",
                "If you only adopt one evidence-based study habit, make it active recall. The idea is simple: "
                    + "instead of re-reading your notes, close the book and try to retrieve the answer from "
                    + "memory. Every successful retrieval strengthens the memory trace and makes the next recall "
                    + "faster and easier. Every failed attempt is useful too, because it reveals exactly where "
                    + "the gaps are and primes you to learn them better.\n\n"
                    + "### Read less, retrieve more\n\n"
                    + "A typical passive revision session looks like highlighting and re-reading. It creates a "
                    + "feeling of familiarity that students mistake for knowledge. Replace it with questions: "
                    + "turn each heading in your notes into a prompt, then answer it out loud or on paper before "
                    + "checking. Flashcard apps are essentially machines for forcing this loop, which is why "
                    + "they outperform re-reading so consistently in experiments.\n\n"
                    + "### Why the struggle helps\n\n"
                    + "Retrieval feels harder than re-reading, and that difficulty is the point. Cognitive "
                    + "science calls these desirable difficulties: effort at the moment of learning produces "
                    + "slower forgetting later. If you can recall something instantly while looking at your "
                    + "notes, you are probably recognising it rather than remembering it.\n\n"
                    + "### Putting it into practice\n\n"
                    + "After a lecture, spend five minutes writing down everything you can remember on a blank "
                    + "page. Then open your notes and correct yourself in red. At the end of each week, take a "
                    + "closed-book practice quiz covering only the topics you have already studied. That red ink "
                    + "is your real study plan.\n\n"
                    + "### Pair it with spacing\n\n"
                    + "Active recall works best when the retrievals are spread across days and weeks instead of "
                    + "crammed into one session. Testing yourself once today, again in three days, and again "
                    + "after a week builds far more durable memory than three tests in a single evening.",
                "study-tips",
                8,
                LocalDateTime.of(2026, 1, 22, 10, 30)
            ),

            // ---------- ai-features ----------
            post(
                "how-ai-generates-flashcards-from-pdf",
                "How AI Generates Your Flashcards From a PDF",
                "Upload a lecture PDF and get a full deck in seconds. Here is what happens behind the "
                    + "scenes, and how to get the highest quality cards out of the process.",
                "Turning a ninety-slide lecture PDF into usable flashcards by hand can eat an entire evening. "
                    + "When you upload a document, the first step is text extraction: the PDF is parsed page by "
                    + "page so headings, paragraphs, lists and tables are separated from images and layout noise. "
                    + "Clean input matters enormously here, which is why scanned handouts go through handwriting "
                    + "recognition before anything else happens.\n\n"
                    + "### From document to atomic facts\n\n"
                    + "Next, the model reads the extracted text in chunks and identifies the concepts that are "
                    + "actually worth testing. Good cards follow a one-fact-per-card rule, so a dense paragraph "
                    + "usually becomes three or four separate cards rather than one. Definitions, causal "
                    + "relationships, dates, formulas and worked examples are the patterns it looks for most.\n\n"
                    + "### Question, answer, and a hint\n\n"
                    + "For each fact the model drafts a prompt that requires genuine recall rather than pattern "
                    + "matching, plus a concise answer and, where useful, a short hint. It also tags cards with "
                    + "the topic they came from so your deck stays organised as it grows. Cards that are too "
                    + "vague or too long are filtered out, because a question you cannot fail is not a useful "
                    + "question.\n\n"
                    + "### Getting better output\n\n"
                    + "Source quality drives card quality. Upload complete, well-structured documents rather "
                    + "than loose fragments, and prefer PDFs with a real text layer over phone photos of a "
                    + "whiteboard. If your subject has its own vocabulary, add a short glossary so terminology "
                    + "stays consistent across the whole deck.\n\n"
                    + "### Review the first pass\n\n"
                    + "Treat the generated deck as a strong first draft rather than a finished product. Skim it "
                    + "once, delete anything you already know cold, and rephrase any card that is ambiguous. Ten "
                    + "minutes of editing usually turns a decent deck into an excellent one, and the cards you "
                    + "edit yourself are the ones you will remember longest.",
                "ai-features",
                9,
                LocalDateTime.of(2026, 2, 4, 8, 15)
            ),

            post(
                "teach-back-learn-by-explaining-with-ai",
                "Teach-Back: Learn by Explaining, With AI Feedback",
                "Explaining a concept out loud exposes the gaps in your understanding. Teach-Back listens to "
                    + "your explanation and tells you exactly what you left out or got wrong.",
                "The fastest way to discover that you do not really understand something is to try to explain "
                    + "it to someone else. That is the Feynman technique in practice, and it works because "
                    + "explaining forces you to reorganise knowledge into a logical chain instead of relying on "
                    + "fragile familiarity with the wording of your notes. Teach-Back automates the listener so "
                    + "you can do it at midnight, without a study partner.\n\n"
                    + "### How a session works\n\n"
                    + "Choose a topic you want to consolidate and start talking. Speak or type your explanation "
                    + "as if you were teaching a smart friend who has never seen the material. When you stop, "
                    + "the model compares what you said against the topic and returns structured feedback: what "
                    + "was accurate, what was missing, and what was subtly wrong.\n\n"
                    + "### Why the feedback matters\n\n"
                    + "Reading your own explanation back is not enough, because you already know what you meant "
                    + "to say. An external check catches the invisible assumptions: the step you skipped because "
                    + "it felt obvious, the condition you forgot to mention, the term you used loosely. Those are "
                    + "precisely the places exams like to probe.\n\n"
                    + "### Turn feedback into the next round\n\n"
                    + "After each session, fix the flagged gaps and run the topic again with a stricter goal: no "
                    + "hedging, no jargon standing in for an explanation. Most learners find their second or "
                    + "third attempt becomes dramatically shorter and clearer, and that compression is a "
                    + "reliable signal of real understanding.\n\n"
                    + "### Combine it with your deck\n\n"
                    + "Anything the AI flags as missing makes an excellent flashcard. Send the gap straight into "
                    + "your spaced repetition queue and you close the loop between explaining and remembering, "
                    + "so the same misunderstanding never survives two study sessions.",
                "ai-features",
                8,
                LocalDateTime.of(2026, 2, 18, 14, 45)
            ),

            // ---------- learning-science ----------
            post(
                "spaced-repetition-why-timing-matters",
                "Spaced Repetition: Why Timing Your Reviews Matters",
                "Learning is not a single event. Spaced repetition schedules reviews at the moment you are "
                    + "about to forget, turning short-term cramming into knowledge that lasts for years.",
                "Hermann Ebbinghaus discovered more than a century ago that memory decays predictably: "
                    + "forgetting is steepest in the hours after learning and then flattens out. The practical "
                    + "consequence is that the best moment to review something is just before you would have "
                    + "forgotten it. Review too early and the effort is largely wasted; review too late and you "
                    + "are relearning from scratch.\n\n"
                    + "### The spacing effect\n\n"
                    + "Re-studying the same material in one sitting produces a big short-term boost and almost "
                    + "no long-term retention. The same total study time split across several days produces "
                    + "measurably better memory weeks or months later. Spaced repetition is simply the "
                    + "systematic exploitation of that asymmetry.\n\n"
                    + "### How the scheduler decides\n\n"
                    + "Modern apps track a per-card difficulty estimate. When you recall a card easily, the "
                    + "interval grows, often by a factor of around two and a half; when you hesitate or fail, the "
                    + "interval shrinks so the card returns soon. Over a few weeks the schedule converges on a "
                    + "personalised rhythm that keeps most cards near the edge of forgetting, which is where "
                    + "learning is most efficient.\n\n"
                    + "### Daily reviews are non-negotiable\n\n"
                    + "The system only works if you clear your queue every day. Skipping two days does not double "
                    + "tomorrow's workload, but it does mean a large batch of cards will be genuinely harder than "
                    + "the scheduler assumed. Ten focused minutes daily beats an hour once a week, without "
                    + "exception.\n\n"
                    + "### Know its limits\n\n"
                    + "Spaced repetition is superb for factual, well-defined knowledge: vocabulary, anatomy, "
                    + "definitions, case law, command syntax. It is a poor fit for skills that need whole-task "
                    + "practice. Use it for the atoms of your subject, and practise the molecules through "
                    + "problems, essays and projects.",
                "learning-science",
                9,
                LocalDateTime.of(2026, 3, 3, 11, 0)
            ),

            post(
                "interleaving-mix-topics-to-remember-more",
                "Interleaving: Mix Topics to Remember More",
                "Blocking one topic feels smoother, but mixing related topics forces your brain to choose the "
                    + "right strategy. Interleaving builds flexible knowledge that transfers to exams.",
                "Most students revise in blocks: all of topic A tonight, all of topic B tomorrow. It feels "
                    + "efficient because each session goes smoothly. The trouble is that smooth practice teaches "
                    + "you to execute a procedure without ever learning to recognise when that procedure applies, "
                    + "which is exactly what an exam asks you to do.\n\n"
                    + "### What interleaving looks like\n\n"
                    + "Instead of twenty problems of one type, do sets that alternate between types drawn from the "
                    + "same course. In mathematics, mix integration techniques; in a language, alternate verb "
                    + "conjugations and noun genders; in medicine, rotate differential diagnoses across systems. "
                    + "The sessions feel harder and your practice accuracy drops slightly, and that is the sign it "
                    + "is working.\n\n"
                    + "### Why mixing builds discrimination\n\n"
                    + "When every problem looks like the last one, you can succeed on autopilot. When the problem "
                    + "type changes every question, you must first identify what kind of problem it is before "
                    + "choosing a method. That identification step is the transferable skill, and blocked practice "
                    + "almost never trains it.\n\n"
                    + "### A workable schedule\n\n"
                    + "Start by interleaving two or three closely related topics rather than your whole syllabus. "
                    + "Spend the first ten minutes of a session reviewing the key distinctions between them, then "
                    + "alternate problem sets. Keep returning to earlier topics at widening gaps so that spacing "
                    + "and interleaving compound rather than compete.\n\n"
                    + "### Managing the discomfort\n\n"
                    + "Expect your practice scores to look worse at first, and do not let that push you back into "
                    + "blocking. Judge progress by delayed tests rather than by how tonight's session felt. If a "
                    + "topic is genuinely new, learn it in a block first, then fold it into mixed sets once you "
                    + "have the basics down.",
                "learning-science",
                8,
                LocalDateTime.of(2026, 3, 17, 16, 20)
            ),

            // ---------- productivity ----------
            post(
                "study-routine-that-actually-sticks",
                "Building a Study Routine That Actually Sticks",
                "Motivation gets you started; systems keep you going. A routine built around fixed anchors, "
                    + "realistic sessions and honest recovery is what makes revision survive a busy semester.",
                "Every productive student you know is not relying on willpower. They have a routine that removes "
                    + "the daily decision about whether to study, when, and for how long. Building one takes a few "
                    + "weeks of deliberate design, and the difference in output is enormous.\n\n"
                    + "### Anchor sessions to existing habits\n\n"
                    + "Do not schedule study time in the abstract. Attach it to something you already do "
                    + "reliably: straight after morning coffee, immediately after your last class, right before "
                    + "dinner. The existing habit becomes the trigger, so the new behaviour no longer depends on "
                    + "remembering to feel motivated at the right moment.\n\n"
                    + "### Design for your worst week\n\n"
                    + "A routine that assumes six perfect evenings a week will collapse in the first busy one. "
                    + "Define a minimum viable session, perhaps twenty-five minutes of flashcards, that you can "
                    + "complete even on a bad day. Keeping the streak alive at low intensity is far more valuable "
                    + "than a heroic session followed by three skipped days.\n\n"
                    + "### Plan the next session before you stop\n\n"
                    + "Finish each session by writing down the very first action for the next one. Starting cold "
                    + "is where most procrastination lives; starting with a concrete, tiny first step is almost "
                    + "frictionless. It also means you never waste the first ten minutes deciding what to do.\n\n"
                    + "### Protect sleep and review the system\n\n"
                    + "Consolidation happens during sleep, so a late cram the night before undermines the revision "
                    + "you did the week before. Keep a consistent wake time, and once a month look back honestly: "
                    + "which sessions actually happened, which were skipped, and what the pattern says. Adjust the "
                    + "plan, not your willpower.",
                "productivity",
                10,
                LocalDateTime.of(2026, 4, 1, 9, 45)
            ),

            post(
                "beat-procrastination-with-the-2-minute-rule",
                "Beat Procrastination With the 2-Minute Rule",
                "You do not need more discipline, you need a smaller first step. If starting takes under two "
                    + "minutes, do it immediately, and shrink every task until it qualifies.",
                "Procrastination is rarely laziness. It is almost always a reaction to how a task feels: too big, "
                    + "too vague, or too likely to go badly. The two-minute rule attacks the feeling directly by "
                    + "making the first action so small that your resistance never gets a chance to build.\n\n"
                    + "### The rule in two forms\n\n"
                    + "First, if a task takes less than two minutes, do it now rather than adding it to a list: "
                    + "reply to the email, file the handout, put the book in your bag. Second, and more "
                    + "powerfully, reduce any new habit to its first two minutes: open the document and write one "
                    + "sentence, put on your running shoes, shuffle the deck and review two cards.\n\n"
                    + "### Why tiny starts work\n\n"
                    + "Beginning is the expensive part of any task, because it involves switching contexts and "
                    + "tolerating uncertainty. Once you are in motion, continuing is usually easier than stopping. "
                    + "The two-minute rule is therefore not about doing less work; it is about removing the cost "
                    + "of entry so that momentum can take over.\n\n"
                    + "### Make the environment cooperate\n\n"
                    + "Decide the first step the night before and lay out everything it needs. Leave the deck open "
                    + "on your desk, keep the textbook on top of your laptop, put your phone in another room. "
                    + "Every removed obstacle makes the two-minute start more likely to actually happen.\n\n"
                    + "### Let the standard slip, not the habit\n\n"
                    + "On hard days, allow yourself to stop after the two minutes. A short session that happens "
                    + "beats the perfect one that keeps getting postponed, and the identity of being someone who "
                    + "shows up is worth more than any single marathon revision block.",
                "productivity",
                6,
                LocalDateTime.of(2026, 4, 14, 7, 30)
            )
        );
    }

    private BlogPost post(String slug, String title, String summary, String content,
                          String category, int readTimeMinutes, LocalDateTime publishedAt) {
        return BlogPost.builder()
                .slug(slug)
                .title(title)
                .summary(summary)
                .content(content)
                .authorName(AUTHOR)
                .category(category)
                .readTimeMinutes(readTimeMinutes)
                .views(0)
                .status("published")
                .publishedAt(publishedAt)
                .build();
    }
}
