import React from 'react';

interface ErrorBoundaryState {
  hasError: boolean;
}

export class ErrorBoundary extends React.Component<
  { children: React.ReactNode },
  ErrorBoundaryState
> {
  state: ErrorBoundaryState = { hasError: false };

  static getDerivedStateFromError(): ErrorBoundaryState {
    return { hasError: true };
  }

  componentDidCatch(error: Error): void {
    console.error('App ErrorBoundary caught:', error.message);
  }

  render(): React.ReactNode {
    if (this.state.hasError) {
      return (
        <div className="min-h-screen flex items-center justify-center bg-[#F7F8FA] dark:bg-[#0B0D11] p-6">
          <div className="max-w-sm w-full rounded-3xl bg-white dark:bg-[#14171F] border border-[#EEEEF2] dark:border-zinc-800 p-6 text-center space-y-4">
            <h1 className="text-base font-extrabold text-[#22242B] dark:text-zinc-100">
              خطای غیرمنتظره‌ای رخ داد
            </h1>
            <p className="text-xs text-[#9297A3] leading-relaxed">
              برای ادامه استفاده از رادیوسالی صفحه را دوباره بارگذاری کنید.
            </p>
            <button
              type="button"
              onClick={() => window.location.reload()}
              className="min-h-[42px] px-6 rounded-full bg-[#39C9AD] hover:bg-[#54D5BD] text-white text-xs font-bold transition-colors cursor-pointer"
            >
              بارگذاری مجدد
            </button>
          </div>
        </div>
      );
    }
    return this.props.children;
  }
}
