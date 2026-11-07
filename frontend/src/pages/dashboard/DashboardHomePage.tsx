import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useAuth } from '@/contexts/AuthContext';
import { useStudySetsStore } from '@/stores/useStudySetsStore';
import { useGamificationStore } from '@/stores/useGamificationStore';
import { DashboardLayout } from '@/layouts/DashboardLayout';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { Spinner } from '@/components/ui/spinner';
import { XPProgressBar } from '@/components/XPProgressBar';
import {
  Plus, Library, BookOpen, Brain, MessageSquare, ArrowRight,
  Target, PlayCircle, FileQuestion, BarChart3, Calendar, Gamepad2,
} from 'lucide-react';
import api from '@/services/api';
import { ENDPOINTS } from '@/config/api';

interface UserStats {
  studySetsCount: number;
  flashcardsCount: number;
  quizzesCompleted: number;
  streakDays: number;
}

interface DueCardsInfo {
  totalDue: number;
  studySets: { id: string; title: string; dueCount: number }[];
}

function getGreetingKey(): string {
  const hour = new Date().getHours();
  if (hour < 12) return 'dashboard.greeting.morning';
  if (hour < 17) return 'dashboard.greeting.afternoon';
  return 'dashboard.greeting.evening';
}

const primaryButtonClass = 'rounded-lg bg-green-700 bg-none text-white shadow-none hover:bg-green-800 dark:bg-green-700 dark:hover:bg-green-800';

