/**
 * Exam-clone helpers: normalize the mixed backend shapes into one clean UI
 * model and strip AI formatting noise (markdown, numbering, letter prefixes,
 * extra whitespace) so questions read neatly.
 */

export type ExamDifficulty = 'easy' | 'medium' | 'hard';

export interface NormalizedExamQuestion {
  id: string;
  examCloneId: string;
  type: string;
  question: string;
  options: string[];
  correctAnswer: string;
  explanation: string;
  difficulty: ExamDifficulty;
  topic: string;
  order: number;
  isOriginal: boolean;
  questionNumber: number;
}

export interface NormalizedExam {
  id: string;
  title: string;
  subject: string;
  status: 'pending' | 'processing' | 'completed' | 'failed';
  difficultyLevel: ExamDifficulty;
  totalQuestions: number;
  originalQuestionCount: number;
  generatedQuestionCount: number;
  timeLimitMinutes: number;
  createdAt: string;
  extractedStyle: {
    questionTypes: string[];
    difficultyDistribution: { easy: number; medium: number; hard: number };
    averageQuestionLength: number;
    topicsCovered: string[];
    formatPatterns: string[];
    languageStyle: string;
  } | null;
}

function toText(value: unknown): string {
  if (value === null || value === undefined) return '';
  return typeof value === 'string' ? value : String(value);
}

function collapseSpaces(s: string): string {
  return s.replace(/[ \t\x0B\f\r]+/g, ' ').replace(/\s+([?.!,:;])/g, '$1').trim();
}

function stripSurroundingQuotes(s: string): string {
  const t = s.trim();
  if (t.length >= 2 && ((t.startsWith('"') && t.endsWith('"')) || (t.startsWith("'") && t.endsWith("'")))) {
    return t.slice(1, -1).trim();
  }
  return t;
}

function capitalizeFirst(s: string): string {
  if (!s) return s;
  return s.charAt(0).toUpperCase() + s.slice(1);
}

/**
 * Clean one AI-generated line for display. Mirrors the backend sanitizer so
 * cached/old rows look neat even if they were generated before the fix.
 */
