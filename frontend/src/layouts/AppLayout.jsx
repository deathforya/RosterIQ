import { Outlet,useLocation } from 'react-router-dom'
import { useEffect } from 'react'
import Sidebar from '../components/layout/Sidebar'
import Topbar from '../components/layout/Topbar'
import { useSidebar } from '../hooks/useSidebar'
import { navigation } from '../utils/navigation'
export default function AppLayout(){
 const {isOpen,close}=useSidebar(),{pathname}=useLocation()
 const title=navigation.find(n=>n.path===pathname)?.label||'Page not found'
 useEffect(()=>{document.title=title+' · RosterIQ'},[title])
 useEffect(()=>{if(!isOpen)return;const opener=document.activeElement;const first=document.querySelector('#sidebar button');first?.focus();function key(e){if(e.key==='Escape')close();if(e.key==='Tab'){const links=document.querySelectorAll('#sidebar button,#sidebar a');const last=links[links.length-1];if(e.shiftKey&&document.activeElement===first){e.preventDefault();last.focus()}else if(!e.shiftKey&&document.activeElement===last){e.preventDefault();first.focus()}}}window.addEventListener('keydown',key);return()=>{window.removeEventListener('keydown',key);opener?.focus()}},[isOpen,close])
 return <div className="shell"><a href="#main" className="skip">Skip to content</a><Sidebar/>{isOpen&&<button tabIndex={-1} className="scrim" aria-label="Close navigation" onClick={close}/>}<div className="work"><Topbar title={title}/><main id="main" tabIndex={-1}><Outlet/></main></div></div>
}