export function DashboardHomePage() {
  const { t } = useTranslation();
  const { user } = useAuth();
  const { studySets, isLoading, error, fetchStudySets } = useStudySetsStore();
  const { fetchGamification } = useGamificationStore();
  const [now] = useState(() => Date.now());
  const [stats, setStats] = useState<UserStats | null>(null);
  const [dueCards, setDueCards] = useState<DueCardsInfo | null>(null);

  useEffect(() => {
    const fetchUserStats = async () => {
      try {
        const response = await api.get(ENDPOINTS.users.stats);
        setStats(response.data);
      } catch (error) {
        console.error('Failed to fetch user stats:', error);
        // Fallback to calculated values
        setStats(null);
      }
    };

    const fetchDueCards = async () => {
      try {
        // Try to get due flashcards count
        const response = await api.get('/flashcards/due?limit=100');
        const flashcards = response.data.data || response.data || [];

        // Group by study set
        const studySetDueMap = new Map<string, { id: string; title: string; dueCount: number }>();
        for (const card of flashcards) {
          const existing = studySetDueMap.get(card.studySetId);
          if (existing) {
            existing.dueCount++;
          } else {
            studySetDueMap.set(card.studySetId, {
              id: card.studySetId,
              title: card.studySetTitle || 'Study Set',
              dueCount: 1,
            });
          }
        }

        setDueCards({
          totalDue: flashcards.length,
          studySets: Array.from(studySetDueMap.values()),
        });
      } catch (error) {
        console.error('Failed to fetch due cards:', error);
        setDueCards({ totalDue: 0, studySets: [] });
      }
    };

    fetchStudySets({ limit: 5 });
    fetchUserStats();
    fetchDueCards();
    fetchGamification();
  }, [fetchStudySets, fetchGamification]);

  const recentStudySets = studySets.slice(0, 5);
  const totalFlashcards = stats?.flashcardsCount ?? studySets.reduce((sum, set) => sum + set.flashcardsCount, 0);
  const studySetsCount = stats?.studySetsCount ?? studySets.length;
  const quizzesCompleted = stats?.quizzesCompleted ?? 0;
  const totalDue = dueCards?.totalDue ?? 0;

  // Continue with the first study set returned by the due-card API.
  const continueStudySet = dueCards?.studySets?.[0];
  const matchingStudySet = continueStudySet
    ? studySets.find(s => s.id === continueStudySet.id)
    : null;

  const upcomingExams = studySets
    .filter((set) => set.examDate && new Date(set.examDate).getTime() > now)
    .sort((a, b) => new Date(a.examDate!).getTime() - new Date(b.examDate!).getTime())
    .slice(0, 3);
  const quickActions = [
    { icon: Plus, key: 'newStudySet', href: '/dashboard/study-sets/create' },
    { icon: Brain, key: 'knowledgeBase', href: '/dashboard/knowledge-base' },
    { icon: MessageSquare, key: 'aiChat', href: '/dashboard/chat' },
    { icon: BarChart3, key: 'viewAnalytics', href: '/dashboard/analytics' },
    { icon: Gamepad2, key: 'joinLiveQuiz', href: '/dashboard/live-quiz' },
  ];

  return (
    <DashboardLayout>
      <div className="mx-auto max-w-6xl space-y-6">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div className="min-w-0">
            <h1 className="break-words text-2xl font-semibold tracking-tight">
              {t('dashboard.welcome', { greeting: t(getGreetingKey()), name: user?.name?.split(' ')[0] || t('dashboard.learner') })}
            </h1>
            <p className="mt-1 text-sm text-muted-foreground">
              {totalDue > 0
                ? t('dashboard.cardsWaiting', { count: totalDue })
                : t('dashboard.readyToContinue')}
            </p>
          </div>
          <Button className={`${primaryButtonClass} shrink-0 self-start`} asChild>
            <Link to="/dashboard/study-sets/create">
              <Plus className="h-4 w-4 me-2" aria-hidden="true" />
              {t('dashboard.createStudySet')}
            </Link>
          </Button>
        </div>

        {matchingStudySet && continueStudySet && continueStudySet.dueCount > 0 && (
          <Card className="border-green-700/30 bg-green-700/5 p-4 shadow-none sm:p-6">
            <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
              <div className="flex min-w-0 items-start gap-3">
                <PlayCircle className="mt-1 h-5 w-5 shrink-0 text-green-700 dark:text-green-400" aria-hidden="true" />
                <div className="min-w-0">
                  <h2 className="text-sm font-medium text-muted-foreground">{t('dashboard.continueStudying')}</h2>
                  <p className="mt-1 break-words text-lg font-semibold">{matchingStudySet.title}</p>
                  <p className="mt-1 text-sm text-muted-foreground">
                    {t('dashboard.cardsDueForReview', { count: continueStudySet.dueCount })}
                  </p>
                </div>
              </div>
              <Button className={`${primaryButtonClass} shrink-0 self-start sm:self-center`} asChild>
                <Link to={`/dashboard/study-sets/${matchingStudySet.id}/study`}>
                  {t('dashboard.studyNow')}
                  <ArrowRight className="ms-2 h-4 w-4 rtl:rotate-180" aria-hidden="true" />
                </Link>
              </Button>
            </div>
          </Card>
        )}

        <Card className="shadow-none">
          <dl className="grid grid-cols-2 sm:grid-cols-4">
            {[
              { icon: Library, value: studySetsCount, label: 'studySets' },
              { icon: BookOpen, value: totalFlashcards, label: 'flashcards' },
              { icon: Target, value: totalDue, label: 'dueToday' },
              { icon: FileQuestion, value: quizzesCompleted, label: 'quizzesDone' },
            ].map(({ icon: Icon, value, label }) => (
              <div key={label} className="min-w-0 p-4 sm:p-5">
                <dt className="flex items-center gap-2 text-sm text-muted-foreground">
                  <Icon className="h-4 w-4 shrink-0" aria-hidden="true" />
                  {t(`dashboard.stats.${label}`)}
                </dt>
                <dd className="mt-2 text-2xl font-semibold tabular-nums">{value}</dd>
              </div>
            ))}
          </dl>
        </Card>

        <div className="grid items-start gap-6 xl:grid-cols-[minmax(0,1fr)_20rem]">
          <div className="min-w-0 space-y-6">
            <Card className="overflow-hidden shadow-none">
              <div className="flex items-center justify-between gap-2 border-b border-border px-4 py-3 sm:px-5">
                <h2 className="font-semibold">{t('dashboard.recentStudySets')}</h2>
                <Button variant="ghost" size="sm" className="shrink-0 rounded-lg" asChild>
                  <Link to="/dashboard/study-sets">
                    {t('common.viewAll')}
                    <ArrowRight className="ms-1 h-4 w-4 rtl:rotate-180" aria-hidden="true" />
                  </Link>
                </Button>
              </div>
              {isLoading ? (
                <div className="flex items-center justify-center gap-2 py-12 text-sm text-muted-foreground" role="status">
                  <Spinner className="h-5 w-5 motion-reduce:animate-none" />
                  {t('common.loading')}
                </div>
              ) : error ? (
                <div className="space-y-3 p-6 text-center" role="alert">
                  <p className="text-sm text-muted-foreground">{t('dashboard.studySetsError')}</p>
                  <Button variant="outline" className="rounded-lg" onClick={() => fetchStudySets({ limit: 5 })}>
                    {t('common.tryAgain')}
                  </Button>
                </div>
              ) : recentStudySets.length === 0 ? (
                <div className="px-4 py-10 text-center sm:px-6">
                  <Library className="mx-auto mb-3 h-6 w-6 text-muted-foreground" aria-hidden="true" />
                  <h3 className="font-medium">{t('dashboard.noStudySetsYet')}</h3>
                  <p className="mt-2 text-sm text-muted-foreground">{t('dashboard.createFirstStudySet')}</p>
                  <Button className={`${primaryButtonClass} mt-4`} asChild>
                    <Link to="/dashboard/study-sets/create">
                      <Plus className="me-2 h-4 w-4" aria-hidden="true" />
                      {t('dashboard.createStudySet')}
                    </Link>
                  </Button>
                </div>
              ) : (
                <ul className="divide-y divide-border">
                  {recentStudySets.map((studySet) => (
                    <li key={studySet.id}>
                      <Link to={`/dashboard/study-sets/${studySet.id}`} className="flex items-center gap-3 p-4 transition-colors hover:bg-muted/50 sm:px-5">
                        {studySet.coverImageUrl ? (
                          <img src={studySet.coverImageUrl} alt="" className="h-10 w-10 shrink-0 rounded-md object-cover" />
                        ) : (
                          <Library className="h-5 w-5 shrink-0 text-muted-foreground" aria-hidden="true" />
                        )}
                        <div className="min-w-0 flex-1">
                          <h3 className="truncate text-sm font-medium">{studySet.title}</h3>
                          <p className="mt-1 text-sm text-muted-foreground">{studySet.flashcardsCount} {t('common.cards')}</p>
                        </div>
                        <ArrowRight className="h-4 w-4 shrink-0 text-muted-foreground rtl:rotate-180" aria-hidden="true" />
                      </Link>
                    </li>
                  ))}
                </ul>
              )}
            </Card>

            {upcomingExams.length > 0 && (
              <Card className="overflow-hidden shadow-none">
                <h2 className="border-b border-border px-4 py-4 font-semibold sm:px-5">{t('dashboard.upcomingExams')}</h2>
                <ul className="divide-y divide-border">
                  {upcomingExams.map((studySet) => {
                    const daysUntil = Math.ceil((new Date(studySet.examDate!).getTime() - now) / 86400000);
                    return (
                      <li key={studySet.id}>
                        <Link to={`/dashboard/study-sets/${studySet.id}`} className="flex items-center gap-3 p-4 transition-colors hover:bg-muted/50 sm:px-5">
                          <Calendar className="h-5 w-5 shrink-0 text-muted-foreground" aria-hidden="true" />
                          <div className="min-w-0 flex-1">
                            <h3 className="truncate text-sm font-medium">{studySet.title}</h3>
                            <p className="mt-1 text-sm text-muted-foreground">{studySet.examSubject || t('dashboard.exam')}</p>
                          </div>
                          <span className="shrink-0 text-sm font-medium tabular-nums">{t('common.daysLeft', { count: daysUntil })}</span>
                        </Link>
                      </li>
                    );
                  })}
                </ul>
              </Card>
            )}
          </div>

          <div className="min-w-0 space-y-6">
            <Card className="overflow-hidden shadow-none">
              <h2 className="border-b border-border px-4 py-4 font-semibold sm:px-5">{t('dashboard.quickActions.title')}</h2>
              <ul className="divide-y divide-border">
                {quickActions.map(({ icon: Icon, key, href }) => (
                  <li key={key}>
                    <Link to={href} className="flex items-start gap-3 p-4 transition-colors hover:bg-muted/50 sm:px-5">
                      <Icon className="mt-0.5 h-5 w-5 shrink-0 text-muted-foreground" aria-hidden="true" />
                      <div className="min-w-0">
                        <h3 className="text-sm font-medium">{t(`dashboard.quickActions.${key}`)}</h3>
                        <p className="mt-1 text-sm text-muted-foreground">{t(`dashboard.quickActions.${key}Desc`)}</p>
                      </div>
                    </Link>
                  </li>
                ))}
              </ul>
            </Card>
            <Card className="p-4 shadow-none sm:p-5">
              <XPProgressBar />
            </Card>
          </div>
        </div>

        {user?.plan === 'free' && (
          <div className="flex flex-col gap-3 border-t border-border pt-5 sm:flex-row sm:items-center sm:justify-between">
            <div>
              <h2 className="text-sm font-medium">{t('dashboard.upgradeBanner.title')}</h2>
              <p className="mt-1 text-sm text-muted-foreground">{t('dashboard.upgradeBanner.description')}</p>
            </div>
            <Button variant="outline" className="self-start rounded-lg" asChild>
              <Link to="/pricing">{t('common.upgradeNow')}</Link>
            </Button>
          </div>
        )}
      </div>
    </DashboardLayout>
  );
}
