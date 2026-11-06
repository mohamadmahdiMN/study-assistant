import api from '@/services/api';
import { ENDPOINTS } from '@/config/api';

export interface ResearchSource {
  type: 'knowledge_base' | 'web';
  title: string;
  url?: string;
  content: string;
  relevanceScore: number;
}

export interface ResearchOutlineSection {
  heading: string;
  content: string;
  keyPoints: string[];
  sources: number[];
}

export interface ResearchOutline {
  title: string;
  executiveSummary: string;
  sections: ResearchOutlineSection[];
}

export interface ResearchSettings {
  sourceTypes?: string[];
  outputFormat?: 'detailed' | 'summary' | 'bullets';
  includeWebSearch?: boolean;
}

export interface ResearchSession {
  id: string;
  userId: string;
  query: string;
  knowledgeBaseIds: string[];
  status: 'pending' | 'planning' | 'researching' | 'synthesizing' | 'completed' | 'failed';
  sources: ResearchSource[];
  synthesis: string | null;
  outline: ResearchOutline | null;
  depth: 'quick' | 'standard' | 'comprehensive';
  settings: ResearchSettings;
  createdAt: string;
  updatedAt: string;
}

export interface CreateResearchRequest {
  query: string;
  knowledgeBaseIds?: string[];
  depth?: 'quick' | 'standard' | 'comprehensive';
  sourceTypes?: string[];
  outputFormat?: 'detailed' | 'summary' | 'bullets';
}

const VALID_STATUSES: ResearchSession['status'][] = [
  'pending',
  'planning',
  'researching',
  'synthesizing',
  'completed',
  'failed',
];

const VALID_DEPTHS: ResearchSession['depth'][] = ['quick', 'standard', 'comprehensive'];

/**
 * Normalizes backend payloads (current contract and legacy rows) into the
 * UI model so pages never crash on missing status/sources/outline/depth.
 */
export function normalizeResearchSession(raw: unknown): ResearchSession {
  const r = (raw ?? {}) as Record<string, unknown>;

  const rawSources = Array.isArray(r.sources) ? (r.sources as Record<string, unknown>[]) : [];
  const sources: ResearchSource[] = rawSources.map((s) => ({
    type: s?.type === 'knowledge_base' ? 'knowledge_base' : 'web',
    title: String(s?.title ?? 'Reference'),
    url: typeof s?.url === 'string' && s.url ? s.url : undefined,
    content: String(s?.content ?? ''),
    relevanceScore:
      typeof s?.relevanceScore === 'number' && Number.isFinite(s.relevanceScore)
        ? (s.relevanceScore as number)
        : 0.8,
  }));

  const outlineRaw = r.outline as ResearchOutline | null | undefined;
  const outline: ResearchOutline | null =
    outlineRaw && Array.isArray(outlineRaw.sections)
      ? {
          title: String(outlineRaw.title ?? r.query ?? ''),
          executiveSummary: String(outlineRaw.executiveSummary ?? ''),
          sections: outlineRaw.sections.map((sec) => ({
            heading: String(sec?.heading ?? ''),
            content: String(sec?.content ?? ''),
            keyPoints: Array.isArray(sec?.keyPoints) ? sec.keyPoints.map(String) : [],
            sources: Array.isArray(sec?.sources)
              ? sec.sources.filter((n) => typeof n === 'number')
              : [],
          })),
        }
      : null;

  const settingsRaw = (r.settings ?? {}) as ResearchSettings;
  const outputFormat = settingsRaw.outputFormat;
  const status = r.status as ResearchSession['status'];
  const depth = r.depth as ResearchSession['depth'];

  return {
    id: String(r.id ?? ''),
    userId: String(r.userId ?? ''),
    query: String(r.query ?? ''),
    knowledgeBaseIds: Array.isArray(r.knowledgeBaseIds)
      ? (r.knowledgeBaseIds as unknown[]).map(String)
      : [],
    status: VALID_STATUSES.includes(status) ? status : 'completed',
    sources,
    synthesis:
      typeof r.synthesis === 'string'
        ? (r.synthesis as string)
        : typeof r.synthesizedReport === 'string'
          ? (r.synthesizedReport as string)
          : null,
    outline,
    depth: VALID_DEPTHS.includes(depth) ? depth : 'standard',
    settings: {
      sourceTypes: Array.isArray(settingsRaw.sourceTypes)
        ? settingsRaw.sourceTypes.map(String)
        : ['web'],
      outputFormat:
        outputFormat === 'summary' || outputFormat === 'bullets' || outputFormat === 'detailed'
          ? outputFormat
          : 'detailed',
      includeWebSearch: settingsRaw.includeWebSearch,
    },
    createdAt: String(r.createdAt ?? ''),
    updatedAt: String(r.updatedAt ?? r.createdAt ?? ''),
  };
}

export const researchService = {
  async list(): Promise<ResearchSession[]> {
    const res = await api.get(ENDPOINTS.research.list);
    const data = Array.isArray(res.data) ? res.data : [];
    return data.map(normalizeResearchSession);
  },

  async get(id: string): Promise<ResearchSession> {
    const res = await api.get(ENDPOINTS.research.get(id));
    return normalizeResearchSession(res.data);
  },

  async create(data: CreateResearchRequest): Promise<ResearchSession> {
    const res = await api.post(ENDPOINTS.research.create, data);
    return normalizeResearchSession(res.data);
  },

  async start(id: string, includeWebSearch = true): Promise<ResearchSession> {
    const res = await api.post(ENDPOINTS.research.start(id), { includeWebSearch });
    return normalizeResearchSession(res.data);
  },

  async delete(id: string): Promise<void> {
    await api.delete(ENDPOINTS.research.delete(id));
  },
};
