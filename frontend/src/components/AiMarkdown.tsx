import { useMemo } from 'react';
import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import { InlineMath, BlockMath } from 'react-katex';
import 'katex/dist/katex.min.css';
import { cn } from '@/lib/utils';

function looksLikeLatex(s: string): boolean {
  const t = s.trim();
  if (!t || /\s{2,}/.test(t)) return false;
  if (/[+\-*/=^_{}\\]/.test(t) && /[a-zA-Z\\]/.test(t) && t.length < 120) return true;
  return /\\(frac|sqrt|sum|int|alpha|beta|theta|pi|times|cdot|leq|geq|neq|rightarrow|infty)/.test(t);
}

function SafeMath({ math, block }: { math: string; block?: boolean }) {
  const renderError = () => <code className="rounded bg-muted px-1.5 py-0.5 font-mono text-[0.85em]" dir="ltr">{math}</code>;
  if (block) {
    return (
      <div className="my-3 overflow-x-auto rounded-lg bg-muted/40 border border-border/60 px-4 py-3" dir="ltr">
        <BlockMath math={math} renderError={renderError} />
      </div>
    );
  }
  return <InlineMath math={math} renderError={renderError} />;
}

/** Split text into math ($$..$$ / $..$) and plain segments, preserving order. */
function splitMath(text: string): { type: 'math' | 'text'; block: boolean; value: string }[] {
  const out: { type: 'math' | 'text'; block: boolean; value: string }[] = [];
  const re = /(\$\$[\s\S]+?\$\$|\$[^$\n]+?\$)/g;
  let last = 0;
  let m: RegExpExecArray | null;
  while ((m = re.exec(text)) !== null) {
    if (m.index > last) out.push({ type: 'text', block: false, value: text.slice(last, m.index) });
    const tok = m[0];
    if (tok.startsWith('$$')) out.push({ type: 'math', block: true, value: tok.slice(2, -2) });
    else {
      const inner = tok.slice(1, -1);
      if (looksLikeLatex(inner)) out.push({ type: 'math', block: false, value: inner });
      else out.push({ type: 'text', block: false, value: tok });
    }
    last = m.index + tok.length;
  }
  if (last < text.length) out.push({ type: 'text', block: false, value: text.slice(last) });
  return out;
}


/**
 * Shared renderer for every AI-generated answer in Learnyx.
 * Real Markdown (headings, lists, tables, code, quotes) + KaTeX math.
 * Fully RTL-aware; math + code blocks are always forced LTR.
 */
export function AiMarkdown({ text, className, compact }: { text: unknown; className?: string; compact?: boolean }) {
  const raw = useMemo(() => {
    if (text === null || text === undefined) return '';
    if (typeof text === 'string') return text;
    return String(text);
  }, [text]);
  const segments = useMemo(() => splitMath(raw), [raw]);
  return (
    <div className={cn('ai-markdown', compact && 'ai-markdown-compact', className)}>
      {segments.map((seg, i) => {
        if (seg.type === 'math') return <SafeMath key={i} math={seg.value} block={seg.block} />;
        return (
          <ReactMarkdown
            key={i}
            remarkPlugins={[remarkGfm]}
            components={{
              h1: ({ children }) => <h3 className="mt-4 first:mt-0 mb-2 text-base font-bold text-foreground">{children}</h3>,
              h2: ({ children }) => <h4 className="mt-4 first:mt-0 mb-2 text-[15px] font-bold text-foreground">{children}</h4>,
              h3: ({ children }) => <h5 className="mt-3 first:mt-0 mb-1.5 text-sm font-bold text-foreground">{children}</h5>,
              p: ({ children }) => <p className="my-2 leading-7 text-foreground/90 first:mt-0 last:mb-0">{children}</p>,
              ul: ({ children }) => <ul className="my-2 space-y-1.5 ps-1 ai-ul">{children}</ul>,
              ol: ({ children }) => <ol className="my-2 space-y-1.5 ps-1 ai-ol">{children}</ol>,
              li: ({ children }) => <li className="leading-7 text-foreground/90">{children}</li>,
              strong: ({ children }) => <strong className="font-semibold text-foreground">{children}</strong>,
              blockquote: ({ children }) => (
                <blockquote className="my-3 border-s-2 border-green-500 bg-green-500/5 px-3 py-2 text-sm text-muted-foreground">
                  {children}
                </blockquote>
              ),
              table: ({ children }) => (
                <div className="my-3 overflow-x-auto rounded-lg border border-border">
                  <table className="w-full min-w-[420px] border-collapse text-sm">{children}</table>
                </div>
              ),
              thead: ({ children }) => <thead className="bg-muted/60">{children}</thead>,
              th: ({ children }) => <th className="border-b border-border px-3 py-2 text-start font-semibold">{children}</th>,
              td: ({ children }) => <td className="border-b border-border/60 px-3 py-2 align-top leading-6">{children}</td>,
              code: ({ children, className: codeCls }) => {
                // Inside <pre> (block code) — render plain, parent handles styling.
                if (codeCls && /language-/.test(codeCls)) return <code className={codeCls}>{children}</code>;
                return (
                  <code dir="ltr" className="mx-0.5 inline-block rounded-md border border-border/70 bg-muted/70 px-1.5 py-px font-mono text-[0.82em] text-foreground">
                    {children}
                  </code>
                );
              },
              pre: ({ children }) => (
                <pre dir="ltr" className="my-3 overflow-x-auto rounded-xl border border-zinc-800 bg-zinc-950 p-4 font-mono text-[13px] leading-6 text-zinc-100">
                  {children}
                </pre>
              ),
              hr: () => <hr className="my-4 border-border" />,
            }}
          >
            {seg.value}
          </ReactMarkdown>
        );
      })}
    </div>
  );
}

export default AiMarkdown;
