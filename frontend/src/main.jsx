import React, {useState, useEffect, useRef} from 'react'
import {createRoot} from 'react-dom/client'
import {Zap,Search,PlugZap,MapPin,ArrowRight,ChevronDown,History,Compass,UserRound,
  X,LogOut,Check,Clock3,CircleAlert,ReceiptText,CalendarCheck,BatteryCharging} from 'lucide-react'
import '@fontsource-variable/manrope/index.css'
import Coast from './Coast'
import './styles.css'

const money=n=>'₺'+n.toFixed(2)
const date=s=>new Date(s).toLocaleString('en-GB',{day:'numeric',month:'short',hour:'2-digit',minute:'2-digit'})
const blank={stations:[],occupied:[],reservations:[],sessions:[],bills:[]}
const base='/api/'
async function api(path, user, method='GET', data){
  const headers={}
  if(user) headers.Authorization='Bearer '+user.token
  if(data) headers['Content-Type']='application/json'
  const response=await fetch(base+path,{method,headers,body:data?JSON.stringify(data):undefined})
  const json=await response.json().catch(()=>null)
  if(!response.ok){
    const err=new Error(json?.message || (response.status===401?'Please sign in again.':'Service unavailable. Please try again shortly.'))
    err.expired=response.status===401 && !!user
    throw err
  }
  return json
}

function Modal({close,children,title}){
  const node=useRef()
  useEffect(()=>{node.current.showModal()},[])
  return <dialog aria-label={title} ref={node} onCancel={close} onClick={e=>{if(e.target===node.current)close()}}>
    <section><button className="icon close" onClick={close} aria-label="Close"><X/></button>
      <h2>{title}</h2>{children}</section>
  </dialog>
}

