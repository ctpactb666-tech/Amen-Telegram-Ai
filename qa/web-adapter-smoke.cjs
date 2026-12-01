// Synthetic DOM tests: no Telegram account, credentials or network needed.
function smoke(source, log) {
 const assert=(condition,name)=>{if(!condition)throw new Error("FAIL: "+name);log("PASS: "+name)};
 const now=Date.now(), stamp=Math.floor(now/1000), armedAt=stamp*1000-500;
 function fixture(background=false){
  const state={focus:true,visible:true,modal:false,unsafe:false,disabled:false,clicks:0,bodyReads:0};
  const loc={origin:"https://web.telegram.org",pathname:"/k/",hash:"#-123_5"};
  const el=(data={})=>({isConnected:true,getClientRects:()=>[1],dataset:data,querySelectorAll:()=>[],querySelector:()=>null});
  const input=Object.assign(el({peerId:"-123"}),{textContent:"",innerText:"",focus:()=>{},closest:()=>chat});
  const head=el({peerId:"-123",threadId:"5"});
  const title=Object.assign(el(),{textContent:"Test chat"});
  const button=Object.assign(el(),{getAttribute:()=>null,click:()=>{state.clicks++}});
  Object.defineProperty(button,"disabled",{get:()=>state.disabled});
  const body=Object.assign(el(),{cloneNode:()=>{state.bodyReads++;return {textContent:state.message,querySelectorAll:()=>[]}}});
  state.message="/amen_ai_agree_local test";
  const vb=Object.assign(el(),{closest:()=>null,getAttribute:()=>null,click:()=>{state.voiceClicks=(state.voiceClicks||0)+1}});
  const tr=Object.assign(el(),{closest:()=>null,getAttribute:k=>k==="aria-busy"&&state.transcriptPending?"true":"false",classList:{contains:k=>k==="is-error"&&state.transcriptError}});Object.defineProperty(tr,"textContent",{get:()=>state.transcript||""});
  const bubble=Object.assign(el({mid:"12",peerId:"-123",timestamp:String(stamp)}),{classList:{contains:x=>x==="is-in"&&!state.outgoing},matches:()=>!!state.forwarded,querySelectorAll:s=>s===".bubble-content > .message"?[body]:s===".audio-to-text-button"&&state.voice?[vb]:s===".audio-transcribed-text"&&state.transcript?[tr]:[]});
  const senderAvatar=el({peerId:"-456"});
  const sender=Object.assign(el(),{querySelectorAll:()=>[senderAvatar]});
  const chat=Object.assign(el(),{
   querySelectorAll:s=>s===".new-message-send-as-container"&&state.otherSender?[sender]:s===".chat-info .person-avatar[data-peer-id]"?[head]:s===".chat-info .peer-title"&&!state.fallbackTitle?[title]:s===".chat-info .user-title"&&state.fallbackTitle?[title]:s.startsWith(".bubble[")?[bubble]:s.startsWith(".btn-send.send")?[button]:[],
   querySelector:s=>state.unsafe&&s.startsWith(".btn-send")?button:null
  });
  const doc={hasFocus:()=>state.focus,get visibilityState(){return state.visible?"visible":"hidden"},querySelectorAll:s=>s.startsWith(".chat .input")?[input]:s.startsWith(".popup")&&state.modal?[el()]:[],execCommand:(_a,_b,value)=>{input.innerText=value;input.textContent=value;return true}};
  const api=new Function("document","location","getComputedStyle","return "+(background?source.replace(/\}\)\(\)\s*$/,"})(true)"):source))(doc,loc,()=>({visibility:"visible"}));
  return {api,state,loc,input,head,title,bubble};
 }
 const bg=fixture(true);bg.state.focus=false;bg.state.visible=false;assert(bg.api.inspect()!==null,"background mode does not require window focus");bg.loc.origin="https://example.com";assert(bg.api.inspect()===null,"background mode checks trusted origin");
 const f=fixture(), expected=f.api.inspect();
 assert(expected.route==="#-123?thread=5","canonical private topic route");
 f.loc.hash="";assert(f.api.inspect().route===expected.route,"private group without URL hash");f.loc.hash="#-123_5";
 f.head.dataset.threadId="4294967301";assert(f.api.inspect().topic==="5","Web K internal channel topic ID normalized");f.head.dataset.threadId="5";
 f.loc.hash="#-123?thread=6";assert(f.api.inspect()===null,"explicit conflicting topic route rejected");f.loc.hash="#-123_5";
 f.input.dataset.peerId="-456";assert(f.api.diagnose()==="unconfirmed","mismatched composer diagnosed");f.input.dataset.peerId="-123";
 assert(expected.peer==="-123"&&expected.topic==="5","exact chat and topic");
 assert(f.state.bodyReads===0,"inspect reads no message text");
 assert(f.api.snapshot(null,"0",armedAt,true).command==="","initial snapshot reads no historical command");
 assert(f.state.bodyReads===0,"initial snapshot avoids message body");
 assert(f.api.snapshot(expected,"11",armedAt,true).command==="/amen_ai_agree_local test","fresh explicit opt-in");
 assert(f.api.snapshot(expected,"12",armedAt,true).command==="","duplicate ID ignored");
 assert(f.api.snapshot(expected,"11",stamp*1000+1,true).command==="","pre-start message ignored");
 assert(f.api.snapshot(expected,"11",armedAt,false).command==="","AI disabled");
 f.state.message="/amen_ai_yes test";assert(f.api.snapshot(expected,"11",armedAt,true).command==="/amen_ai_yes test","short explicit opt-in");
 f.state.message="ordinary message";assert(f.api.snapshot(expected,"11",armedAt,true).command==="","ordinary text ignored");
 f.state.message="/amen_ai";assert(f.api.snapshot(expected,"11",armedAt,false).command==="/amen_ai","help works with AI disabled");
 f.state.outgoing=true;assert(f.api.snapshot(expected,"11",armedAt,true).command==="","outgoing excluded");f.state.outgoing=false;
 f.state.forwarded=true;assert(f.api.snapshot(expected,"11",armedAt,true).command==="","forwarded excluded");f.state.forwarded=false;
 f.state.focus=false;assert(f.api.inspect()===null,"no inspection without focus");f.state.focus=true;
 f.state.visible=false;assert(f.api.inspect()===null,"hidden document excluded");f.state.visible=true;
 f.loc.origin="https://example.com";assert(f.api.inspect()===null,"untrusted origin excluded");f.loc.origin="https://web.telegram.org";
 f.state.fallbackTitle=true;assert(f.api.inspect().title==="Test chat","alternate Web K header");f.state.fallbackTitle=false;
 const pv=fixture();pv.head.dataset.peerId="123";pv.input.dataset.peerId="123";pv.bubble.dataset.peerId="123";pv.head.dataset.threadId="";const pd=pv.api.inspect();
 pv.state.message="/amen_ai_chat";assert(pv.api.snapshot(pd,"11",armedAt,true).command==="/amen_ai_chat","private opt-in");
 pv.state.message="ordinary message";assert(pv.api.snapshot(pd,"11",armedAt,true,true).command==="@text:ordinary message","ordinary private text with consent");
 pv.state.voice=true;assert(pv.api.snapshot(pd,"11",armedAt,true,false,true).command==="@voice","voice with explicit consent");
 const ve={...pd,mid:"12",command:"@voice"};
 assert(pv.api.voiceRead(ve,true).status==="pending"&&pv.state.voiceClicks===1,"one Telegram transcription click");
 assert(pv.api.voiceRead(ve,false).status==="pending"&&pv.state.voiceClicks===1,"poll without repeated clicks");
 pv.state.transcript="Hello";pv.state.transcriptPending=true;assert(pv.api.voiceRead(ve,false).status==="pending","partial transcript not processed");
 pv.state.transcriptPending=false;assert(pv.api.voiceRead(ve,false).text==="Hello","final transcript");
 assert(pv.api.voiceRead({...ve,mid:"99"},true).status==="changed","wrong voice ID blocked");
 const command={...expected,mid:"12",command:"/amen_ai"};
 f.state.otherSender=true;assert(f.api.send(command,"Amen AI: reply")==="sender-not-personal"&&f.state.clicks===0,"channel or anonymous sender blocked");f.state.otherSender=false;
 f.input.textContent="my draft";assert(f.api.send(command,"Amen AI: reply")==="draft-exists"&&f.state.clicks===0,"protect existing draft");f.input.textContent="";
 f.state.modal=true;assert(f.api.send(command,"Amen AI: reply")==="confirmation-required"&&f.state.clicks===0,"confirmation never clicked");f.state.modal=false;
 f.head.dataset.threadId="6";assert(f.api.send(command,"Amen AI: reply")==="target-changed"&&f.state.clicks===0,"wrong topic never sent");f.head.dataset.threadId="5";
 f.state.unsafe=true;assert(f.api.send(command,"Amen AI: reply")==="unsafe-composer"&&f.state.clicks===0,"edit or forwarding protected");f.state.unsafe=false;
 assert(f.api.send(command,"Amen AI: reply")==="submitted"&&f.state.clicks===1,"one click for verified request");
 const x=fixture(), xd=x.api.inspect();
 assert(x.api.prepare(xd,"ignored",true)==="prepared"&&x.state.clicks===0,"manual test inserts fixed text only");
 assert(x.state.bodyReads===0,"manual test does not read chat message text");
 assert(x.input.textContent==="Amen AI · Проверка связи: автоответчик подключён.","fixed marked test message");
 x.head.dataset.threadId="6";assert(x.api.commit(xd,"ignored",true)==="draft-only"&&x.state.clicks===0,"test cannot send to changed topic");
 const y=fixture(), yd=y.api.inspect();
 assert(y.api.prepare(yd,"",true)==="prepared","test prepared");
 y.input.textContent="changed";y.input.innerText="changed";assert(y.api.commit(yd,"",true)==="draft-only","changed test draft not sent");
 const v=fixture(), vd=v.api.inspect();
 assert(v.api.prepare(vd,"",true)==="prepared","test draft prepared");v.state.disabled=true;assert(v.api.commit(vd,"",true)==="send-not-ready"&&v.state.clicks===0,"wait before click");v.state.disabled=false;assert(v.api.commit(vd,"",true)==="submitted"&&v.state.clicks===1,"manual test clicks once after readiness");
 assert(v.state.bodyReads===0,"test sends without reading history");
 const n=fixture(), dest=n.api.inspect();
 assert(n.api.navigate(dest,"https://example.com")==="invalid-route","navigation cannot leave origin");
 n.input.textContent="draft";assert(n.api.navigate(dest,"#-123_6")==="draft-exists","rotation protects draft");n.input.textContent="";
 assert(n.api.navigate(dest,"#-123_6")==="navigation-requested"&&n.loc.hash==="#-123_6","navigation to explicit route");
}

const fs = require("node:fs");
const path = require("node:path");
smoke(fs.readFileSync(path.join(__dirname,"../app/src/main/assets/amen_web_adapter.js"),"utf8"),console.log);
