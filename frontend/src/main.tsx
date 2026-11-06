import { StrictMode, Suspense, useEffect } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { Toaster } from 'sonner';
import { QueryProvider } from '@/providers/QueryProvider';
import { AuthProvider } from '@/contexts/AuthContext';
import App from './App';
import './lib/i18n';
import { isRtlLanguage } from '@/lib/i18n';
import './index.css';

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

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryProvider>
      <BrowserRouter>
        <AuthProvider>
          <Suspense fallback={null}>
            <DirectionSync />
            <App />
          </Suspense>
          <Toaster position="top-right" richColors />
        </AuthProvider>
      </BrowserRouter>
    </QueryProvider>
  </StrictMode>
);