function App(){
  const [user,setUser]=useState(()=>JSON.parse(sessionStorage.getItem('current')||'null'))
  const [view,setView]=useState('Explore')
  const [data,setData]=useState(blank)
  const [error,setError]=useState('')
  const [issue,setIssue]=useState('')
  const [modal,setModal]=useState('')
  const [point,setPoint]=useState(null)
  const [lock,setLock]=useState(false)
  const [loading,setLoading]=useState(true)
  const [refresh,setRefresh]=useState(0)
  const [q,setQ]=useState('')
  const [plug,setPlug]=useState('All connectors')
  const [available,setAvailable]=useState(false)
  const [tab,setTab]=useState('Reservations')
  const [now,setNow]=useState(Date.now())
  const active=data.reservations.filter(r=>['RESERVED','CHARGING'].includes(r.status))
  const ready=p=>p.online && !data.occupied.includes(p.id)
  const filtered=data.stations.filter(p=>(!available||ready(p))
    && (plug==='All connectors'||plug===p.connector)
    && [p.station,p.address,p.district,p.id].join(' ').toLowerCase().includes(q.trim().toLowerCase()))
  const reload=()=>setRefresh(n=>n+1)
  function signOut(){
    sessionStorage.removeItem('current'); setUser(null); setView('Explore'); setData(blank)
    setModal(''); setPoint(null); setLoading(true)
  }
  function open(type,p=null){
    setIssue(''); setModal(type); setPoint(p)
  }
  useEffect(()=>{
    let ended=false,timer
    async function load(){
      try{
        const paths=['stations','reservations/occupied',...(user?['reservations','sessions','bills']:[])]
        const values=await Promise.allSettled(paths.map(p=>api(p,user)))
        if(ended)return
        const expired=values.find(v=>v.reason?.expired)
        if(expired){ signOut(); open('Sign in'); setIssue('Your session expired. Please sign in again.'); return }
        const [stations,occupied,reservations,sessions,bills]=values.map(v=>v.value)
        if(!stations||!occupied)throw new Error('Station availability is temporarily unavailable.')
        setData({stations,occupied,reservations:reservations||[],sessions:sessions||[],bills:bills||[]})
        setError(values.some(v=>v.status==='rejected')?'Some activity is unavailable. Retrying automatically.':'')
      }catch(e){if(!ended){setError(e.message); setData(blank)}}
      finally{if(!ended){setLoading(false); timer=setTimeout(load,view==='Explore'?7500:2200)}}
    }
    load()
    return ()=>{ended=true;clearTimeout(timer)}
  },[user,view,refresh])
  useEffect(()=>{
    if(view!=='Activity')return
    const clock=setInterval(()=>setNow(Date.now()),1000)
    return ()=>clearInterval(clock)
  },[view])
  function activity(t){
    if(!user){open('Sign in');return}
    setTab(t); setView('Activity')
  }
  async function perform(fn){
    if(lock)return
    setIssue('');setLock(true)
    try{await fn();reload()}
    catch(e){
      if(e.expired){signOut();open('Sign in')}
      setIssue(e.message); reload()
    }finally{setLock(false)}
  }
  function authenticate(e){
    e.preventDefault()
    const form=Object.fromEntries(new FormData(e.currentTarget))
    perform(async()=>{
      const account=await api(modal==='Sign in'?'auth/login':'auth/register',null,'POST',form)
      sessionStorage.setItem('current',JSON.stringify(account)); setUser(account)
      setModal(point?'Reserve a point':'')
    })
  }
  function action(path,method,next,body){
    perform(async()=>{
      await api(path,user,method,body)
      setModal('');setPoint(null);activity(next)
    })
  }
  const notice=issue&&<p className="notice" role="alert">{issue}</p>
  return <>
    <header><div className="container bar">
      <button className="logo" onClick={()=>setView('Explore')}><i><Zap size={24} fill="currentColor"/></i>current</button>
      <nav>
        <button className={view==='Explore'?'selected':''} onClick={()=>setView('Explore')}><Compass/>Explore</button>
        <button className={view==='Activity'?'selected':''} onClick={()=>activity('Reservations')}><History/>My activity{active.length>0&&<b>{active.length}</b>}</button>
      </nav>
      {user?<div className="profile"><span title={user.email}>{user.email}</span><button className="icon" title="Sign out" aria-label="Sign out" onClick={signOut}><LogOut/></button></div>
        :<button className="dark small" onClick={()=>open('Sign in')}><UserRound/>Sign in</button>}
    </div></header>
    <main className="container">
      {error&&<div className="notice" role="alert"><CircleAlert/>{error}<button onClick={reload}>Retry</button></div>}
      {!modal&&notice}
      {view==='Explore'?<>
        <section className="hero">
          <Coast/>
          <div className="intro">
            <div className="eyebrow"><MapPin/>Istanbul, Türkiye</div>
            <h1>Find a charger</h1>
            <p>{loading?'Checking availability…':data.stations.length?data.stations.filter(ready).length+' of '+data.stations.length+' charging points available':'Waiting for the network'}</p>
          </div>
        </section>
        <div className="controls">
          <label className="search"><Search/><input type="search" aria-label="Search" placeholder="Search by station or district" value={q} onChange={e=>setQ(e.target.value)}/></label>
          <label className="select"><PlugZap/><select aria-label="Connector" value={plug} onChange={e=>setPlug(e.target.value)}>
            <option>All connectors</option><option>CCS2</option><option>Type 2</option></select><ChevronDown/></label>
          <button className="toggle" role="switch" aria-checked={available} onClick={()=>setAvailable(!available)}><i/>Available only</button>
        </div>
        <div className="heading"><h2>Charging points <span>{filtered.length}</span></h2><small>Prices in TRY / kWh</small></div>
        <div className="grid">
          {filtered.map(p=><article key={p.id}>
            <div className="row"><span className={'tag '+(ready(p)?'green':'')}><i/>{ready(p)?'Available':p.online?'Occupied':'Offline'}</span><small>Point #{p.id}</small></div>
            <h3>{p.station}</h3>
            <div className="address"><MapPin/>{p.address} · {p.district}</div>
            <div className="details"><span><PlugZap/>{p.connector}</span><span><Zap/>{p.kw} kW</span></div>
            <div className="row bottom"><div><strong>{money(p.rate)}</strong> <small>/ kWh</small></div>
              <button className="reserve" disabled={!ready(p)} onClick={()=>open(user?'Reserve a point':'Sign in',p)}>
                {ready(p)?<>Reserve <ArrowRight/></>:'Unavailable'}</button></div>
          </article>)}
        </div>
        {!filtered.length&&<div className="empty">{loading?'Loading charging points…':'No matching points.'}
          {!loading&&<button onClick={()=>{setQ('');setPlug('All connectors');setAvailable(false);reload()}}>Reset filters</button>}</div>}
      </>:<>
        <div className="activityTitle"><h1>My activity</h1><button className="dark" onClick={()=>setView('Explore')}>Find a charger <ArrowRight/></button></div>
        <div className="tabs">{['Reservations','Sessions','Bills'].map(t=><button key={t} className={tab===t?'selected':''} onClick={()=>{setIssue('');setTab(t)}}>{t}</button>)}</div>
        {tab==='Reservations'&&data.reservations.map(r=><div className="record" key={r.id}>
          <i><CalendarCheck/></i><div><h3>{r.station} · #{r.pointId}</h3><small>{date(r.createdAt)} · {r.kw} kW · {money(r.rate)} / kWh</small></div>
          <span className="tag">{r.status}</span>
          {r.status==='RESERVED'&&<div className="actions">
            <button disabled={lock} onClick={()=>action('reservations/'+r.id,'DELETE','Reservations')}>Cancel</button>
            <button disabled={lock} className="dark" onClick={()=>action('sessions/'+r.id+'/start','POST','Sessions')}>Start charging</button></div>}
          {r.status==='CHARGING'&&<button className="dark" disabled={lock} onClick={()=>action('sessions/'+r.id+'/start','POST','Sessions')}>View session</button>}
        </div>)}
        {tab==='Sessions'&&data.sessions.map(s=><div className="record" key={s.id}>
          <i><BatteryCharging/></i>
          <div><h3>{s.station} · #{s.pointId}</h3><small>{date(s.startedAt)} · {s.kw} kW · {s.endedAt?s.seconds:Math.max(0,Math.floor((now-Date.parse(s.startedAt))/1000))} s</small></div>
          {s.endedAt?<><strong>{s.kwh.toFixed(3)} kWh</strong><button onClick={()=>setTab('Bills')}>View bills <ArrowRight/></button></>
            :<><span className="tag green"><i/>Charging</span><button className="dark" disabled={lock} onClick={()=>action('sessions/'+s.id+'/stop','PUT','Bills')}>Stop charging</button></>}
        </div>)}
        {tab==='Bills'&&data.sessions.filter(s=>s.endedAt&&!data.bills.some(b=>b.sessionId===s.id)).map(s=>
          <div className="record" key={s.id}><Clock3/>Waiting for the bill from {s.station}…</div>)}
        {tab==='Bills'&&data.bills.map(b=><div className="record" key={b.sessionId}>
          <i><ReceiptText/></i><div><h3>{b.station}</h3><small>{date(b.endedAt)} · {b.kwh.toFixed(3)} kWh × {money(b.rate)} / kWh</small></div>
          <span className="tag green"><Check/>Simulated payment</span><strong>{money(b.amount)}</strong>
        </div>)}
        {!data[tab.toLowerCase()].length&&!(tab==='Bills'&&data.sessions.some(s=>s.endedAt))&&<div className="empty">No {tab.toLowerCase()} yet.</div>}
        {tab==='Sessions'&&<p className="hint">Simulation speed · 1 second represents 1 minute of charging. Energy is capped at 60 kWh.</p>}
      </>}
    </main>
    <footer className="container">Current · EV charging simulator <span>Sample stations · No real payments</span></footer>
    {modal&&<Modal title={modal} close={()=>{if(!lock)open('')}}>
      {modal==='Reserve a point'?<>
        <p>{point.station} · #{point.id}<br/>{point.connector} · {point.kw} kW · {money(point.rate)} / kWh</p>
        <p className="hint">This point will be held until you cancel or finish charging.</p>{notice}
        <button className="dark wide" disabled={lock} onClick={()=>action('reservations','POST','Reservations',{pointId:point.id})}>Confirm reservation</button>
      </>:<form onSubmit={authenticate}>
        <p>{point?'Continue to '+point.station+' · #'+point.id:'Use a demo email and a unique test password.'}</p>
        <label>Email<input type="email" name="email" maxLength="180" autoComplete="email" required/></label>
        <label>Password<input type="password" name="password" autoComplete={modal==='Sign in'?'current-password':'new-password'} minLength="8" maxLength="72" placeholder="At least 8 characters" required/></label>
        {notice}
        <button type="submit" className="dark wide" disabled={lock}>{modal}</button>
        <button type="button" className="wide" onClick={()=>open(modal==='Sign in'?'Create account':'Sign in',point)}>{modal==='Sign in'?'Create account':'Back to sign in'}</button>
      </form>}
    </Modal>}
  </>
}
createRoot(document.querySelector('#root')).render(<App/>)
