import { X } from 'lucide-react'
import { useEffect, type FormEvent, type ReactNode } from 'react'

export function PageTitle({
  title,
  description,
  action,
}: {
  title: string
  description: string
  action?: ReactNode
}) {
  return (
    <div className="mb-7 flex flex-wrap items-end justify-between gap-4">
      <div>
        <p className="eyebrow">PEOPLE OPERATIONS</p>
        <h1 className="mt-1 text-2xl font-semibold tracking-tight text-slate-950">{title}</h1>
        <p className="mt-1 text-sm text-slate-500">{description}</p>
      </div>
      {action}
    </div>
  )
}

export function Panel({ children, className = '' }: { children: ReactNode; className?: string }) {
  return <section className={`panel ${className}`}>{children}</section>
}

export function Modal({
  title,
  onClose,
  children,
}: {
  title: string
  onClose: () => void
  children: ReactNode
}) {
  useEffect(() => {
    const closeOnEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') onClose()
    }
    window.addEventListener('keydown', closeOnEscape)
    return () => window.removeEventListener('keydown', closeOnEscape)
  }, [onClose])

  return (
    <div className="modal-backdrop" onMouseDown={(event) => event.target === event.currentTarget && onClose()}>
      <section className="modal-card" role="dialog" aria-modal="true" aria-labelledby="modal-title">
        <div className="flex items-center justify-between border-b border-slate-100 px-6 py-5">
          <h2 id="modal-title" className="text-lg font-semibold text-slate-950">{title}</h2>
          <button className="icon-button" aria-label="Close dialog" onClick={onClose}><X size={18} /></button>
        </div>
        <div className="p-6">{children}</div>
      </section>
    </div>
  )
}

export function Form({
  onSubmit,
  children,
  className = '',
}: {
  onSubmit: (event: FormEvent<HTMLFormElement>) => void
  children: ReactNode
  className?: string
}) {
  return <form className={`space-y-4 ${className}`} onSubmit={onSubmit}>{children}</form>
}

export function Field({
  label,
  children,
}: {
  label: string
  children: ReactNode
}) {
  return (
    <label className="block space-y-1.5">
      <span className="text-xs font-semibold text-slate-600">{label}</span>
      {children}
    </label>
  )
}

export function Loading({ label = 'Loading data' }: { label?: string }) {
  return <div className="px-5 py-10 text-center text-sm text-slate-500">{label}…</div>
}

export function QueryError({ message }: { message: string }) {
  return <div className="rounded-xl border border-rose-100 bg-rose-50 px-4 py-3 text-sm text-rose-700">{message}</div>
}

export function Empty({ children }: { children: ReactNode }) {
  return <div className="px-5 py-12 text-center text-sm text-slate-400">{children}</div>
}

export function Status({ value }: { value?: string | null }) {
  const tone = value?.toLowerCase()
  const color =
    tone === 'holiday' || tone === 'onboarding_pending'
      ? tone === 'holiday' ? 'holiday' : 'onboarding'
      : tone === 'approved' || tone === 'active' || tone === 'present' || tone === 'completed'
      ? 'green'
      : tone === 'pending' || tone === 'late' || tone === 'in progress' || tone === 'submitted for review'
        ? 'amber'
        : tone === 'rejected' || tone === 'inactive' || tone === 'absent'
          ? 'red'
          : 'slate'
  const label = tone === 'onboarding_pending' ? 'Onboarding pending' : value || '—'
  return <span className={`status status-${color}`}>{label}</span>
}

export function SubmitButton({ children, pending = false }: { children: ReactNode; pending?: boolean }) {
  return (
    <button className="button-primary w-full" type="submit" disabled={pending}>
      {pending ? 'Saving…' : children}
    </button>
  )
}

export function ErrorText({ message }: { message: string }) {
  return <p role="alert" className="text-sm text-rose-600">{message}</p>
}

