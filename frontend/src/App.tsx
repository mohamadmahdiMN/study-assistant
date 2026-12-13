import { Routes, Route, Navigate, Link, useLocation } from 'react-router-dom';
import { useEffect, lazy, Suspense } from 'react';
import { useTranslation } from 'react-i18next';
import { Toaster } from 'sonner';
import { GlobalErrorOverlay } from '@/components/ui/GlobalErrorOverlay';
import { useAuth } from '@/contexts/AuthContext';
import { isRtlLanguage } from '@/lib/i18n';
import { FullPageSpinner } from '@/components/ui/spinner';
// Route-level code splitting: public pages load eagerly, dashboard pages lazy.
import {
  HomePage,
  AboutPage,
  FeaturesPage,
  ContactPage,
  PrivacyPage,
  TermsPage,
  SupportPage,
  FAQPage,
  CookiesPage,
  DataDeletionPage,
  SitemapPage,
  BlogPage,
  BlogPostPage,
  LoginPage,
  RegisterPage,
  ForgotPasswordPage,
  ResetPasswordPage,
} from '@/pages';
import { OnboardingPage, PreOnboardingPage } from '@/pages';
const DashboardHomePage = lazy(() => import('@/pages/dashboard/DashboardHomePage').then((m) => ({ default: m.DashboardHomePage })));
const StudySetsPage = lazy(() => import('@/pages/dashboard/StudySetsPage').then((m) => ({ default: m.StudySetsPage })));
const StudySetDetailPage = lazy(() => import('@/pages/dashboard/StudySetDetailPage').then((m) => ({ default: m.StudySetDetailPage })));
const CreateStudySetPage = lazy(() => import('@/pages/dashboard/CreateStudySetPage').then((m) => ({ default: m.CreateStudySetPage })));
const EditStudySetPage = lazy(() => import('@/pages/dashboard/EditStudySetPage').then((m) => ({ default: m.EditStudySetPage })));
const AddFlashcardPage = lazy(() => import('@/pages/dashboard/AddFlashcardPage').then((m) => ({ default: m.AddFlashcardPage })));
const EditFlashcardPage = lazy(() => import('@/pages/dashboard/EditFlashcardPage').then((m) => ({ default: m.EditFlashcardPage })));
const StudySessionPage = lazy(() => import('@/pages/dashboard/StudySessionPage').then((m) => ({ default: m.StudySessionPage })));
const QuizPage = lazy(() => import('@/pages/dashboard/QuizPage').then((m) => ({ default: m.QuizPage })));
const MatchGamePage = lazy(() => import('@/pages/dashboard/MatchGamePage').then((m) => ({ default: m.MatchGamePage })));
const AnalyticsPage = lazy(() => import('@/pages/dashboard/AnalyticsPage').then((m) => ({ default: m.AnalyticsPage })));
const LiveQuizPage = lazy(() => import('@/pages/dashboard/LiveQuizPage').then((m) => ({ default: m.LiveQuizPage })));
const NotificationsPage = lazy(() => import('@/pages/dashboard/NotificationsPage').then((m) => ({ default: m.NotificationsPage })));
const CreateNotePage = lazy(() => import('@/pages/dashboard/CreateNotePage').then((m) => ({ default: m.CreateNotePage })));
const NoteDetailPage = lazy(() => import('@/pages/dashboard/NoteDetailPage').then((m) => ({ default: m.NoteDetailPage })));
const EditNotePage = lazy(() => import('@/pages/dashboard/EditNotePage').then((m) => ({ default: m.EditNotePage })));
const GenerateNotePage = lazy(() => import('@/pages/dashboard/GenerateNotePage').then((m) => ({ default: m.GenerateNotePage })));
const ExamClonePage = lazy(() => import('@/pages/dashboard/ExamClonePage'));
const ExamDetailPage = lazy(() => import('@/pages/dashboard/ExamDetailPage'));
const PracticeExamPage = lazy(() => import('@/pages/dashboard/PracticeExamPage'));
const ReviewQueuePage = lazy(() => import('@/pages/dashboard/ReviewQueuePage'));
const LeaderboardPage = lazy(() => import('@/pages/dashboard/LeaderboardPage'));
const CollaborativeExamPage = lazy(() => import('@/pages/dashboard/CollaborativeExamPage'));
const BadgesPage = lazy(() => import('@/pages/dashboard/BadgesPage'));
const BookmarksPage = lazy(() => import('@/pages/dashboard/BookmarksPage'));
const ProblemInputPage = lazy(() => import('@/pages/dashboard/ProblemInputPage'));
const CameraScanPage = lazy(() => import('@/pages/dashboard/CameraScanPage'));
const SolvingProgressPage = lazy(() => import('@/pages/dashboard/SolvingProgressPage'));
const SolutionPage = lazy(() => import('@/pages/dashboard/SolutionPage'));
const ProblemHistoryPage = lazy(() => import('@/pages/dashboard/ProblemHistoryPage'));
const SimilarProblemsPage = lazy(() => import('@/pages/dashboard/SimilarProblemsPage'));
const StudyBuddyChatPage = lazy(() => import('@/pages/dashboard/StudyBuddyChatPage'));
const HintModePage = lazy(() => import('@/pages/dashboard/HintModePage'));
const PracticeQuizPage = lazy(() => import('@/pages/dashboard/PracticeQuizPage'));
const ConceptMapPage = lazy(() => import('@/pages/dashboard/ConceptMapPage'));
const FormulaCardsPage = lazy(() => import('@/pages/dashboard/FormulaCardsPage'));
const BatchSolverPage = lazy(() => import('@/pages/dashboard/BatchSolverPage'));
const SolverBookmarksPage = lazy(() => import('@/pages/dashboard/SolverBookmarksPage'));
const TeachBackPage = lazy(() => import('@/pages/dashboard/TeachBackPage'));
const TeachBackSessionPage = lazy(() => import('@/pages/dashboard/TeachBackSessionPage'));
const LearningPathsPage = lazy(() => import('@/pages/dashboard/LearningPathsPage'));
const LearningPathDetailPage = lazy(() => import('@/pages/dashboard/LearningPathDetailPage'));
const DeepResearchPage = lazy(() => import('@/pages/dashboard/DeepResearchPage'));
const ResearchProgressPage = lazy(() => import('@/pages/dashboard/ResearchProgressPage'));
const ResearchReportPage = lazy(() => import('@/pages/dashboard/ResearchReportPage'));
const ResearchHistoryPage = lazy(() => import('@/pages/dashboard/ResearchHistoryPage'));
const SettingsPage = lazy(() => import('@/pages/dashboard/SettingsPage'));
const ProfileEditPage = lazy(() => import('@/pages/dashboard/ProfileEditPage'));
const AccountSettingsPage = lazy(() => import('@/pages/dashboard/AccountSettingsPage'));
const NotificationSettingsPage = lazy(() => import('@/pages/dashboard/NotificationSettingsPage'));
const AppearanceSettingsPage = lazy(() => import('@/pages/dashboard/AppearanceSettingsPage'));
const ChatPage = lazy(() => import('@/pages/dashboard/ChatPage'));
const ChatHistoryPage = lazy(() => import('@/pages/dashboard/ChatHistoryPage'));
import { PublicLayout } from '@/layouts/PublicLayout';
import { Button } from '@/components/ui/button';
import { Home } from 'lucide-react';

