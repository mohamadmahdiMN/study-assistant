import { motion } from 'framer-motion';
import {
  ArrowRight,
  ArrowUpRight,
  BarChart3,
  Check,
  FlaskConical,
  GraduationCap,
  Layers,
  LayoutGrid,
  MessageSquare,
  Mic,
  Play,
  Route,
  Sparkles,
  Trophy,
} from 'lucide-react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useAuth } from '@/contexts/AuthContext';
import { Button } from '@/components/ui/button';
import { cn } from '@/lib/utils';

interface RealFeature {
  key: string;
  icon: React.ComponentType<{ className?: string }>;
  gradient: string;
  glow: string;
  href: string;
  span: string;
  large?: boolean;
}

const REAL_FEATURES: RealFeature[] = [
  {
    key: 'flashcards',
    icon: Layers,
    gradient: 'from-amber-500 to-orange-500',
    glow: 'group-hover:shadow-amber-500/10',
    href: '/dashboard/study-sets',
    span: 'md:col-span-4',
    large: true,
  },
  {
    key: 'chat',
    icon: MessageSquare,
    gradient: 'from-indigo-500 to-blue-500',
    glow: 'group-hover:shadow-indigo-500/10',
    href: '/dashboard/chat',
    span: 'md:col-span-2',
  },
  {
    key: 'examClone',
    icon: GraduationCap,
    gradient: 'from-fuchsia-500 to-pink-500',
    glow: 'group-hover:shadow-fuchsia-500/10',
    href: '/dashboard/exam-clone',
    span: 'md:col-span-2',
  },
  {
    key: 'problemSolver',
    icon: Sparkles,
    gradient: 'from-violet-500 to-purple-500',
    glow: 'group-hover:shadow-violet-500/10',
    href: '/dashboard/problem-solver',
    span: 'md:col-span-4',
    large: true,
  },
  {
    key: 'teachBack',
    icon: Mic,
    gradient: 'from-emerald-500 to-teal-500',
    glow: 'group-hover:shadow-emerald-500/10',
    href: '/dashboard/teach-back',
    span: 'md:col-span-2',
  },
  {
    key: 'research',
    icon: FlaskConical,
    gradient: 'from-cyan-500 to-sky-500',
    glow: 'group-hover:shadow-cyan-500/10',
    href: '/dashboard/research',
    span: 'md:col-span-2',
  },
  {
    key: 'paths',
    icon: Route,
    gradient: 'from-lime-500 to-green-500',
    glow: 'group-hover:shadow-lime-500/10',
    href: '/dashboard/learning-paths',
    span: 'md:col-span-2',
  },
  {
    key: 'liveQuiz',
    icon: Trophy,
    gradient: 'from-rose-500 to-red-500',
    glow: 'group-hover:shadow-rose-500/10',
    href: '/dashboard/live-quiz',
    span: 'md:col-span-3',
    large: true,
  },
  {
    key: 'analytics',
    icon: BarChart3,
    gradient: 'from-sky-500 to-indigo-500',
    glow: 'group-hover:shadow-sky-500/10',
    href: '/dashboard/analytics',
    span: 'md:col-span-3',
    large: true,
  },
];

function FeatureCard({ feature, index }: { feature: RealFeature; index: number }) {
  const { t } = useTranslation();
  const Icon = feature.icon;

  const bullets = t(`homeFeatures.items.${feature.key}.bullets`, {
    returnObjects: true,
  }) as unknown as string[];
  const points = Array.isArray(bullets) ? bullets : [];

  const handleMouseMove = (e: React.MouseEvent<HTMLElement>) => {
    const el = e.currentTarget;
    const rect = el.getBoundingClientRect();
    el.style.setProperty('--mx', `${e.clientX - rect.left}px`);
    el.style.setProperty('--my', `${e.clientY - rect.top}px`);
  };

  return (
    <motion.div
      initial={{ opacity: 0, y: 28 }}
      whileInView={{ opacity: 1, y: 0 }}
      viewport={{ once: true, margin: '-60px' }}
      transition={{ duration: 0.55, delay: (index % 3) * 0.08, ease: 'easeOut' }}
      className={cn('h-full', feature.span)}
    >
      <Link
        to={feature.href}
        onMouseMove={handleMouseMove}
        className={cn(
          'group relative flex h-full flex-col overflow-hidden rounded-2xl border border-border/60 bg-card p-5',
          'transition-all duration-300 hover:-translate-y-1 hover:border-border hover:shadow-xl',
          feature.glow
        )}
      >
        {/* Cursor spotlight */}
        <div
          aria-hidden
          className="pointer-events-none absolute inset-0 opacity-0 transition-opacity duration-300 group-hover:opacity-100"
          style={{
            background:
              'radial-gradient(340px circle at var(--mx, 50%) var(--my, 50%), rgba(99,102,241,0.12), transparent 70%)',
          }}
        />

        <div className="relative flex items-start justify-between">
          <div
            className={cn(
              'flex h-11 w-11 items-center justify-center rounded-xl bg-gradient-to-br text-white shadow-md transition-transform duration-300 group-hover:scale-110 group-hover:-rotate-3',
              feature.gradient
            )}
          >
            <Icon className="h-5 w-5" />
          </div>
          <span className="flex h-8 w-8 items-center justify-center rounded-full border border-border/60 text-muted-foreground transition-all duration-300 group-hover:border-transparent group-hover:bg-foreground group-hover:text-background">
            <ArrowUpRight className="h-4 w-4 transition-transform duration-300 group-hover:rotate-45" />
          </span>
        </div>

        <h3 className="relative mt-4 font-semibold leading-snug">
          {t(`homeFeatures.items.${feature.key}.title`)}
        </h3>
        <p className="relative mt-1.5 text-sm leading-relaxed text-muted-foreground">
          {t(`homeFeatures.items.${feature.key}.desc`)}
        </p>

        {feature.large && points.length > 0 && (
          <ul className="relative mt-4 space-y-1.5">
            {points.map((point) => (
              <li key={point} className="flex items-center gap-2 text-[13px] text-muted-foreground">
                <span
                  className={cn(
                    'flex h-4 w-4 shrink-0 items-center justify-center rounded-full bg-gradient-to-br text-white',
                    feature.gradient
                  )}
                >
                  <Check className="h-2.5 w-2.5" strokeWidth={3.5} />
                </span>
                {point}
              </li>
            ))}
          </ul>
        )}

        <span className="relative mt-auto inline-flex items-center gap-1 pt-4 text-[13px] font-medium text-primary">
          {t('homeFeatures.open')}
          <ArrowRight className="h-3.5 w-3.5 transition-transform duration-300 group-hover:translate-x-1" />
        </span>
      </Link>
    </motion.div>
  );
}

