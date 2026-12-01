import { Link } from 'react-router-dom'
import { PageHeader } from '../components/PageHeader.jsx'
import { Button } from '../components/ui/button.jsx'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '../components/ui/card.jsx'

export default function NotFoundPage() {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Page not found"
        description="The page you are looking for does not exist."
      />
      <Card>
        <CardHeader>
          <CardTitle>404</CardTitle>
          <CardDescription>Return to the workspace overview to continue.</CardDescription>
        </CardHeader>
        <CardContent>
          <Button asChild>
            <Link to="/overview">Go to overview</Link>
          </Button>
        </CardContent>
      </Card>
    </div>
  )
}