// Sync <html> lang + dir with the active language (RTL for Persian).
function DirectionSync() {
  const { i18n } = useTranslation();
  useEffect(() => {
    const lang = (i18n.language || 'en').split('-')[0];
    const rtl = isRtlLanguage(i18n.language || 'en');
    document.documentElement.lang = lang;
    document.documentElement.dir = rtl ? 'rtl' : 'ltr';
  }, [i18n.language]);
  return null;
}

// Scroll to top on route change
function ScrollToTop() {
  const { pathname } = useLocation();

  useEffect(() => {
    window.scrollTo(0, 0);
  }, [pathname]);

  return null;
}


// 404 Page
function NotFoundPage() {
  const { t } = useTranslation();
  return (
    <PublicLayout>
      <div className="min-h-[70vh] flex items-center justify-center">
        <div className="text-center">
          <h1 className="text-8xl font-bold text-primary mb-4">404</h1>
          <h2 className="text-2xl font-semibold mb-2">{t('notFound.title')}</h2>
          <p className="text-muted-foreground mb-8 max-w-md">
            {t('notFound.description')}
          </p>
          <Button asChild>
            <Link to="/">
              <Home className="w-4 h-4 mr-2" />
              {t('notFound.backToHome')}
            </Link>
          </Button>
        </div>
      </div>
    </PublicLayout>
  );
}

