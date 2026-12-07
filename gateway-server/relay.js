#!/usr/bin/env node
// Relay: store-and-forward mesh node. Zero dependencies, Node 18+.
const http=require('http'),fs=require('fs'),path=require('path'),crypto=require('crypto'),dgram=require('dgram');
const arg=(k,d)=>{const i=process.argv.indexOf('--'+k);if(i<0)return d;const v=process.argv[i+1];return v&&!v.startsWith('--')?v:true};
const PORT=+arg('port',3000),NAME=String(arg('name','node'+PORT)),GATEWAY=!!arg('gateway',false),OFFICIAL=!!arg('official',false),DISCO=!arg('nodisco',false);
const TTL=12,CAP=5,DISCO_PORT=41234,DB=`data-${NAME}.json`;

if(process.argv.includes('--keygen')){const k=crypto.generateKeyPairSync('ed25519');
 fs.writeFileSync('authority.pub',k.publicKey.export({type:'spki',format:'pem'}));
 fs.writeFileSync('authority.key',k.privateKey.export({type:'pkcs8',format:'pem'}));console.log('Wrote authority.pub (share with all devices) and authority.key (official device only)');process.exit()}
const pub=fs.existsSync('authority.pub')?crypto.createPublicKey(fs.readFileSync('authority.pub')):null;
const priv=OFFICIAL&&fs.existsSync('authority.key')?crypto.createPrivateKey(fs.readFileSync('authority.key')):null;
const payload=m=>Buffer.from(m.id+'|'+m.text);
const verifyB=m=>{try{return !!pub&&crypto.verify(null,payload(m),pub,Buffer.from(m.sig,'base64'))}catch{return false}};

// Triage: rule-based classifier. Swap for a TFLite/LLM model later; keep the same output shape.
const RULES=[['medical',3,/bleed|breath|unconscious|insulin|pregnan|injur|heart|medicine|doctor|ambulance/i],
 ['rescue',3,/trapped|stranded|flood|drown|collapse|fire|boat|roof|landslide/i],
 ['food_water',2,/food|water|hungry|thirst|milk|baby/i],['shelter',1,/shelter|blanket|cold|homeless|camp/i]];
