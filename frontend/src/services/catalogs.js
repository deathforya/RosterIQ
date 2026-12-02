import {brandService,employeeService,podService,processService,holidayService,leaveService,assignmentService} from './domainServices'
export const services={employees:employeeService,brands:brandService,pods:podService,processes:processService,holidays:holidayService,leaves:leaveService,assignments:assignmentService}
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
export const nameOf=r=>r.name||[r.firstName,r.lastName].filter(Boolean).join(' ')||r.employeeName||r.id
export const statusField=['status','Status',['ACTIVE','INACTIVE']]
export const schemas={
 employees:{singular:'employee',description:'Manage employee profiles, pod membership and employment status.',fields:[['employeeCode','Employee code'],['firstName','First name'],['lastName','Last name'],['email','Work email','email'],['phone','Phone','tel',true],['podId','Pod','pods'],['joiningDate','Joining date','date'],['relievingDate','Relieving date','date',true],statusField],columns:[['employeeCode','Code'],['email','Work email'],['podName','Pod'],['status','Status']]},
 brands:{singular:'brand',description:'Manage the client brands covered by your workforce.',fields:[['name','Brand name'],['industry','Industry','text',true],['description','Description','textarea',true],statusField],columns:[['industry','Industry'],['description','Description'],['status','Status']]},
 processes:{singular:'process',description:'Manage the operational processes used in assignments and rosters.',fields:[['name','Process name'],['code','Process code'],['description','Description','textarea',true],statusField],columns:[['code','Code'],['description','Description'],['status','Status']]},
 pods:{singular:'pod',description:'Organize teams and assign the employee who leads each pod.',fields:[['name','Pod name'],['description','Description','textarea',true],['leadEmployeeId','Pod lead','employees',true]],columns:[['leadName','Pod lead'],['description','Description']]},
 holidays:{singular:'holiday',description:'Manage regional and company-wide public holidays.',fields:[['name','Holiday name'],['date','Holiday date','date'],['region','Region','text',true],['description','Description','textarea',true]],columns:[['date','Date'],['region','Region'],['description','Description']]},
 leaves:{singular:'leave request',fields:[['employeeId','Employee','employees'],['leaveType','Leave type',['PLANNED_LEAVE','SICK_LEAVE','COMP_OFF']],['startDate','Start date','date'],['endDate','End date','date'],['reason','Reason','textarea',true]]},
 assignments:{singular:'assignment',description:'Allocate employees to brands and operational processes over effective date ranges.',noSearch:true,sort:'effectiveFrom,desc',fields:[['employeeId','Employee','employees'],['brandId','Brand','brands'],['operationalProcessId','Process','processes'],['effectiveFrom','Effective from','date'],['effectiveTo','Effective to','date',true],['allocationPercentage','Allocation %','number'],['primaryAssignment','Primary assignment',['true','false']],statusField],columns:[['brandName','Brand'],['operationalProcessName','Process'],['effectiveFrom','Effective from'],['allocationPercentage','Allocation %'],['status','Status']]}
}
