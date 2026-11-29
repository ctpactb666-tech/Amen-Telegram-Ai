(function(){
'use strict';
const visible=e=>!!e&&e.isConnected&&e.getClientRects().length>0&&getComputedStyle(e).visibility==='visible';
const one=(r,s)=>{const a=Array.from(r.querySelectorAll(s)).filter(visible);return a.length===1?a[0]:null};
const numeric=s=>/^-?[1-9][0-9]{0,18}$/.test(s||'');
const positive=s=>/^[1-9][0-9]{0,18}$/.test(s||'');
function destination(){
 if(location.origin!=='https://web.telegram.org'||!location.pathname.startsWith('/k/')||!document.hasFocus()||document.visibilityState!=='visible')return null;
 const input=one(document,'.chat .input-message-input[contenteditable="true"][data-peer-id]');
 if(!input)return null;
 const chat=input.closest('.chat');
 if(!chat)return null;
 const head=one(chat,'.chat-info .person-avatar[data-peer-id]');
 if(!head||!numeric(head.dataset.peerId)||head.dataset.peerId!==input.dataset.peerId)return null;
 const topic=head.dataset.threadId||'';
 if(topic&&!positive(topic))return null;
 const route=location.hash;
 if(!route||route.length>256)return null;
 const title=one(chat,'.chat-info .peer-title');
 if(!title||!title.textContent.trim())return null;
 const target={peer:head.dataset.peerId,topic,route,title:title.textContent.trim().slice(0,120)};
 return {input,chat,target};
}
function inspect(){const d=destination();return d?d.target:null;}
function current(){
 const d=destination();if(!d)return null;
 const {input,chat,target}=d;
 const bubbles=Array.from(chat.querySelectorAll('.bubble[role="article"][data-mid][data-peer-id][data-timestamp]')).filter(b=>visible(b)&&b.dataset.peerId===target.peer&&positive(b.dataset.mid));
 if(!bubbles.length)return {input,chat,target,bubble:null,mid:'0',stamp:'0'};
 // A later DOM mutation is never interpreted as a new message unless its ID is newer.
 bubbles.sort((a,b)=>a.dataset.mid.length-b.dataset.mid.length||a.dataset.mid.localeCompare(b.dataset.mid));
 const bubble=bubbles[bubbles.length-1];
 return {input,chat,target,bubble,mid:bubble.dataset.mid,stamp:bubble.dataset.timestamp};
}
function command(c,allowAi){
 const b=c.bubble;
 if(!b||!b.classList.contains('is-in')||b.matches('.forwarded,.is-reply,.service,.is-out,.is-outgoing,.is-error')||
 b.querySelector('.reply,.bubble-name-forwarded,.attachment,.media-container,.poll,.document,.webpage'))return '';
 const body=one(b,'.bubble-content > .message');
 if(!body)return '';
 const copy=body.cloneNode(true);
 copy.querySelectorAll('.time,.clearfix,reactions-element,.message-time,.spoiler-overlay').forEach(e=>e.remove());
 const text=(copy.textContent||'').trim();
 if(text==='/amen_ai')return text;
 if(allowAi&&text.startsWith('/amen_ai_agree_local ')&&text.length<=521)return text;
 return '';
}
function snapshot(expected,after,armedAt,allowAi){
 const c=current();
 if(!c)return null;
 const now=Date.now(),stamp=Number(c.stamp)*1000;
 const fresh=expected&&c.target.peer===expected.peer&&c.target.topic===expected.topic&&c.target.route===expected.route&&c.target.title===expected.title&&
 positive(c.mid)&&(/^\d+$/.test(after))&&(c.mid.length>after.length||(c.mid.length===after.length&&c.mid>after))&&
 Number.isSafeInteger(stamp)&&stamp>=armedAt&&stamp<=now+1000&&now-stamp<=30000;
 return {target:c.target,mid:c.mid,stamp:c.stamp,command:fresh?command(c,allowAi):''};
}
function send(expected,answer){
 const c=current();
 if(!c||c.target.peer!==expected.peer||c.target.topic!==expected.topic||c.target.route!==expected.route||c.target.title!==expected.title||c.mid!==expected.mid||command(c,true)!==expected.command)return 'target-changed';
 if(c.input.textContent.trim()||c.input.querySelector('img,video,svg,[data-document-id]'))return 'draft-exists';
 if(c.chat.querySelector('.btn-send.has-ai-send-style,.btn-send.edit,.btn-send.forward,.btn-send.schedule,.btn-send.is-applying-ai-send-style'))return 'unsafe-composer';
 if(Array.from(document.querySelectorAll('.popup,.modal,.btn-send-stars-badge')).some(visible))return 'confirmation-required';
 c.input.focus();
 if(!document.execCommand('insertText',false,answer))return 'draft-not-inserted';
 const normalize=s=>s.replace(/\r\n/g,'\n').replace(/\u00a0/g,' ').trim();
 const again=current();
 if(!again||again.input!==c.input||again.target.peer!==expected.peer||again.target.topic!==expected.topic||again.target.route!==expected.route||again.target.title!==expected.title||again.mid!==expected.mid||command(again,true)!==expected.command)return 'draft-only';
 if(normalize(c.input.innerText||c.input.textContent||'')!==normalize(answer))return 'draft-only';
 const button=one(c.chat,'.btn-send.send:not(.has-ai-send-style)');
 if(!button||button.disabled||button.getAttribute('aria-disabled')==='true'||Array.from(document.querySelectorAll('.popup,.modal,.btn-send-stars-badge')).some(visible))return 'draft-only';
 button.click();return 'submitted';
}
function navigate(expected,nextRoute){
 const d=destination();
 if(!d||d.target.peer!==expected.peer||d.target.topic!==expected.topic||d.target.route!==expected.route||d.target.title!==expected.title)return 'target-changed';
 if(typeof nextRoute!=='string'||nextRoute[0]!=='#'||nextRoute.length<2||nextRoute.length>256)return 'invalid-route';
 if(d.input.textContent.trim()||d.input.querySelector('img,video,svg,[data-document-id]'))return 'draft-exists';
 if(d.chat.querySelector('.btn-send.has-ai-send-style,.btn-send.edit,.btn-send.forward,.btn-send.schedule,.btn-send.is-applying-ai-send-style'))return 'unsafe-composer';
 if(Array.from(document.querySelectorAll('.popup,.modal,.btn-send-stars-badge')).some(visible))return 'confirmation-required';
 location.hash=nextRoute;
 return 'navigation-requested';
}
return {snapshot,send,inspect,navigate};
})()