function triage(t){let b={type:'info',urgency:0};
 for(const[ty,u,re]of RULES)if(re.test(t)&&u>b.urgency)b={type:ty,urgency:u};
 if(/\b(sos|urgent|emergency|help)\b/i.test(t))b.urgency=Math.max(b.urgency,2);
 if(/\b(dying|not breathing|can't breathe|cannot breathe)\b/i.test(t))b.urgency=3;return b}

let msgs=new Map(),peers=new Map(),stats={rejected:0},bad=new Set();
try{msgs=new Map(JSON.parse(fs.readFileSync(DB)).map(m=>[m.id,m]))}catch{}
const save=()=>fs.writeFile(DB,JSON.stringify([...msgs.values()]),()=>{});
const log=s=>console.log(`[${NAME}] ${s}`);
function add(m){ // returns true if newly stored
 if(!m||!m.id||msgs.has(m.id)||m.hops>TTL)return false;
 if(m.kind==='bulletin'&&!verifyB(m)){if(!bad.has(m.id)){bad.add(m.id);stats.rejected++}log('REJECTED forged bulletin '+m.id.slice(0,6));return false}
 msgs.set(m.id,m);save();log(`stored ${m.kind} ${m.id.slice(0,6)} hops=${m.hops} prio=${m.prio}`);return true}
function make(to,text,kind='msg',from=NAME){const tr=triage(text),t=Date.now();
 const id=crypto.createHash('sha256').update(from+t+text+Math.random()).digest('hex').slice(0,16);
 const m={id,kind,from,to,text,t,hops:0,...tr,prio:kind==='bulletin'?8:tr.urgency*3};add(m);return m}
const best=(f,n=CAP)=>[...msgs.values()].filter(f).filter(m=>m.hops<TTL).sort((a,b)=>b.prio-a.prio||a.t-b.t).slice(0,n);
const recv=list=>(list||[]).forEach(m=>add({...m,hops:m.hops+1}));

async function post(base,p,body){return (await fetch(base+p,{method:'POST',body:JSON.stringify(body),signal:AbortSignal.timeout(2000)})).json()}
async function sync(p){const base='http://'+p;
 try{const theirs=new Set(await (await fetch(base+'/api/ids',{signal:AbortSignal.timeout(2000)})).json());
  const out=best(m=>!theirs.has(m.id));if(out.length)await post(base,'/api/push',{msgs:out});
  recv((await post(base,'/api/pull',{have:[...msgs.keys()]})).msgs);peers.get(p).up=true;peers.get(p).seen=Date.now()}
 catch{if(peers.get(p))peers.get(p).up=false}}
setInterval(()=>[...peers.keys()].forEach(sync),2000);
const LOCAL=new Set(Object.values(require('os').networkInterfaces()).flat().map(i=>i.address));
if(DISCO){try{const s=dgram.createSocket({type:'udp4',reuseAddr:true});
 s.on('message',(b,r)=>{const t=b.toString();if(!t.startsWith('RELAY:'))return;const port=+t.slice(6),k=r.address+':'+port;
  if(port===PORT&&LOCAL.has(r.address))return;
  if(!peers.has(k)){peers.set(k,{auto:true,up:false});log('discovered '+k)}});
 s.bind(DISCO_PORT,()=>{s.setBroadcast(true);setInterval(()=>s.send('RELAY:'+PORT,DISCO_PORT,'255.255.255.255'),3000)});s.on('error',()=>{})}catch{}}

async function summarize(list){const key=process.env.ANTHROPIC_API_KEY;
 if(key&&list.length)try{const r=await fetch('https://api.anthropic.com/v1/messages',{method:'POST',signal:AbortSignal.timeout(20000),
  headers:{'x-api-key':key,'anthropic-version':'2023-06-01','content-type':'application/json'},
  body:JSON.stringify({model:process.env.RELAY_MODEL||'claude-sonnet-4-6',max_tokens:600,messages:[{role:'user',
  content:'You brief disaster coordinators. Group these field reports, merge duplicates, and list the top needs by urgency with counts. Be brief and do not invent details.\n\n'+list.map(m=>`[${m.type} urgency ${m.urgency}] from ${m.from}: ${m.text}`).join('\n')}]})});
  const j=await r.json();return{ai:true,text:j.content.map(c=>c.text||'').join('')}}catch{}
 const g={};list.forEach(m=>(g[m.type]=g[m.type]||[]).push(m));
 return{ai:false,text:Object.entries(g).sort((a,b)=>Math.max(...b[1].map(m=>m.urgency))-Math.max(...a[1].map(m=>m.urgency)))
  .map(([t,a])=>`${t}: ${a.length} report(s). Highest urgency ${Math.max(...a.map(m=>m.urgency))}. e.g. "${a[0].text}"`).join('\n')||'No reports yet.'}}

const body=req=>new Promise(r=>{let d='';req.on('data',c=>d+=c);req.on('end',()=>{try{r(JSON.parse(d||'{}'))}catch{r({})}})});
const send=(res,o,code=200)=>{res.writeHead(code,{'content-type':'application/json'});res.end(JSON.stringify(o))};
const page=(res,f)=>fs.readFile(path.join(__dirname,'public',f),(e,d)=>{res.writeHead(e?404:200,{'content-type':'text/html'});res.end(d||'not found')});
http.createServer(async(req,res)=>{const u=req.url.split('?')[0];
 if(u==='/')return page(res,'index.html');
 if(u==='/remote')return GATEWAY?page(res,'remote.html'):send(res,{error:'not a gateway'},404);
 if(u==='/api/ids')return send(res,[...msgs.keys()]);
 if(u==='/api/state')return send(res,{name:NAME,gateway:GATEWAY,official:!!priv,hasKey:!!pub,rejected:stats.rejected,
  peers:[...peers].map(([k,v])=>({addr:k,...v})),msgs:[...msgs.values()].map(m=>m.kind==='bulletin'?{...m,verified:verifyB(m)}:m).sort((a,b)=>b.prio-a.prio||b.t-a.t)});
 const b=await body(req);
 if(u==='/api/pull'){const have=new Set(b.have||[]);return send(res,{msgs:best(m=>!have.has(m.id))})}
 if(u==='/api/push'){recv(b.msgs);return send(res,{ok:1})}
 if(u==='/api/send'&&b.text)return send(res,make(b.to||'*',String(b.text).slice(0,500)));
 if(u==='/api/bulletin'&&b.text){const m=make('*',String(b.text).slice(0,500),'bulletin',b.forge?'FAKE-OFFICIAL':'OFFICIAL');
  if(b.forge){msgs.delete(m.id);const k=crypto.generateKeyPairSync('ed25519').privateKey;m.sig=crypto.sign(null,payload(m),k).toString('base64');msgs.set(m.id,m);save();return send(res,{forged:1})}
  if(!priv){msgs.delete(m.id);return send(res,{error:'this device has no authority key'},403)}
  msgs.delete(m.id);m.sig=crypto.sign(null,payload(m),priv).toString('base64');msgs.set(m.id,m);save();return send(res,m)}
 if(u==='/api/peers'){if(b.add)peers.set(b.add,{up:false});if(b.remove)peers.delete(b.remove);return send(res,{ok:1})}
 if(GATEWAY&&u==='/api/summary')return send(res,await summarize([...msgs.values()].filter(m=>m.to==='REMOTE')));
 if(GATEWAY&&u==='/api/reply'&&b.to&&b.text){return send(res,make(String(b.to),String(b.text).slice(0,500),'msg','REMOTE'))}
 send(res,{error:'not found'},404)}).listen(PORT,()=>log(`running on http://localhost:${PORT}${GATEWAY?' (gateway)':''}${priv?' (official)':''}`));
