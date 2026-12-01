import { ModulePlaceholder } from '../components/ModulePlaceholder.jsx'
import { PageHeader } from '../components/PageHeader.jsx'

export default function PlaceholderPage({ title, description, icon }) {
  return (
    <div className="space-y-6">
      <PageHeader title={title} description={description} />
      <ModulePlaceholder icon={icon} title={title} description={description} />
    </div>
  )
}
