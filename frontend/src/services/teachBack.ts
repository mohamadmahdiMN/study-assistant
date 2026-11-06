import api from '@/services/api';
import { ENDPOINTS } from '@/config/api';

export interface TeachBackEvaluation {
  overallScore: number;
  accuracy: { score: number; feedback: string };
  clarity: { score: number; feedback: string };
  completeness: { score: number; feedback: string };
  understanding: { score: number; feedback: string };
  misconceptions: string[];
  strengths: string[];
  suggestions: string[];
  followUpQuestions: string[];
}

export interface ChallengeMessage {
  role: 'ai' | 'user';
  content: string;
  timestamp: string;
}

export interface TeachBackSession {
  id: string;
  userId: string;
  topic: string;
  referenceContent: string | null;
  userExplanation: string | null;
  evaluation: TeachBackEvaluation | null;
  status: 'pending' | 'submitted' | 'evaluated';
  challengeMessages: ChallengeMessage[];
  studySetId: string | null;
  xpAwarded: number;
  difficultyLevel: string;
  createdAt: string;
  updatedAt: string;
}

export interface TopicEssentials {
  summary: string;
  keyTerms: string[];
  commonPitfalls: string[];
  examplePrompt: string;
}

const normalizeEssentials = (raw: unknown): TopicEssentials => {
  const r = (raw ?? {}) as Partial<TopicEssentials> & { essentials?: unknown };
  const src = (r.summary !== undefined ? r : (r.essentials as Partial<TopicEssentials> | undefined)) ?? {};
  const arr = (v: unknown): string[] =>
    Array.isArray(v) ? v.filter((x): x is string => typeof x === 'string' && x.trim().length > 0) : [];
  return {
    summary: typeof src.summary === 'string' ? src.summary : '',
    keyTerms: arr(src.keyTerms),
    commonPitfalls: arr(src.commonPitfalls),
    examplePrompt: typeof src.examplePrompt === 'string' ? src.examplePrompt : '',
  };
};

const emptySession = (id: string): TeachBackSession => ({
  id,
  userId: '',
  topic: '',
  referenceContent: null,
  userExplanation: null,
  evaluation: null,
  status: 'pending',
  challengeMessages: [],
  studySetId: null,
  xpAwarded: 0,
  difficultyLevel: 'classmate',
  createdAt: new Date().toISOString(),
  updatedAt: new Date().toISOString(),
});

