import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Navigate } from 'react-router-dom'
import Directory from '../components/Directory.jsx'
import { Empty, Field, Result, Select } from '../components/Workspace.jsx'
import { useAuth } from '../hooks/useAuth.js'
import { allPages, nameOf, schemas } from '../services/catalogs.js'
import { brandRuleService, employeeService } from '../services/domainServices.js'

const sections = ['brandRules', 'coverageRequirements', 'weeklyOffs', 'availability']

export default function SchedulingRulesPage() {
  const { user } = useAuth()
  const [section, setSection] = useState('brandRules')
  const [employeeId, setEmployeeId] = useState('')
  const [ruleId, setRuleId] = useState('')
  const canManage = ['ADMIN', 'OPERATIONS_MANAGER'].includes(user?.role)
  const byEmployee = section === 'weeklyOffs' || section === 'availability'
  const byRule = section === 'coverageRequirements'

  const employees = useQuery({
    queryKey: ['employees', 'scheduling-options'],
    queryFn: () => allPages(employeeService.list),
    enabled: canManage && byEmployee,
  })
  const rules = useQuery({
    queryKey: ['brandRules', 'scheduling-options'],
    queryFn: () => allPages(brandRuleService.list),
    enabled: canManage && byRule,
  })

  if (!canManage) return <Navigate to="/overview" replace />

  return (
    <>
      <nav className="tabs" aria-label="Scheduling settings">
        {sections.map((kind) => (
          <button key={kind} type="button" className={section === kind ? 'active' : ''}
            aria-pressed={section === kind} onClick={() => setSection(kind)}>
            {schemas[kind].title}
          </button>
        ))}
      </nav>
      {byEmployee && (
        <section className="panel">
          <Result query={employees}>
            <Field title="Employee">
              <Select value={employeeId} onChange={(event) => setEmployeeId(event.target.value)}>
                <option value="">Choose an employee</option>
                {(employees.data || []).map((employee) => (
                  <option value={employee.id} key={employee.id}>{nameOf(employee)}</option>
                ))}
              </Select>
            </Field>
          </Result>
        </section>
      )}
      {byRule && (
        <section className="panel">
          <Result query={rules}>
            <Field title="Operating rule">
              <Select value={ruleId} onChange={(event) => setRuleId(event.target.value)}>
                <option value="">Choose a brand and process rule</option>
                {(rules.data || []).map((rule) => (
                  <option value={rule.id} key={rule.id}>{nameOf(rule)} · {rule.effectiveFrom}</option>
                ))}
              </Select>
            </Field>
          </Result>
        </section>
      )}
      {(!byEmployee || employeeId) && (!byRule || ruleId) ? (
        <Directory key={`${section}-${byEmployee ? employeeId : ruleId}`} kind={section}
          listFilters={byEmployee ? { employeeId } : byRule ? { ruleId } : {}}
          defaults={{
            active: true,
            preferred: false,
            status: 'UNAVAILABLE',
            employeeId: employeeId || undefined,
            brandProcessRuleId: ruleId || undefined,
          }}
        />
      ) : (
        <Empty title={byEmployee ? 'Choose an employee to manage their schedule' : 'Choose a rule to set staffing by day'} />
      )}
    </>
  )
}