export function FeaturesSection() {
  const { t } = useTranslation();
  const { isAuthenticated } = useAuth();
  const ctaLink = isAuthenticated ? '/dashboard' : '/welcome';

  return (
    <section className="relative overflow-hidden py-20 lg:py-28">
      {/* Background */}
      <div aria-hidden className="absolute inset-0 -z-10">
        <div className="absolute left-1/2 top-0 h-[420px] w-[720px] -translate-x-1/2 rounded-full bg-indigo-500/[0.07] blur-3xl dark:bg-indigo-500/[0.1]" />
        <div className="absolute -left-40 bottom-0 h-[380px] w-[380px] rounded-full bg-fuchsia-500/[0.06] blur-3xl" />
        <div className="absolute -right-40 top-1/3 h-[380px] w-[380px] rounded-full bg-cyan-500/[0.06] blur-3xl" />
        <div className="absolute inset-0 bg-[linear-gradient(rgba(99,102,241,0.05)_1px,transparent_1px),linear-gradient(90deg,rgba(99,102,241,0.05)_1px,transparent_1px)] bg-[size:56px_56px] [mask-image:radial-gradient(ellipse_70%_60%_at_50%_40%,black,transparent)]" />
      </div>

      <div className="container mx-auto px-6 sm:px-10 lg:px-16 xl:px-24">
        {/* Header */}
        <div className="mx-auto mb-12 max-w-3xl text-center">
          <motion.div
            initial={{ opacity: 0, y: 20 }}
            whileInView={{ opacity: 1, y: 0 }}
            viewport={{ once: true }}
            transition={{ duration: 0.6 }}
          >
            <span className="inline-flex items-center gap-2 rounded-full border border-indigo-500/25 bg-indigo-500/10 px-4 py-1.5 text-sm font-medium text-indigo-600 dark:text-indigo-400">
              <LayoutGrid className="h-4 w-4" />
              {t('homeFeatures.badge')}
            </span>

            <h2 className="mb-4 mt-5 text-3xl font-bold leading-tight md:text-4xl lg:text-5xl">
              {t('homeFeatures.title')}{' '}
              <span className="bg-gradient-to-r from-indigo-500 via-violet-500 to-fuchsia-500 bg-clip-text text-transparent">
                {t('homeFeatures.titleHighlight')}
              </span>
            </h2>

            <p className="mx-auto max-w-2xl text-lg leading-relaxed text-muted-foreground">
              {t('homeFeatures.description')}
            </p>
          </motion.div>
        </div>

        {/* Bento grid of real features */}
        <div className="grid grid-cols-1 gap-4 md:grid-cols-6">
          {REAL_FEATURES.map((feature, i) => (
            <FeatureCard key={feature.key} feature={feature} index={i} />
          ))}
        </div>

        {/* CTA */}
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          whileInView={{ opacity: 1, y: 0 }}
          viewport={{ once: true }}
          transition={{ duration: 0.6 }}
          className="mt-12 flex flex-col items-center justify-center gap-3 sm:flex-row"
        >
          <Button
            size="lg"
            className="h-12 bg-gradient-to-r from-indigo-600 to-violet-600 px-8 text-base text-white shadow-lg shadow-indigo-500/25 hover:from-indigo-700 hover:to-violet-700"
            asChild
          >
            <Link to={ctaLink}>
              <Play className="mr-2 h-4 w-4" />
              {t('homeFeatures.startFree')}
            </Link>
          </Button>
          <Button size="lg" variant="outline" className="h-12 px-8 text-base" asChild>
            <Link to="/features">
              {t('homeFeatures.browseAll')}
              <ArrowRight className="ml-2 h-4 w-4" />
            </Link>
          </Button>
        </motion.div>
      </div>
    </section>
  );
}
