import {
  assignmentService, availabilityService, brandRuleService, brandService, coverageRequirementService,
  employeeService, holidayService, leaveService, podService, processService, weeklyOffService,
} from './domainServices'
export const services = {
  employees: employeeService, brands: brandService, pods: podService, processes: processService,
  holidays: holidayService, leaves: leaveService, assignments: assignmentService, brandRules: brandRuleService,
  coverageRequirements: coverageRequirementService, weeklyOffs: weeklyOffService, availability: availabilityService,
}
export async function allPages(fetchPage, params = {}) {
  let page = 0
  let totalPages = 1
  const rows = []

  while (page < totalPages) {
    const data = await fetchPage({ ...params, page, size: 200, sort: 'id,asc' })
    rows.push(...(data.content || []))
    totalPages = data.totalPages || 0
    if (!data.content?.length) break
    page += 1
  }

  return rows
}
export const nameOf = (row) => row.name
  || [row.brandName, row.operationalProcessName].filter(Boolean).join(' / ')
  || [row.firstName, row.lastName].filter(Boolean).join(' ') || row.employeeName || row.id
export const statusField=['status','Status',['ACTIVE','INACTIVE']]
const weekdays = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY']
const effectiveDates = [
  ['effectiveFrom', 'Effective from', 'date'],
  ['effectiveTo', 'Effective to', 'date', true],
]
const activeField = ['active', 'Active', ['true', 'false']]
export const schemas={
 brandRules: {
   title: 'Operating rules', singular: 'operating rule', noSearch: true, sort: 'effectiveFrom,desc',
   fields: [
     ['brandId', 'Brand', 'brands'], ['operationalProcessId', 'Process', 'processes'],
     ['operatingDays', 'Operating days', { choices: weekdays }],
     ['holidayPolicy', 'Public holidays', ['WORK_ON_PUBLIC_HOLIDAYS', 'HOLIDAYS_OFF']],
     ['shiftStart', 'Shift start', 'time', true], ['shiftEnd', 'Shift end', 'time', true],
     ['defaultMinimumStaff', 'Minimum staff', 'number'], ...effectiveDates, activeField,
   ],
   columns: [['operatingDays', 'Operating days'], ['holidayPolicy', 'Public holidays'],
     ['defaultMinimumStaff', 'Minimum staff'], ['effectiveFrom', 'Effective from'], ['active', 'Active']],
 },
 coverageRequirements: {
   title: 'Staffing overrides', singular: 'staffing override', noSearch: true, sort: 'effectiveFrom,desc',
   rowName: (row) => row.dayOfWeek,
   fields: [['brandProcessRuleId', 'Operating rule', 'brandRules'], ['dayOfWeek', 'Day', weekdays],
     ['minimumStaff', 'Minimum staff', 'number'], ...effectiveDates],
   columns: [['minimumStaff', 'Minimum staff'], ['effectiveFrom', 'Effective from'], ['effectiveTo', 'Effective to']],
 },
 weeklyOffs: {
   title: 'Weekly offs', singular: 'weekly off', noSearch: true, sort: 'effectiveFrom,desc',
   rowName: (row) => row.dayOfWeek,
   fields: [['employeeId', 'Employee', 'employees'], ['dayOfWeek', 'Day', weekdays], ...effectiveDates, activeField,
     ['preferred', 'Preference only', ['false', 'true']]],
   columns: [['preferred', 'Preference only'], ['effectiveFrom', 'Effective from'], ['effectiveTo', 'Effective to'],
     ['active', 'Active']],
 },
 availability: {
   title: 'Availability', singular: 'availability override', noSearch: true, sort: 'date,desc',
   rowName: (row) => row.date,
   fields: [['employeeId', 'Employee', 'employees'], ['date', 'Date', 'date'],
     ['status', 'Availability', ['AVAILABLE', 'UNAVAILABLE']], ['reason', 'Reason', 'textarea', true]],
   columns: [['status', 'Availability'], ['reason', 'Reason']],
 },
 employees:{singular:'employee',description:'Manage employee profiles, pod membership and employment status.',fields:[['employeeCode','Employee code'],['firstName','First name'],['lastName','Last name'],['email','Work email','email'],['phone','Phone','tel',true],['podId','Pod','pods'],['joiningDate','Joining date','date'],['relievingDate','Relieving date','date',true],statusField],columns:[['employeeCode','Code'],['email','Work email'],['podName','Pod'],['status','Status']]},
 brands:{singular:'brand',description:'Manage the client brands covered by your workforce.',fields:[['name','Brand name'],['industry','Industry','text',true],['description','Description','textarea',true],statusField],columns:[['industry','Industry'],['description','Description'],['status','Status']]},
 processes:{singular:'process',description:'Manage the operational processes used in assignments and rosters.',fields:[['name','Process name'],['code','Process code'],['description','Description','textarea',true],statusField],columns:[['code','Code'],['description','Description'],['status','Status']]},
 pods:{singular:'pod',description:'Organize teams and assign the employee who leads each pod.',fields:[['name','Pod name'],['description','Description','textarea',true],['leadEmployeeId','Pod lead','employees',true]],columns:[['leadName','Pod lead'],['description','Description']]},
 holidays:{singular:'holiday',description:'Manage regional and company-wide public holidays.',fields:[['name','Holiday name'],['date','Holiday date','date'],['region','Region','text',true],['description','Description','textarea',true]],columns:[['date','Date'],['region','Region'],['description','Description']]},
 leaves:{singular:'leave request',fields:[['employeeId','Employee','employees'],['leaveType','Leave type',['PLANNED_LEAVE','SICK_LEAVE','COMP_OFF']],['startDate','Start date','date'],['endDate','End date','date'],['reason','Reason','textarea',true]]},
 assignments:{singular:'assignment',description:'Allocate employees to brands and operational processes over effective date ranges.',noSearch:true,sort:'effectiveFrom,desc',fields:[['employeeId','Employee','employees'],['brandId','Brand','brands'],['operationalProcessId','Process','processes'],['effectiveFrom','Effective from','date'],['effectiveTo','Effective to','date',true],['allocationPercentage','Allocation %','number'],['primaryAssignment','Primary assignment',['true','false']],statusField],columns:[['brandName','Brand'],['operationalProcessName','Process'],['effectiveFrom','Effective from'],['allocationPercentage','Allocation %'],['status','Status']]}
}