export function cleanAiText(
  raw: unknown,
  opts?: { ending?: '?' | '.' | 'none'; maxLength?: number }
): string {
  let t = toText(raw).trim();
  if (!t) return '';
  const ending = opts?.ending ?? 'none';
  const maxLength = opts?.maxLength ?? 300;

  t = t
    .replace(/```/g, '')
    .replace(/\*\*(.+?)\*\*/g, '$1')
    .replace(/__(.+?)__/g, '$1')
    .replace(/`(.+?)`/g, '$1')
    .replace(/^#{1,6}\s+/gm, '')
    // Strip leading numbering / bullets / "Q1:" / "Question 3:" prefixes.
    .replace(/^\s*(Q\d+\s*[:.\-]?\s*|Question\s*\d+\s*[:.\-]?\s*|\d+[.)\]\-:–—]\s*|[-*•]\s+)/gim, '');
  // Strip "A) "/"A. " style option-letter prefixes.
  t = t.replace(/^\s*[A-Da-d][.)\]\-:–—]\s*/, '');
  t = t.replace(/^\s*(Option\s*[A-Da-d1-4]\s*[:.\-]?\s*)/i, '');
  t = collapseSpaces(t);
  t = stripSurroundingQuotes(t);
  if (t.length > maxLength) {
    t = t.slice(0, maxLength - 3).trim().replace(/[\s,;:]+$/, '') + '...';
  }
  t = capitalizeFirst(t);
  if (ending === '?' && t && !/[?.!]$/.test(t)) t += '?';
  if (ending === '.' && t && !/[.?!]$/.test(t)) t += '.';
  return t;
}

export function cleanOptionText(raw: unknown): string {
  let t = cleanAiText(raw, { ending: 'none', maxLength: 140 });
  // Options read cleaner without a trailing period.
  t = t.replace(/[.]+$/, '').trim();
  return t;
}

export function normalizeDifficulty(raw: unknown): ExamDifficulty {
  const t = toText(raw).trim().toLowerCase();
  if (t === 'easy' || t === 'hard' || t === 'medium') return t;
  return 'medium';
}

/** Parse options from array, JSON string, or comma list. */
export function parseOptions(raw: unknown): string[] {
  if (Array.isArray(raw)) {
    return raw.map((o) => cleanOptionText(o)).filter(Boolean);
  }
  if (typeof raw === 'string') {
    const s = raw.trim();
    if (!s) return [];
    try {
      const parsed: unknown = JSON.parse(s);
      if (Array.isArray(parsed)) {
        return parsed.map((o) => cleanOptionText(o)).filter(Boolean);
      }
    } catch {
      // fall through to comma split
    }
    if (s.includes('|')) return s.split('|').map((o) => cleanOptionText(o)).filter(Boolean);
    if (s.startsWith('[')) return [];
  }
  return [];
}

interface RawQuestion extends Record<string, unknown> {
  id?: unknown;
  examCloneId?: unknown;
  exam_clone_id?: unknown;
  question?: unknown;
  questionText?: unknown;
  question_text?: unknown;
  options?: unknown;
  optionsJson?: unknown;
  options_json?: unknown;
  correctAnswer?: unknown;
  correct_answer?: unknown;
  explanation?: unknown;
  difficulty?: unknown;
  difficultyLevel?: unknown;
  topic?: unknown;
  subject?: unknown;
  type?: unknown;
  order?: unknown;
  questionNumber?: unknown;
  question_number?: unknown;
  isOriginal?: unknown;
  is_original?: unknown;
}

export function normalizeExamQuestion(
  raw: RawQuestion | null | undefined,
  exam?: { difficultyLevel?: unknown; difficulty?: unknown; subject?: unknown; targetExam?: unknown } | null
): NormalizedExamQuestion {
  const r: RawQuestion = raw ?? {};
  const questionNumber =
    Number(r.questionNumber ?? r.question_number ?? r.order ?? 1) || 1;
  const options = parseOptions(r.options ?? r.optionsJson ?? r.options_json);
  const topicRaw =
    r.topic ?? r.subject ?? exam?.subject ?? exam?.targetExam ?? 'General';
  const difficultyRaw =
    r.difficulty ?? r.difficultyLevel ?? exam?.difficultyLevel ?? exam?.difficulty ?? 'medium';
  const isOriginal =
    r.isOriginal ?? r.is_original ?? true;

  return {
    id: toText(r.id),
    examCloneId: toText(r.examCloneId ?? r.exam_clone_id),
    type: toText(r.type) || 'multiple_choice',
    question: cleanAiText(r.question ?? r.questionText ?? r.question_text, { ending: '?', maxLength: 300 }),
    options,
    correctAnswer: cleanOptionText(r.correctAnswer ?? r.correct_answer),
    explanation: cleanAiText(r.explanation, { ending: '.', maxLength: 400 }),
    difficulty: normalizeDifficulty(difficultyRaw),
    topic: cleanAiText(topicRaw, { ending: 'none', maxLength: 80 }) || 'General',
    order: questionNumber,
    questionNumber,
    isOriginal: isOriginal === true || isOriginal === 'true' || isOriginal === 1,
  };
}

export function normalizeExamQuestions(
  raw: unknown,
  exam?: { difficultyLevel?: unknown; difficulty?: unknown; subject?: unknown; targetExam?: unknown } | null
): NormalizedExamQuestion[] {
  if (!Array.isArray(raw)) return [];
  return raw
    .map((q) => normalizeExamQuestion(q as RawQuestion, exam))
    .filter((q) => q.id && q.question && q.correctAnswer && q.options.length >= 2);
}

interface RawExam extends Record<string, unknown> {
  id?: unknown;
  title?: unknown;
  subject?: unknown;
  targetExam?: unknown;
  target_exam?: unknown;
  status?: unknown;
  difficultyLevel?: unknown;
  difficulty_level?: unknown;
  difficulty?: unknown;
  totalQuestions?: unknown;
  total_questions?: unknown;
  originalQuestionCount?: unknown;
  generatedQuestionCount?: unknown;
  timeLimitMinutes?: unknown;
  createdAt?: unknown;
  created_at?: unknown;
  extractedStyle?: unknown;
}

export function normalizeExam(raw: RawExam | null | undefined): NormalizedExam {
  const r: RawExam = raw ?? {};
  const subject =
    cleanAiText(r.subject ?? r.targetExam ?? r.target_exam ?? 'General', { ending: 'none', maxLength: 80 }) || 'General';
  const total = Number(r.totalQuestions ?? r.total_questions ?? 0) || 0;
  const generated = Number(r.generatedQuestionCount ?? total) || 0;
  const original = Number(r.originalQuestionCount ?? 0) || 0;
  const statusRaw = toText(r.status).toLowerCase();
  const status: NormalizedExam['status'] =
    statusRaw === 'pending' || statusRaw === 'processing' || statusRaw === 'failed' ? statusRaw : 'completed';
  return {
    id: toText(r.id),
    title: collapseSpaces(toText(r.title)) || 'Untitled exam',
    subject,
    status,
    difficultyLevel: normalizeDifficulty(r.difficultyLevel ?? r.difficulty_level ?? r.difficulty),
    totalQuestions: total,
    originalQuestionCount: original,
    generatedQuestionCount: generated,
    timeLimitMinutes: Number(r.timeLimitMinutes) || 60,
    createdAt: toText(r.createdAt ?? r.created_at),
    extractedStyle: (r.extractedStyle as NormalizedExam['extractedStyle']) ?? null,
  };
}

/** Unbiased shuffle that never mutates the input. */
export function shuffle<T>(items: readonly T[]): T[] {
  const arr = [...items];
  for (let i = arr.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [arr[i], arr[j]] = [arr[j], arr[i]];
  }
  return arr;
}
