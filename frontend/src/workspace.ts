export interface PathSummary {
  id: string
  topic: string
  goal: string
  moduleCount: number
  knowledgePointCount: number
  masteredCount: number
  dueReviewCount: number
}

export interface Library { id: string; name: string; documentCount: number }
export interface DocumentView { id: string; filename: string; fileType: string; createdAt: string }
export interface Review { knowledgePointId: string; title: string; moduleTitle: string; reviewDueAt: string }

declare global {
  interface Window {
    studyPath: {
      connect(callbacks: { back(): void; review(id: string): void; refresh(): Promise<void> }): void
      openPath(id: string, points: string[], review: boolean): Promise<void>
      leavePath(): void
      openSettings(): void
      api<T>(url: string, options?: RequestInit): Promise<T>
      toast(message: string): void
      showSpinner(message: string): void
      hideSpinner(): void
    }
  }
}
export const { api, toast, showSpinner, hideSpinner, openSettings } = window.studyPath
export const colors = ['#c44e2b', '#41669b', '#39725c', '#86669d', '#aa7132']

export function message(error: unknown) {
  return error instanceof Error ? error.message : String(error)
}

export function post<T>(url: string, data: unknown) {
  return api<T>(url, { method: 'POST', body: JSON.stringify(data) })
}
