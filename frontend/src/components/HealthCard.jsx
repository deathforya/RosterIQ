import { AlertCircle, CheckCircle2, Loader2 } from 'lucide-react'
import { useHealth } from '../hooks/useHealth.js'
import { Badge } from './ui/badge.jsx'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from './ui/card.jsx'

export function HealthCard() {
  const { data, isPending, isError } = useHealth()

  return (
    <Card>
      <CardHeader>
        <div className="flex items-center justify-between gap-3">
          <CardTitle>Backend service</CardTitle>
          {isPending ? (
            <Badge>Checking</Badge>
          ) : isError ? (
            <Badge variant="error">Offline</Badge>
          ) : (
            <Badge variant="success">Operational</Badge>
          )}
        </div>
        <CardDescription>GET /api/health</CardDescription>
      </CardHeader>
      <CardContent>
        <div className="flex items-center gap-3 rounded-lg border border-slate-200 bg-slate-50 px-4 py-3">
          <span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-white text-slate-600 shadow-sm">
            {isPending ? (
              <Loader2 className="h-4 w-4 animate-spin" aria-hidden="true" />
            ) : isError ? (
              <AlertCircle className="h-4 w-4 text-red-600" aria-hidden="true" />
            ) : (
              <CheckCircle2
                className="h-4 w-4 text-emerald-600"
                aria-hidden="true"
              />
            )}
          </span>
          <div className="min-w-0">
            <p className="truncate text-sm font-medium text-slate-900">
              {isPending
                ? 'Checking connection'
                : isError
                  ? 'Unable to reach the API'
                  : `${data.application} is ${data.status.toLowerCase()}`}
            </p>
            <p className="mt-0.5 text-xs text-slate-500">
              {isPending
                ? 'Waiting for a health response'
                : isError
                  ? 'Start the backend on port 8080'
                  : 'Health check responded successfully'}
            </p>
          </div>
        </div>
      </CardContent>
    </Card>
  )
}
