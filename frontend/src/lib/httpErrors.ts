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
