import React from 'react';
import { useApp } from '../state/AppContext';
import { Icon } from './Icon';

export function ToastStack() {
  const { toasts, dismissToast } = useApp();
  if (toasts.length === 0) return null;

  return (
    <div
      aria-live="polite"
      className="fixed bottom-20 md:bottom-6 inset-x-0 z-50 pointer-events-none flex flex-col items-center gap-2 px-4 print-hidden"
    >
      {toasts.map((toast) => {
        const bgClass =
          toast.tone === 'success'
            ? 'bg-success text-on-success'
            : toast.tone === 'accent'
            ? 'bg-accent text-on-accent'
            : 'bg-light-inverse-surface dark:bg-dark-inverse-surface text-light-inverse-on-surface dark:text-dark-inverse-on-surface';
        return (
          <div
            key={toast.id}
            className={`pointer-events-auto max-w-md w-full rounded-xl px-4 py-3 shadow-lg flex items-center justify-between gap-3 animate-surface-enter ${bgClass}`}
          >
            <div className="flex items-center gap-2 min-w-0">
              <Icon
                name={toast.tone === 'success' ? 'check_circle' : 'info'}
                filled
                className="text-title-md shrink-0"
              />
              <span className="text-body-md font-medium truncate">{toast.message}</span>
            </div>
            <button
              type="button"
              aria-label="Dismiss notification"
              onClick={() => dismissToast(toast.id)}
              className="opacity-80 hover:opacity-100 shrink-0"
            >
              <Icon name="close" className="text-title-md" />
            </button>
          </div>
        );
      })}
    </div>
  );
}