/** Backend statuses in_progress/completed map onto the UI flow pending/submitted/evaluated. */
const normalizeSession = (raw: unknown, fallbackId: string): TeachBackSession => {
  const base = emptySession(fallbackId);
  if (!raw || typeof raw !== 'object') return base;
  const r = raw as Record<string, unknown>;
  const evaluationRaw = (r.evaluation ?? r.evaluationJson) as unknown;
  let evaluation: TeachBackEvaluation | null = null;
  if (evaluationRaw && typeof evaluationRaw === 'object' && !Array.isArray(evaluationRaw)) {
    const e = evaluationRaw as Record<string, unknown>;
    const dim = (v: unknown) => ({
      score: typeof (v as { score?: unknown })?.score === 'number' ? ((v as { score: number }).score as number) : 0,
      feedback: typeof (v as { feedback?: unknown })?.feedback === 'string' ? ((v as { feedback: string }).feedback as string) : '',
    });
    const arr = (v: unknown): string[] =>
      Array.isArray(v) ? v.filter((x): x is string => typeof x === 'string') : [];
    evaluation = {
      overallScore: typeof e.overallScore === 'number' ? (e.overallScore as number) : 0,
      accuracy: dim(e.accuracy),
      clarity: dim(e.clarity),
      completeness: dim(e.completeness),
      understanding: dim(e.understanding),
      misconceptions: arr(e.misconceptions),
      strengths: arr(e.strengths),
      suggestions: arr(e.suggestions),
      followUpQuestions: arr(e.followUpQuestions),
    };
  }
  const rawStatus = typeof r.status === 'string' ? (r.status as string) : 'pending';
  const status: TeachBackSession['status'] =
    rawStatus === 'pending' ? 'pending'
    : rawStatus === 'submitted' || rawStatus === 'in_progress' ? 'submitted'
    : 'evaluated';
  const msgs = Array.isArray(r.challengeMessages)
    ? (r.challengeMessages as unknown[]).filter(
        (m): m is ChallengeMessage =>
          !!m && typeof m === 'object'
          && ((m as { role?: unknown }).role === 'ai' || (m as { role?: unknown }).role === 'user')
          && typeof (m as { content?: unknown }).content === 'string',
      )
    : [];
  return {
    ...base,
    ...(typeof r.id === 'string' ? { id: r.id as string } : {}),
    ...(typeof r.userId === 'string' ? { userId: r.userId as string } : {}),
    ...(typeof r.topic === 'string' ? { topic: r.topic as string } : {}),
    ...(typeof r.referenceContent === 'string' ? { referenceContent: r.referenceContent as string } : {}),
    ...(typeof r.userExplanation === 'string' ? { userExplanation: r.userExplanation as string } : {}),
    ...(typeof r.studySetId === 'string' ? { studySetId: r.studySetId as string } : {}),
    ...(typeof r.difficultyLevel === 'string' ? { difficultyLevel: r.difficultyLevel as string } : {}),
    ...(typeof r.createdAt === 'string' ? { createdAt: r.createdAt as string } : {}),
    ...(typeof r.updatedAt === 'string' ? { updatedAt: r.updatedAt as string } : {}),
    ...(typeof r.xpAwarded === 'number' ? { xpAwarded: r.xpAwarded as number } : {}),
    evaluation,
    status,
    challengeMessages: msgs,
  };
};

export const teachBackService = {
  async create(topic: string, referenceContent?: string, studySetId?: string): Promise<TeachBackSession> {
    const res = await api.post(ENDPOINTS.teachBack.create, { topic, referenceContent, studySetId });
    return normalizeSession(res.data, '');
  },

  async createFromStudySet(studySetId: string): Promise<TeachBackSession> {
    const res = await api.post(ENDPOINTS.teachBack.createFromStudySet, { studySetId });
    return normalizeSession(res.data, '');
  },

  async list(): Promise<TeachBackSession[]> {
    const res = await api.get(ENDPOINTS.teachBack.list);
    const items = Array.isArray(res.data) ? res.data : [];
    return items.map((s, i) => normalizeSession(s, `session-${i}`));
  },

  async get(id: string): Promise<TeachBackSession> {
    const res = await api.get(ENDPOINTS.teachBack.get(id));
    return normalizeSession(res.data, id);
  },

  async getEssentials(id: string): Promise<TopicEssentials> {
    const res = await api.get(ENDPOINTS.teachBack.essentials(id));
    return normalizeEssentials(res.data);
  },

  async submit(id: string, explanation: string, difficultyLevel?: string): Promise<TeachBackSession> {
    const res = await api.post(ENDPOINTS.teachBack.submit(id), { explanation, difficultyLevel });
    return normalizeSession(res.data, id);
  },

  async evaluate(id: string): Promise<TeachBackSession> {
    const res = await api.post(ENDPOINTS.teachBack.evaluate(id));
    return normalizeSession(res.data, id);
  },

  async startChallenge(id: string): Promise<{ messages: ChallengeMessage[] }> {
    const res = await api.post(ENDPOINTS.teachBack.challengeStart(id));
    const msgs = Array.isArray(res.data?.messages) ? res.data.messages : [];
    return { messages: msgs };
  },

  async respondToChallenge(id: string, message: string): Promise<{ messages: ChallengeMessage[]; convinced: boolean }> {
    const res = await api.post(ENDPOINTS.teachBack.challengeRespond(id), { message });
    const msgs = Array.isArray(res.data?.messages) ? res.data.messages : [];
    return { messages: msgs, convinced: res.data?.convinced === true };
  },

  async delete(id: string): Promise<void> {
    await api.delete(ENDPOINTS.teachBack.delete(id));
  },
};
