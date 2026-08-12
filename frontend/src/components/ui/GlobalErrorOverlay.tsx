import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { motion, AnimatePresence } from 'framer-motion';
import { AlertOctagon, RefreshCw, Home, X, ServerCrash, FileQuestion, ShieldAlert, WifiOff } from 'lucide-react';
import { Button } from '@/components/ui/button';

export interface HttpErrorInfo {
  statusCode: number | string;
  title?: string;
  message?: string;
}

export function triggerGlobalError(error: HttpErrorInfo) {
  window.dispatchEvent(new CustomEvent('global-http-error', { detail: error }));
}

export function clearGlobalError() {
  window.dispatchEvent(new CustomEvent('clear-global-http-error'));
}

export function GlobalErrorOverlay() {
  const [errorInfo, setErrorInfo] = useState<HttpErrorInfo | null>(null);
  const navigate = useNavigate();

  useEffect(() => {
    const handleHttpError = (e: Event) => {
      const detail = (e as CustomEvent<HttpErrorInfo>).detail;
      if (detail) {
        setErrorInfo(detail);
      }
    };

    const handleClearError = () => {
      setErrorInfo(null);
    };

    window.addEventListener('global-http-error', handleHttpError);
    window.addEventListener('clear-global-http-error', handleClearError);

    return () => {
      window.removeEventListener('global-http-error', handleHttpError);
      window.removeEventListener('clear-global-http-error', handleClearError);
    };
  }, []);

  if (!errorInfo) return null;

  const code = String(errorInfo.statusCode || '500');

  const getErrorContent = () => {
    switch (code) {
      case '404':
        return {
          icon: <FileQuestion className="w-16 h-16 text-amber-500 animate-bounce" />,
          title: errorInfo.title || '404 - Resource Not Found',
          description: errorInfo.message || 'The page or resource you were looking for could not be located on the server.',
          badgeColor: 'bg-amber-500/10 text-amber-500 border-amber-500/20',
        };
      case '401':
      case '403':
        return {
          icon: <ShieldAlert className="w-16 h-16 text-red-500 animate-pulse" />,
          title: errorInfo.title || `${code} - Access Denied`,
          description: errorInfo.message || 'You do not have permission to access this resource or your session expired.',
          badgeColor: 'bg-red-500/10 text-red-500 border-red-500/20',
        };
      case '503':
      case '502':
      case '504':
        return {
          icon: <WifiOff className="w-16 h-16 text-orange-500" />,
          title: errorInfo.title || `${code} - Service Unavailable`,
          description: errorInfo.message || 'The server is currently undergoing maintenance or unable to handle the request.',
          badgeColor: 'bg-orange-500/10 text-orange-500 border-orange-500/20',
        };
      case '500':
      default:
        return {
          icon: <ServerCrash className="w-16 h-16 text-rose-500" />,
          title: errorInfo.title || `${code} - Internal Server Error`,
          description: errorInfo.message || 'An unexpected error occurred on the server while processing your request.',
          badgeColor: 'bg-rose-500/10 text-rose-500 border-rose-500/20',
        };
    }
  };

  const content = getErrorContent();

  const handleRetry = () => {
    setErrorInfo(null);
    window.location.reload();
  };

  const handleGoHome = () => {
    setErrorInfo(null);
    navigate('/');
  };

  return (
    <AnimatePresence>
      <motion.div
        initial={{ opacity: 0 }}
        animate={{ opacity: 1 }}
        exit={{ opacity: 0 }}
        className="fixed inset-0 z-[9999] flex items-center justify-center p-4 bg-gray-950/85 backdrop-blur-xl overflow-y-auto"
      >
        <motion.div
          initial={{ scale: 0.9, opacity: 0, y: 20 }}
          animate={{ scale: 1, opacity: 1, y: 0 }}
          exit={{ scale: 0.9, opacity: 0, y: 20 }}
          transition={{ type: 'spring', damping: 25, stiffness: 300 }}
          className="relative w-full max-w-lg p-8 rounded-3xl bg-gray-900/90 border border-gray-800 shadow-2xl text-center overflow-hidden"
        >
          {/* Background Glow */}
          <div className="absolute -top-24 -left-24 w-48 h-48 bg-rose-500/20 rounded-full blur-3xl" />
          <div className="absolute -bottom-24 -right-24 w-48 h-48 bg-amber-500/20 rounded-full blur-3xl" />

          {/* Close button */}
          <button
            onClick={() => setErrorInfo(null)}
            className="absolute top-4 right-4 p-2 rounded-full text-gray-400 hover:text-white hover:bg-gray-800 transition-colors"
            aria-label="Dismiss error"
          >
            <X className="w-5 h-5" />
          </button>

          {/* Icon */}
          <div className="flex justify-center mb-6">{content.icon}</div>

          {/* Error Code Badge */}
          <div className="inline-flex items-center gap-1.5 px-3 py-1 mb-4 text-xs font-semibold uppercase tracking-wider rounded-full border border-gray-700 bg-gray-800/80 text-gray-300">
            <AlertOctagon className="w-3.5 h-3.5" />
            HTTP ERROR {code}
          </div>

          {/* Title & Message */}
          <h2 className="text-2xl font-bold text-white mb-3 tracking-tight">
            {content.title}
          </h2>
          <p className="text-sm text-gray-400 mb-8 leading-relaxed max-w-md mx-auto">
            {content.description}
          </p>

          {/* Action buttons */}
          <div className="flex flex-col sm:flex-row items-center justify-center gap-3">
            <Button
              onClick={handleRetry}
              className="w-full sm:w-auto bg-gradient-to-r from-amber-500 to-orange-600 hover:from-amber-600 hover:to-orange-700 text-white font-medium px-6 py-2.5 rounded-xl shadow-lg shadow-amber-500/20 transition-all"
            >
              <RefreshCw className="w-4 h-4 mr-2" />
              Retry Request
            </Button>
            <Button
              variant="outline"
              onClick={handleGoHome}
              className="w-full sm:w-auto border-gray-700 bg-gray-800/50 hover:bg-gray-800 text-gray-200 hover:text-white px-6 py-2.5 rounded-xl transition-all"
            >
              <Home className="w-4 h-4 mr-2" />
              Go to Home
            </Button>
          </div>
        </motion.div>
      </motion.div>
    </AnimatePresence>
  );
}
