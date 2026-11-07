import { useEffect, useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import * as Dialog from '@radix-ui/react-dialog';
import * as DropdownMenu from '@radix-ui/react-dropdown-menu';
import { MotionConfig } from 'framer-motion';
import { useAuth } from '@/contexts/AuthContext';
import { Button } from '@/components/ui/button';
import { NotificationBell } from '@/components/NotificationBell';
import { LanguageSwitcher } from '@/components/LanguageSwitcher';
import { cn } from '@/lib/utils';
import {
  LayoutDashboard, Settings, LogOut, Menu, X, ChevronDown, Library,
  MessageSquare, Bell, BarChart3, FileText, Lightbulb, GraduationCap,
  Route, Search, Crown, CreditCard,
} from 'lucide-react';

interface DashboardLayoutProps {
  children: React.ReactNode;
}

const sidebarItems = [
  { labelKey: 'nav.dashboard', icon: LayoutDashboard, href: '/dashboard' },
  { labelKey: 'nav.studySets', icon: Library, href: '/dashboard/study-sets' },
  { labelKey: 'nav.aiChat', icon: MessageSquare, href: '/dashboard/chat' },
  { labelKey: 'nav.problemSolver', icon: Lightbulb, href: '/dashboard/problem-solver' },
  { labelKey: 'nav.examClone', icon: FileText, href: '/dashboard/exam-clone' },
  { labelKey: 'nav.teachBack', icon: GraduationCap, href: '/dashboard/teach-back' },
  { labelKey: 'nav.learningPaths', icon: Route, href: '/dashboard/learning-paths' },
  { labelKey: 'nav.deepResearch', icon: Search, href: '/dashboard/research' },
  { labelKey: 'nav.analytics', icon: BarChart3, href: '/dashboard/analytics' },
  { labelKey: 'nav.notifications', icon: Bell, href: '/dashboard/notifications' },
  { labelKey: 'nav.subscription', icon: Crown, href: '/dashboard/subscription' },
];

const focusClass = 'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background';
const navClass = ({ isActive }: { isActive: boolean }) => cn(
  'flex min-h-10 items-center gap-3 rounded-md px-3 py-2 text-sm font-medium transition-colors',
  focusClass,
  isActive
    ? 'bg-green-700/10 text-green-800 dark:text-green-400'
    : 'text-muted-foreground hover:bg-muted hover:text-foreground'
);
const menuItemClass = 'flex min-h-10 cursor-pointer items-center gap-2 rounded-md px-3 py-2 text-sm outline-none focus:bg-muted';

export function DashboardLayout({ children }: DashboardLayoutProps) {
  const { t, i18n } = useTranslation();
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  useEffect(() => {
    const desktop = window.matchMedia('(min-width: 1024px)');
    const closeOnDesktop = () => {
      if (desktop.matches) setSidebarOpen(false);
    };
    desktop.addEventListener('change', closeOnDesktop);
    return () => desktop.removeEventListener('change', closeOnDesktop);
  }, []);

  const handleLogout = async () => {
    await logout();
    navigate('/');
  };

  const sidebar = (
    <>
      <div className="flex h-16 shrink-0 items-center justify-between border-b border-border px-5">
        <Link to="/" className={`flex items-center gap-2 rounded-sm ${focusClass}`}>
          <img src="/logos/Learnyx-logo.png" alt="" className="h-8 w-8 object-contain" />
          <span className="text-lg font-semibold tracking-tight">Learnyx</span>
        </Link>
        <Dialog.Close asChild>
          <Button variant="ghost" size="icon" className="rounded-lg lg:hidden" aria-label={t('common.close')}>
            <X className="h-5 w-5" aria-hidden="true" />
          </Button>
        </Dialog.Close>
      </div>
      <div className="flex min-h-0 flex-1 flex-col overflow-y-auto">
        <nav aria-label={t('dashboard.navigation')} className="flex-1 space-y-1 p-3">
          {sidebarItems.map(({ labelKey, icon: Icon, href }) => (
            <NavLink key={href} to={href} end={href === '/dashboard'} onClick={() => setSidebarOpen(false)} className={navClass}>
              <Icon className="h-5 w-5 shrink-0" aria-hidden="true" />
              {t(labelKey)}
            </NavLink>
          ))}
        </nav>
        <div className="space-y-3 border-t border-border p-3">
          {user?.plan === 'free' && (
            <div className="px-3 py-2">
              <p className="text-sm font-medium">{t('common.upgradeToPro')}</p>
              <p className="mt-1 text-sm text-muted-foreground">{t('dashboard.upgradeBanner.unlockDescription')}</p>
              <Button variant="outline" size="sm" className="mt-3 rounded-lg" asChild>
                <Link to="/dashboard/subscription">{t('common.upgrade')}</Link>
              </Button>
            </div>
          )}
          <NavLink to="/dashboard/settings" onClick={() => setSidebarOpen(false)} className={navClass}>
            <Settings className="h-5 w-5 shrink-0" aria-hidden="true" />
            {t('common.settings')}
          </NavLink>
        </div>
      </div>
    </>
  );

  return (
    <MotionConfig reducedMotion="user">
      <Dialog.Root open={sidebarOpen} onOpenChange={setSidebarOpen}>
        <div className="min-h-screen bg-muted/30 text-foreground [&_a]:focus-visible:outline-none [&_a]:focus-visible:ring-2 [&_a]:focus-visible:ring-ring [&_a]:focus-visible:ring-inset [&_button]:focus-visible:outline-none [&_button]:focus-visible:ring-2 [&_button]:focus-visible:ring-ring [&_button]:focus-visible:ring-inset">
          <a href="#dashboard-content" className={`sr-only focus:not-sr-only focus:fixed focus:start-4 focus:top-4 focus:z-[60] focus:rounded-md focus:bg-card focus:p-3 ${focusClass}`}>
            {t('dashboard.skipToContent')}
          </a>
          <aside className="fixed inset-y-0 start-0 z-40 hidden w-64 flex-col border-e border-border bg-card lg:flex">
            {sidebar}
          </aside>
          <Dialog.Portal>
            <Dialog.Overlay className="fixed inset-0 z-40 bg-black/40 lg:hidden" />
            <Dialog.Content aria-describedby={undefined} dir={i18n.dir()} className="fixed inset-y-0 start-0 z-50 flex h-dvh w-64 max-w-[calc(100vw-3rem)] flex-col border-e border-border bg-card text-foreground outline-none lg:hidden">
              <Dialog.Title className="sr-only">{t('dashboard.navigation')}</Dialog.Title>
              {sidebar}
            </Dialog.Content>
          </Dialog.Portal>

          <div className="min-w-0 lg:ms-64">
            <header className="sticky top-0 z-30 h-16 border-b border-border bg-card">
              <div className="flex h-full items-center gap-1 px-4 sm:px-6">
                <Dialog.Trigger asChild>
                  <Button variant="ghost" size="icon" className="rounded-lg lg:hidden" aria-label={t('dashboard.openNavigation')}>
                    <Menu className="h-5 w-5" aria-hidden="true" />
                  </Button>
                </Dialog.Trigger>
                <div className="flex-1" />
                <LanguageSwitcher />
                <NotificationBell />
                <DropdownMenu.Root dir={i18n.dir()}>
                  <DropdownMenu.Trigger asChild>
                    <button className={`ms-1 flex min-h-10 items-center gap-2 rounded-lg p-2 transition-colors hover:bg-muted ${focusClass}`} aria-label={t('dashboard.userMenu.open')}>
                      {user?.avatarUrl ? (
                        <img src={user.avatarUrl} alt="" className="h-8 w-8 rounded-full object-cover" />
                      ) : (
                        <span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-muted text-sm font-medium">
                          {user?.name?.charAt(0).toUpperCase() || 'U'}
                        </span>
                      )}
                      <span className="hidden max-w-40 text-start sm:block">
                        <span className="block truncate text-sm font-medium">{user?.name || t('dashboard.userMenu.user')}</span>
                        <span className="block text-xs capitalize text-muted-foreground">{user?.plan} {t('common.plan')}</span>
                      </span>
                      <ChevronDown className="h-4 w-4 shrink-0 text-muted-foreground" aria-hidden="true" />
                    </button>
                  </DropdownMenu.Trigger>
                  <DropdownMenu.Portal>
                    <DropdownMenu.Content align="end" sideOffset={8} collisionPadding={16} className="z-50 w-56 max-w-[calc(100vw-2rem)] rounded-lg border border-border bg-card p-1 text-foreground shadow-sm">
                      <DropdownMenu.Item asChild className={menuItemClass}>
                        <Link to="/dashboard/subscription">
                          <CreditCard className="h-4 w-4" aria-hidden="true" />
                          {t('common.subscription')}
                          <span className="ms-auto text-xs capitalize text-muted-foreground">{user?.plan}</span>
                        </Link>
                      </DropdownMenu.Item>
                      <DropdownMenu.Item asChild className={menuItemClass}>
                        <Link to="/dashboard/settings">
                          <Settings className="h-4 w-4" aria-hidden="true" />
                          {t('common.settings')}
                        </Link>
                      </DropdownMenu.Item>
                      <DropdownMenu.Separator className="my-1 border-t border-border" />
                      <DropdownMenu.Item onSelect={handleLogout} className={`${menuItemClass} text-red-700 dark:text-red-400`}>
                        <LogOut className="h-4 w-4" aria-hidden="true" />
                        {t('common.logout')}
                      </DropdownMenu.Item>
                    </DropdownMenu.Content>
                  </DropdownMenu.Portal>
                </DropdownMenu.Root>
              </div>
            </header>
            <main id="dashboard-content" tabIndex={-1} className="min-w-0 p-4 outline-none sm:p-6 lg:p-8">{children}</main>
          </div>
        </div>
      </Dialog.Root>
    </MotionConfig>
  );
}