// Protected route wrapper
function ProtectedRoute({ children, skipOnboarding }: { children: React.ReactNode; skipOnboarding?: boolean }) {
  const { isAuthenticated, isLoading, user } = useAuth();
  const location = useLocation();

  if (isLoading) {
    return <FullPageSpinner />;
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  // Redirect to onboarding if profile not completed (skip for the onboarding page itself)
  if (!skipOnboarding && user && user.profileCompleted === false && location.pathname !== '/onboarding') {
    return <Navigate to="/onboarding" replace />;
  }

  return <>{children}</>;
}

// Guest route wrapper (redirect if already logged in)
function GuestRoute({ children }: { children: React.ReactNode }) {
  const { isAuthenticated, isLoading } = useAuth();

  if (isLoading) {
    return <FullPageSpinner />;
  }

  if (isAuthenticated) {
    return <Navigate to="/dashboard" replace />;
  }

  return <>{children}</>;
}

function App() {
  const { isLoading } = useAuth();
  const location = useLocation();

  if (isLoading) {
    return <FullPageSpinner />;
  }

  return (
    <>
      <Toaster richColors position="top-right" closeButton />
      <DirectionSync />
      <GlobalErrorOverlay />
      <ScrollToTop />
      <Suspense fallback={<FullPageSpinner />}>
      <Routes location={location} key={location.pathname}>
        {/* Public marketing routes */}
      <Route path="/" element={<HomePage />} />
      <Route path="/about" element={<AboutPage />} />
      <Route path="/features" element={<FeaturesPage />} />
      <Route path="/contact" element={<ContactPage />} />
      <Route path="/privacy" element={<PrivacyPage />} />
      <Route path="/terms" element={<TermsPage />} />
      <Route path="/support" element={<SupportPage />} />
      <Route path="/faq" element={<FAQPage />} />
      <Route path="/cookies" element={<CookiesPage />} />
      <Route path="/data-deletion" element={<DataDeletionPage />} />
      <Route path="/sitemap" element={<SitemapPage />} />
      <Route path="/blog" element={<BlogPage />} />
      <Route path="/blog/:slug" element={<BlogPostPage />} />

      {/* Pre-login onboarding (feature slideshow, no auth needed) */}
      <Route path="/welcome" element={<PreOnboardingPage />} />

      {/* Auth routes (guest only) */}
      <Route
        path="/login"
        element={
          <GuestRoute>
            <LoginPage />
          </GuestRoute>
        }
      />
      <Route
        path="/register"
        element={
          <GuestRoute>
            <RegisterPage />
          </GuestRoute>
        }
      />
      <Route
        path="/forgot-password"
        element={
          <GuestRoute>
            <ForgotPasswordPage />
          </GuestRoute>
        }
      />
      <Route
        path="/reset-password" element={<ResetPasswordPage />} />
      <Route path="/verify-email" element={<ResetPasswordPage verify />} />

      {/* Onboarding */}
      <Route
        path="/onboarding"
        element={
          <ProtectedRoute skipOnboarding>
            <OnboardingPage />
          </ProtectedRoute>
        }
      />

      {/* Protected dashboard routes */}
      <Route
        path="/dashboard"
        element={
          <ProtectedRoute>
            <DashboardHomePage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/study-sets"
        element={
          <ProtectedRoute>
            <StudySetsPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/study-sets/create"
        element={
          <ProtectedRoute>
            <CreateStudySetPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/study-sets/:id"
        element={
          <ProtectedRoute>
            <StudySetDetailPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/study-sets/:id/edit"
        element={
          <ProtectedRoute>
            <EditStudySetPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/study-sets/:id/study"
        element={
          <ProtectedRoute>
            <StudySessionPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/study-sets/:id/quiz"
        element={
          <ProtectedRoute>
            <QuizPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/study-sets/:id/match"
        element={
          <ProtectedRoute>
            <MatchGamePage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/analytics"
        element={
          <ProtectedRoute>
            <AnalyticsPage />
          </ProtectedRoute>
        }
      />
      {/* AI Chat Routes */}
      <Route
        path="/dashboard/chat"
        element={
          <ProtectedRoute>
            <ChatPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/chat/history"
        element={
          <ProtectedRoute>
            <ChatHistoryPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/live-quiz"
        element={
          <ProtectedRoute>
            <LiveQuizPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/live-quiz/:code"
        element={
          <ProtectedRoute>
            <LiveQuizPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/study-sets/:id/live-quiz"
        element={
          <ProtectedRoute>
            <LiveQuizPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/study-sets/:id/flashcards/add"
        element={
          <ProtectedRoute>
            <AddFlashcardPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/study-sets/:id/flashcards/:flashcardId/edit"
        element={
          <ProtectedRoute>
            <EditFlashcardPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/study-sets/:id/notes/create"
        element={
          <ProtectedRoute>
            <CreateNotePage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/study-sets/:id/notes/generate"
        element={
          <ProtectedRoute>
            <GenerateNotePage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/study-sets/:id/notes/:noteId"
        element={
          <ProtectedRoute>
            <NoteDetailPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/study-sets/:id/notes/:noteId/edit"
        element={
          <ProtectedRoute>
            <EditNotePage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/notifications"
        element={
          <ProtectedRoute>
            <NotificationsPage />
          </ProtectedRoute>
        }
      />
      {/* Exam Clone Routes */}
      <Route
        path="/dashboard/exam-clone"
        element={
          <ProtectedRoute>
            <ExamClonePage />
          </ProtectedRoute>
        }
      />
      <Route path="/dashboard/exam-clone/leaderboard" element={<ProtectedRoute><LeaderboardPage /></ProtectedRoute>} />
      <Route path="/dashboard/exam-clone/join" element={<ProtectedRoute><CollaborativeExamPage /></ProtectedRoute>} />
      {/* Static routes BEFORE dynamic :id routes */}
      <Route
        path="/dashboard/exam-clone/review-queue"
        element={
          <ProtectedRoute>
            <ReviewQueuePage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/exam-clone/badges"
        element={
          <ProtectedRoute>
            <BadgesPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/exam-clone/bookmarks"
        element={
          <ProtectedRoute>
            <BookmarksPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/exam-clone/:id"
        element={
          <ProtectedRoute>
            <ExamDetailPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/exam-clone/:id/practice"
        element={
          <ProtectedRoute>
            <PracticeExamPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/exam-clone/:id/live"
        element={
          <ProtectedRoute>
            <CollaborativeExamPage />
          </ProtectedRoute>
        }
      />
      {/* Problem Solver Routes */}
      <Route
        path="/dashboard/problem-solver"
        element={
          <ProtectedRoute>
            <ProblemInputPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/problem-solver/camera"
        element={
          <ProtectedRoute>
            <CameraScanPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/problem-solver/history"
        element={
          <ProtectedRoute>
            <ProblemHistoryPage />
          </ProtectedRoute>
        }
      />
      {/* Static problem-solver routes BEFORE dynamic :id routes */}
      <Route
        path="/dashboard/problem-solver/batch"
        element={
          <ProtectedRoute>
            <BatchSolverPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/problem-solver/bookmarks"
        element={
          <ProtectedRoute>
            <SolverBookmarksPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/problem-solver/solve/:id"
        element={
          <ProtectedRoute>
            <SolvingProgressPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/problem-solver/solution/:id"
        element={
          <ProtectedRoute>
            <SolutionPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/problem-solver/similar/:id"
        element={
          <ProtectedRoute>
            <SimilarProblemsPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/problem-solver/chat/:id"
        element={
          <ProtectedRoute>
            <StudyBuddyChatPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/problem-solver/hint/:id"
        element={
          <ProtectedRoute>
            <HintModePage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/problem-solver/quiz/:id"
        element={
          <ProtectedRoute>
            <PracticeQuizPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/problem-solver/concept-map/:id"
        element={
          <ProtectedRoute>
            <ConceptMapPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/problem-solver/formula-cards/:id"
        element={
          <ProtectedRoute>
            <FormulaCardsPage />
          </ProtectedRoute>
        }
      />
      {/* Teach Back Routes */}
      <Route
        path="/dashboard/teach-back"
        element={
          <ProtectedRoute>
            <TeachBackPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/teach-back/:id"
        element={
          <ProtectedRoute>
            <TeachBackSessionPage />
          </ProtectedRoute>
        }
      />
      {/* Learning Paths */}
      <Route
        path="/dashboard/learning-paths"
        element={
          <ProtectedRoute>
            <LearningPathsPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/learning-paths/:id"
        element={
          <ProtectedRoute>
            <LearningPathDetailPage />
          </ProtectedRoute>
        }
      />
      {/* Deep Research Routes */}
      <Route
        path="/dashboard/research"
        element={
          <ProtectedRoute>
            <DeepResearchPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/research/history"
        element={
          <ProtectedRoute>
            <ResearchHistoryPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/research/progress/:id"
        element={
          <ProtectedRoute>
            <ResearchProgressPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/research/report/:id"
        element={
          <ProtectedRoute>
            <ResearchReportPage />
          </ProtectedRoute>
        }
      />
      {/* Settings Routes */}
      <Route
        path="/dashboard/settings"
        element={
          <ProtectedRoute>
            <SettingsPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/settings/profile"
        element={
          <ProtectedRoute>
            <ProfileEditPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/settings/account"
        element={
          <ProtectedRoute>
            <AccountSettingsPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/settings/notifications"
        element={
          <ProtectedRoute>
            <NotificationSettingsPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/dashboard/settings/appearance"
        element={
          <ProtectedRoute>
            <AppearanceSettingsPage />
          </ProtectedRoute>
        }
      />
        {/* 404 */}
        <Route path="*" element={<NotFoundPage />} />
      </Routes>
      </Suspense>
    </>
  );
}

export default App;
