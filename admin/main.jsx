import React,{useState} from 'react'
import {createRoot} from 'react-dom/client'
import './style.css'
function Admin(){
 const [key,K]=useState(''), [data,D]=useState(null), [error,E]=useState(''), [filter,F]=useState('All'),[busy,B]=useState(false)
 async function load(route){
  B(true); E('')
  async function call(path,method){
   const r=await fetch('/api/'+path,{method,headers:{'X-Key':key}})
   if(!r.ok) throw Error(r.status===403?'Check your admin key.':'Request failed ('+r.status+'). Refresh and retry.')
   return r
  }
  try{
   if(route)await call(route,'POST')
   D(await (await call('state','GET')).json())
  }catch(e){ E(e.message) }finally{B(false)}
 }
 const jobs=data?.jobs||[]
 return <><header><b>⌂　Rural Company</b><span>Operations　 /　 Test mode</span>{data&&<button onClick={()=>{K('');D(null);E('')}} disabled={busy}>Sign out</button>}</header>
 <main>{error&&<p role="alert">{error}</p>}
 {!data?<form className="login" onSubmit={e=>{e.preventDefault();load()}}><small>ADMIN ACCESS</small><h1>Welcome back</h1><label>Admin key<input type="password" required value={key} onChange={e=>K(e.target.value)}/></label><button disabled={busy}>Open dashboard</button></form>:
 <><div className="row"><h1>Service overview</h1><button disabled={busy} onClick={()=>load()}>Refresh</button></div>
 <section>{[['Bookings',jobs.length],['Unassigned',jobs.filter(j=>j.status==='OPEN').length],['Completed value','₹'+jobs.filter(j=>j.status==='DONE').reduce((n,j)=>n+j.total,0).toLocaleString('en-IN')]].map(([name,n])=><article key={name}><small>{name}</small><strong>{n}</strong></article>)}</section>
 <div className="columns"><article><div className="row"><h2>Bookings</h2><select aria-label="Status" onChange={e=>F(e.target.value)} value={filter}>{['All','OPEN','ACCEPTED','STARTED','DONE','CANCELLED'].map(s=><option key={s}>{s}</option>)}</select></div>
 {jobs.filter(j=>filter==='All'||filter===j.status).map(j=><div className="item" key={j.id}><div className="row"><small>{j.slot.replace('T',' · ')} IST</small><em>{j.status}</em></div><h3>{j.items}</h3>{j.address}<div className="row"><b>₹{j.total} · {j.payment}</b>{j.status==='OPEN'&&<button disabled={busy} onClick={()=>confirm('Cancel this booking?')&&load('jobs/'+j.id+'/CANCELLED')}>Cancel</button>}</div></div>)}
 {!jobs.some(j=>filter==='All'||j.status===filter)&&<p>No matching bookings.</p>}</article>
 <article><h2>Service prices</h2><p>Changes apply to new bookings.</p>{data.services.map(s=><form className="row item" key={s.id+'-'+s.price} onSubmit={e=>{e.preventDefault();load('price/'+s.id+'/'+e.target.price.value)}}><label htmlFor={'p'+s.id}>{s.name}</label>₹<input id={'p'+s.id} name="price" type="number" min="1" max="100000" required defaultValue={s.price}/><button disabled={busy}>Save</button></form>)}</article></div></>}
 </main></>
}
createRoot(document.getElementById('root')).render(<Admin/>)
