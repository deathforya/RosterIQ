import { Card, CardContent, CardDescription, CardHeader, CardTitle } from './ui/card.jsx'

export function ModulePlaceholder({ icon: Icon, title, description }) {
  return (
    <Card>
      <CardHeader>
        <div className="mb-2 flex h-10 w-10 items-center justify-center rounded-lg bg-slate-100 text-slate-600">
          <Icon className="h-5 w-5" aria-hidden="true" />
        </div>
        <CardTitle>{title}</CardTitle>
        <CardDescription>{description}</CardDescription>
      </CardHeader>
      <CardContent>
        <p className="rounded-lg border border-dashed border-slate-200 bg-slate-50 px-4 py-8 text-center text-sm text-slate-500">
          Module implementation is planned for Phase 1.
        </p>
      </CardContent>
    </Card>
  )
}
