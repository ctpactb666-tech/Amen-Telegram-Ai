(function(background){
'use strict';
const visible=e=>{
 if(!e||!e.isConnected||!e.getClientRects().length||getComputedStyle(e).visibility!=='visible')return false;
 if(typeof e.getBoundingClientRect!=='function'||typeof innerWidth!=='number')return true;
 const r=e.getBoundingClientRect();return r.width>0&&r.height>0&&r.right>0&&r.bottom>0&&r.left<innerWidth&&r.top<innerHeight;
};
const one=(r,s)=>{const a=Array.from(r.querySelectorAll(s)).filter(visible);return a.length===1?a[0]:null};
const numeric=s=>/^-?[1-9][0-9]{0,18}$/.test(s||'');
const positive=s=>/^[1-9][0-9]{0,18}$/.test(s||'');
// Web K uses numeric peer routes and server message IDs in thread=.
// Its DOM may use channel-local message IDs offset by 2^32.
function topicRoute(raw){
 if(!raw)return '';
 if(!positive(raw))return null;
 const id=Number(raw),offset=4294967296;
 if(!Number.isSafeInteger(id)||id>=2*offset)return null;
 const server=id>=offset?id-offset:id;
 return server>0?String(server):null;
}
function resolveDestination(){
 if(location.origin!=='https://web.telegram.org'||!location.pathname.startsWith('/k/')||(!background&&(!document.hasFocus()||document.visibilityState!=='visible')))return {reason:'inactive'};
 const inputs=Array.from(document.querySelectorAll('.chat .input-message-input[contenteditable="true"][data-peer-id]')).filter(visible);
 if(!inputs.length)return {reason:'no-composer'};
 const candidates=[];
 for(const input of inputs){
  const chat=input.closest('.chat');
  if(!chat||!numeric(input.dataset.peerId))continue;
  if(chat.dataset?.type&&chat.dataset.type!=='chat')continue;
  const head=one(chat,'.chat-info .person-avatar[data-peer-id]');
  if(!head||!numeric(head.dataset.peerId)||head.dataset.peerId!==input.dataset.peerId)continue;
  const rawTopic=head.dataset.threadId||'',topic=topicRoute(rawTopic);
  if(topic===null)continue;
  const title=one(chat,'.chat-info .peer-title')||one(chat,'.chat-info .user-title');
  if(!title||!title.textContent.trim())continue;
  const route='#'+head.dataset.peerId+(topic?'?thread='+topic:'');
  // When the actual address explicitly declares the same peer and a thread, do not
  // mistake a forum overview or a transitioning composer for that topic.
  const hashMatch=location.hash.match(/^#(-?[1-9][0-9]{0,18})\?(.+)$/);
  if(hashMatch&&hashMatch[1]===head.dataset.peerId){
   const thread=hashMatch[2].split('&').find(x=>x.startsWith('thread='));
   if(thread&&thread.slice(7)!==topic)continue;
  }
  candidates.push({input,chat,target:{peer:head.dataset.peerId,topic,route,title:title.textContent.trim().slice(0,120)}});
 }
 if(candidates.length!==1)return {reason:candidates.length?'ambiguous':'unconfirmed'};
 return {destination:candidates[0]};
}
function destination(){return resolveDestination().destination||null;}
function inspect(){const d=destination();return d?d.target:null;}
function diagnose(){
 const reason=resolveDestination().reason;
 if(reason!=='no-composer')return reason||'ready';
 const raw=Array.from(document.querySelectorAll('.chat .input-message-input[contenteditable="true"][data-peer-id]'));
 if(raw.length)return 'composer-not-visible';
 if(typeof innerWidth==='number'&&(innerWidth<=0||innerHeight<=0))return 'viewport-empty';
 if(document.body?.classList.contains('has-auth-pages')&&!one(document,'#page-chats'))return 'login-or-loading';
 if(one(document,'#page-chats'))return 'chat-not-open';
 return 'no-composer';
}
function openSavedRoute(route){
 if(location.origin!=='https://web.telegram.org'||!location.pathname.startsWith('/k/'))return 'inactive';
 if(typeof route!=='string'||!/^#-?[1-9][0-9]{0,18}(\?thread=[1-9][0-9]{0,18})?$/.test(route))return 'invalid-route';
 if(location.hash===route)return 'already-requested';
 if(location.hash&&location.hash!=='#')return 'route-in-use';
 if(!one(document,'#page-chats'))return 'waiting-for-shell';
 if(Array.from(document.querySelectorAll('.popup,.modal')).some(visible))return 'confirmation-required';
 const inputs=Array.from(document.querySelectorAll('.chat .input-message-input[contenteditable="true"][data-peer-id]'));
 if(inputs.some(e=>e.textContent.trim()||e.querySelector('img,video,svg,[data-document-id]')))return 'draft-exists';
 location.hash=route;return 'navigation-requested';
}
function retrySavedRoute(route){
 if(location.origin!=='https://web.telegram.org'||!location.pathname.startsWith('/k/'))return 'inactive';
 if(!/^#-?[1-9][0-9]{0,18}(\?thread=[1-9][0-9]{0,18})?$/.test(route))return 'invalid-route';
 if(destination())return 'chat-open';
 if(!one(document,'#page-chats'))return 'waiting-for-shell';
 if(Array.from(document.querySelectorAll('.popup,.modal,.is-helper-active')).some(visible))return 'confirmation-required';
 const inputs=Array.from(document.querySelectorAll('.chat .input-message-input[contenteditable="true"][data-peer-id]'));
 if(inputs.some(e=>e.textContent.trim()||e.querySelector('img,video,svg,[data-document-id]')))return 'draft-exists';
 if(location.hash===route)return 'reload-required';
 if(location.hash&&location.hash!=='#')return 'route-in-use';
 location.hash=route;return 'navigation-requested';
}
function personalSender(chat){
 const controls=Array.from(chat.querySelectorAll('.new-message-send-as-container')).filter(visible);
 if(!controls.length)return true;
 if(controls.length!==1)return false;
 const avatars=Array.from(controls[0].querySelectorAll('.new-message-send-as-avatar[data-peer-id]')).filter(visible);
 return avatars.length===1&&positive(avatars[0].dataset.peerId);
}
function current(mid=null){
 const d=destination();if(!d)return null;
 const {input,chat,target}=d;
 const bubbles=Array.from(chat.querySelectorAll('.bubble[data-mid][data-peer-id][data-timestamp]')).filter(b=>(mid===null?visible(b):b.isConnected)&&b.dataset.peerId===target.peer&&positive(b.dataset.mid));
 if(mid!==null){const matches=bubbles.filter(b=>b.dataset.mid===mid);if(matches.length!==1)return null;const bubble=matches[0];return {input,chat,target,bubble,mid:bubble.dataset.mid,stamp:bubble.dataset.timestamp};}
 if(!bubbles.length)return {input,chat,target,bubble:null,mid:'0',stamp:'0'};
 // A later DOM mutation is never interpreted as a new message unless its ID is newer.
 bubbles.sort((a,b)=>a.dataset.mid.length-b.dataset.mid.length||a.dataset.mid.localeCompare(b.dataset.mid));
 const bubble=bubbles[bubbles.length-1];
 return {input,chat,target,bubble,mid:bubble.dataset.mid,stamp:bubble.dataset.timestamp};
}
function voiceRow(c){
 const b=c.bubble;
 if(!b||!positive(c.target.peer)||c.target.topic||!b.classList.contains('is-in')||b.matches('.forwarded,.service,.is-out,.is-outgoing,.is-error')||b.querySelector('.bubble-name-forwarded'))return null;
 const button=one(b,'.audio-to-text-button');
 if(!button||button.closest('.reply,.quote-text,.reply-quote'))return null;
 return {button,b};
}
function voiceRead(expected,request=false){
 const c=current();
 if(!c||!expected||expected.command!=='@voice'||c.mid!==expected.mid||c.target.peer!==expected.peer||c.target.topic!==expected.topic||c.target.route!==expected.route||c.target.title!==expected.title)return {status:'changed'};
 const row=voiceRow(c);if(!row)return {status:'unavailable'};
 if(Array.from(document.querySelectorAll('.popup,.modal')).some(visible))return {status:'blocked'};
 const nodes=Array.from(row.b.querySelectorAll('.audio-transcribed-text')).filter(e=>!e.closest('.reply,.quote-text,.reply-quote'));
 if(nodes.length>1)return {status:'unavailable'};
 const t=nodes[0];
 if(t&&t.classList.contains('is-error'))return {status:'error'};
 if(t&&t.getAttribute('aria-busy')==='true')return {status:'pending'};
 if(t&&visible(t)&&!t.classList.contains('hide')){
  const text=(t.textContent||'').trim();
  return text?{status:'ready',text:text.slice(0,500)}:{status:'error'};
 }
 if(!request||row.button.getAttribute('aria-busy')==='true')return {status:'pending'};
 if(row.button.disabled||row.button.getAttribute('aria-disabled')==='true')return {status:'unavailable'};
 row.button.click();return {status:'pending'};
}
function groupSender(c){
 const b=c.bubble;if(!b||b.querySelector('.is-via,.bubble-name-forwarded'))return '';
 const names=Array.from(b.querySelectorAll('.name[data-peer-id]')).filter(e=>!e.closest?.('.reply,.quote-text,.reply-quote,.message')&&!e.parentElement?.closest?.('.name[data-peer-id]'));
 const ids=[...new Set(names.map(e=>e.dataset.peerId))];
 const cluster=b.closest?.('.bubbles-group');
 const avatars=cluster&&c.chat.contains?.(cluster)?Array.from(cluster.querySelectorAll('.bubbles-group-avatar[data-peer-id], .bubbles-group-avatar-container .user-avatar[data-peer-id]')):[];
 const peers=[...new Set(avatars.map(e=>e.dataset.peerId))];
 if(peers.length>1||ids.length>1)return '';
 if(peers.length&&ids.length&&peers[0]!==ids[0])return '';
 const id=ids[0]||peers[0]||'';
 return positive(id)?id:'';
}
function botIdentity(c){
 const b=c.bubble;if(!b)return '';
 const privateChat=positive(c.target.peer)&&!c.target.topic;
 const id=privateChat?c.target.peer:groupSender(c);
 if(!id)return '';
 const nodes=privateChat?Array.from(c.chat.querySelectorAll('.chat-info [data-peer-id]')).filter(e=>e.dataset?.peerId===id):Array.from(b.querySelectorAll('.name[data-peer-id]')).filter(e=>e.dataset?.peerId===id&&!e.closest?.('.reply,.quote-text,.reply-quote,.message'));
 return nodes.some(e=>['rulezzzbot','scmbazabot'].includes(String(e.dataset?.username||'').replace(/^@/,'').toLowerCase())||e.dataset?.isBot==='true'||e.dataset?.isBot==='1')?id:'';
}
function ignoredSender(c,rules){
 const id=positive(c.target.peer)&&!c.target.topic?c.target.peer:groupSender(c);
 return !!botIdentity(c)||!!id&&!!rules?.ignoredIds?.includes(id);
}
function outgoing(b){return b.classList.contains('is-out')&&!b.matches('.is-error,.forwarded,.service')&&!b.querySelector('.bubble-name-forwarded');}
function chatBubbles(c){return Array.from(c.chat.querySelectorAll('.bubble[data-mid][data-peer-id][data-timestamp]')).filter(b=>b.isConnected&&b.dataset.peerId===c.target.peer&&positive(b.dataset.mid)&&!b.parentElement?.closest?.('.bubble,.reply,.quote-text'));}
function before(a,b){return a.length<b.length||(a.length===b.length&&a<b);}
function sameMessageId(c,a,b){return positive(a)&&positive(b)&&(a===b||(c.target.peer.startsWith('-')&&topicRoute(a)!==null&&topicRoute(a)===topicRoute(b))); }
function replyOriginal(c){
 const b=c.bubble;if(!b||!positive(b.dataset.replyToMid))return null;
 const peer=b.dataset.replyToPeerId;
 if(peer&&peer!==c.target.peer)return null;
 const ref=b.dataset.replyToMid;
 const sameId=mid=>sameMessageId(c,mid,ref);
 const matches=chatBubbles(c).filter(e=>sameId(e.dataset.mid)&&before(e.dataset.mid,c.mid));
 return matches.length===1?matches[0]:null;
}
function messageText(b){
 let bodies=Array.from(b.querySelectorAll('.bubble-content > .message'));
 if(!bodies.length)bodies=Array.from(b.querySelectorAll('.message')).filter(e=>!e.closest?.('.reply,.quote-text,.reply-quote')&&e.closest?.('.bubble')===b);
 if(bodies.length!==1)return '';
 const copy=bodies[0].cloneNode(true);
 copy.querySelectorAll('.time,.clearfix,reactions-element,.message-time,.spoiler-overlay,.reply,.quote-text').forEach(e=>e.remove());
 copy.querySelectorAll('img[alt]').forEach(e=>e.replaceWith(e.alt));
 return (copy.textContent||'').replace(/[\u200b-\u200f\u2060\ufeff]/g,'').replace(/\u00a0/g,' ').trim();
}
function groupAddress(c,text,rules){
 const names=String(rules.name||'').split(/[,;\n]+/u).map(n=>n.trim().toLowerCase().replace(/\s+/gu,' ')).filter(n=>n.length>0&&n.length<=80).slice(0,30);
 const username=(rules.username||'').trim().replace(/^@/,'').toLowerCase();
 const lower=text.toLowerCase();
 const word=(s)=>s.replace(/[^a-z0-9_]/gi,'');
 if(rules.mention&&/^[a-z0-9_]{1,32}$/i.test(username)&&new RegExp('(^|[^a-z0-9_])@'+word(username)+'(?![a-z0-9_])','i').test(text))return true;
 if(rules.nameEnabled){
  const normalized=lower.replace(/\s+/gu,' ');
  const isWord=ch=>!!ch&&/[\p{L}\p{N}_]/u.test(ch);
  for(const name of names){
   let at=normalized.indexOf(name);
   while(at>=0){
    if(!isWord(normalized[at-1])&&!isWord(normalized[at+name.length]))return true;
    at=normalized.indexOf(name,at+1);
   }
  }
 }
 if(rules.reply){const original=replyOriginal(c);if(original&&outgoing(original))return true;}
 if(rules.greeting&&/^(привет|здравствуйте|доброе утро|добрый день|добрый вечер|всем привет|привет всем|спокойной ночи|доброй ночи|сладких снов|спасибо|благодарю|до встречи|до свидания)([!,.\s]|$)/iu.test(text))return true;
 return !!rules.conversation||!!rules.question&&(/\?$/.test(text)||/^(ребята[,! ]+)?(подскажите|как|почему|что делать|помогите)([\s,!:]|$)/iu.test(text));
}
const SHORT_LOCAL_NOTICE="AI: Хочешь со мной общаться? Я ИИ. Переписка сохраняется до удаления. Напиши «Да» или «Нет». «Отменить» — прекратить общение и удалить память.";
const GROUP_NOTICE="🤖 Иван Амен AI · Автоответчик. Разрешаешь локальному ИИ обрабатывать твои новые текстовые сообщения в этом топике и отвечать здесь? Ответь на это сообщение «Да». Согласие на текущий сеанс. Для отказа напиши «Отключить ответы ИИ». Не отправляй чужие данные и секреты.",PRIVATE_NOTICE="🤖 Иван Амен AI · Автоответчик. Привет! Я автоматический помощник. Если разрешаешь локальному ИИ обрабатывать твои новые текстовые сообщения и отвечать без записи переписки в Amen, напиши «Да». Согласие на текущий сеанс. Для отказа напиши «Отключить ответы ИИ».";
function noticeKeyText(s){return String(s||'').normalize('NFC').replace(/[\s\u200b-\u200f\u2060\ufeff]/gu,'');}
function matchesNotice(b,kind,custom=''){
 const text=noticeKeyText(messageText(b));
 return !!text&&(text===noticeKeyText(custom||(kind==='group'?GROUP_NOTICE:PRIVATE_NOTICE))||(!custom&&text===noticeKeyText(SHORT_LOCAL_NOTICE)));
}
function findNotice(c,kind,custom='',since=0){
 const found=chatBubbles(c).filter(b=>outgoing(b)&&Number(b.dataset.timestamp)>=since&&matchesNotice(b,kind,custom)).sort((a,b)=>a.dataset.mid.length-b.dataset.mid.length||a.dataset.mid.localeCompare(b.dataset.mid)).pop();
 return found?{mid:found.dataset.mid,stamp:Number(found.dataset.timestamp)}:null;
}
function exactNotice(c,kind,custom='',noticeRef='',noticeStamp=0,since=0){
 const matches=b=>Number(b.dataset.timestamp)>=since&&matchesNotice(b,kind,custom);
 const linked=!!c.bubble?.dataset.replyToMid;
 if(linked){
  const peer=c.bubble.dataset.replyToPeerId;if(peer&&peer!==c.target.peer)return false;
  const original=replyOriginal(c);
  if(original)return outgoing(original)&&matches(original);
  return (!since||noticeStamp>=since)&&sameMessageId(c,noticeRef,c.bubble.dataset.replyToMid)&&before(noticeRef,c.mid);
 }
 // An unquoted yes/no is valid only following a real, recent invitation in this exact chat.
 const stamp=Number(c.stamp);
 const previous=chatBubbles(c).filter(b=>outgoing(b)&&before(b.dataset.mid,c.mid)&&Number(b.dataset.timestamp)<=stamp&&stamp-Number(b.dataset.timestamp)<=3600)
  .sort((a,b)=>a.dataset.mid.length-b.dataset.mid.length||a.dataset.mid.localeCompare(b.dataset.mid)).reverse();
 if(kind==='private'&&previous.length)return matches(previous[0]);
 if(previous.some(matches))return true;
 // A plain yes can refer to an observed invitation that Telegram has scrolled out of its DOM.
 const sent=Number(noticeStamp);
 return positive(noticeRef)&&before(noticeRef,c.mid)&&Number.isSafeInteger(sent)&&sent>0&&sent>=since&&stamp>=sent&&stamp-sent<=3600;
}
function hasOwnAttachment(b){
 const selector='.bubble-name-forwarded,.attachment,.media-container,.poll,.document,.webpage';
 const matches=Array.from(b.querySelectorAll(selector));
 if(matches.length)return matches.some(e=>!e.closest?.('.reply,.quote-text,.reply-quote'));
 const node=b.querySelector(selector);return !!node&&!node.closest?.('.reply,.quote-text,.reply-quote');
}
function scmHelp(text,followup=false){
 const t=text.toLowerCase().replace(/ё/g,'е').trim();
 const question=/(как|помог|подскаж|не могу|не получ|не понима|не понял|не работает|где|почему|что делать|что нужно|сколько|можно ли|куда|кто знает|нужна помощь)/u.test(t);
 const domain=/(scm|ссм|бот[а-ы]?|сбор[а-ы]?|ебал|гостев|гость|дилер|спонсор|чек|билет|админ|разбан|\/party|\/пати)/u.test(t);
 const topic=/(чек|квитанц|оплат|гост|пропуск|ебал|регистрац|ник|тег|статус|билет|докуп|дилер|профил|отмен|баланс|запис|участ|сбор|спонсор|админ|разбан|бан|выговор)/u.test(t);
 if(!(question&&domain)&&!(followup&&topic))return '';
 if(/разбан|забан|блокиров|выговор|админ|модератор|возврат денег|вернуть деньги|начисл|снять штраф|подтвердите|не подтверд|проверить чек|перенесите|перенести меня/u.test(t))return 'admin';
 if(/чек|квитанц|подтверждени.*оплат/u.test(t))return 'receipt';
 if(/гост|пропуск|ебал/u.test(t))return 'guest';
 if(/регистрац|ник|тег/u.test(t))return 'register';
 if(/провер|статус|\/party|\/пати/u.test(t))return 'status';
 if(/билет|докуп|дилер/u.test(t))return 'ticket';
 if(/профил|отмен|баланс/u.test(t))return 'profile';
 if(/запис|участ|сбор|спонсор/u.test(t))return 'party';
 if(/поддержк|ошибк|сбой/u.test(t))return 'support';
 return 'start';
}
function senderLabel(c){
 const b=c.bubble;if(!b)return '';
 const name=Array.from(b.querySelectorAll('.name[data-peer-id]')).find(e=>e.dataset?.peerId===groupSender(c)&&!e.closest?.('.reply,.quote-text,.reply-quote,.message'));
 return String(name?.textContent||'').replace(/[\r\n\u0000-\u001f]/g,' ').trim().slice(0,64);
}
function sharedQuote(c,group){
 const original=replyOriginal(c);
 if(!original||outgoing(original)||original.matches('.forwarded,.service,.is-error')||hasOwnAttachment(original))return '';
 const row={...c,bubble:original,mid:original.dataset.mid,stamp:original.dataset.timestamp};
 const id=groupSender(row);
 if(ignoredSender(row,group)||!id||!group?.archiveMembers?.includes(id)||group.cloudNotice&&!group.cloudMembers?.includes(id))return '';
 return (senderLabel(row)||'Участник '+id.slice(-4))+': '+messageText(original).slice(0,400);
}
function manualNormalize(s){return String(s||'').toLowerCase().replace(/ё/g,'е').replace(/[^\p{L}\p{N}]+/gu,' ').trim();}
function askToChat(text){
 return /^(?:(?:а|ну|слушай|подскажи)[, ]+)*(?:как(?: же| вот| мне| можно)* (?:с тобой )?(?:пообщаться|общаться|поговорить|начать общение)(?: с тобой)?|(?:можно|хочу|давай) (?:с тобой )?(?:пообщаться|общаться|поговорить)(?: с тобой)?|хочу присоединиться|как подключить общение)$/iu.test(text.trim().replace(/[?!.,…]+$/u,'').trim());
}
// Read only the incoming message's own already-rendered visual attachment.
function ownVisual(c){
 const b=c.bubble;
 if(!b||!b.classList.contains('is-in')||b.matches('.forwarded,.service,.is-out,.is-outgoing,.is-error,.is-protected,.is-ephemeral,.is-spoiler')||b.querySelector('.bubble-name-forwarded,.spoiler-overlay,.media-spoiler,.is-ephemeral,.media-view-once,.document,.poll,.webpage'))return null;
 const matches=Array.from(b.querySelectorAll('.attachment img,.attachment video,.attachment canvas,.media-container img,.media-container video,.media-container canvas,.sticker img,.sticker canvas,.sticker video'));
 const candidates=matches.filter(e=>e.isConnected&&e.closest?.('.bubble')===b&&!e.closest?.('.reply,.quote-text,.reply-quote,.avatar,.reactions,.spoiler,.spoiler-container,.time')&&((e.tagName==='IMG'&&e.naturalWidth>=32&&e.naturalHeight>=32)||(e.tagName==='VIDEO'&&e.videoWidth>=32&&e.videoHeight>=32)||(e.tagName==='CANVAS'&&e.width>=32&&e.height>=32)));
 if(candidates.length!==1)return null;
 const element=candidates[0];
 const kind=element.closest('.sticker,.sticker-wrapper')?'sticker':element.tagName==='VIDEO'?'gif':element.tagName==='CANVAS'?'animation':/\.gif(?:$|\?)/i.test(element.currentSrc||'')?'gif':'photo';
 return {element,kind};
}
function visualCommand(c,visual){
 const sender=positive(c.target.peer)&&!c.target.topic?'private':groupSender(c);
 if(!sender||!visual)return '';
 return '@media:'+sender+':'+visual.kind+':'+messageText(c.bubble).slice(0,450);
}
function mediaRead(expected){
 const c=verified(expected,false);
 if(!c||!expected.command.startsWith('@media:'))return {status:'changed'};
 const visual=ownVisual(c);
 if(!visual)return {status:'unavailable'};
 const e=visual.element;
 if(!visible(e)){c.bubble.scrollIntoView?.({block:'center',behavior:'auto'});return {status:'loading'};}
 const width=e.videoWidth||e.naturalWidth||e.width,height=e.videoHeight||e.naturalHeight||e.height;
 if(!width||!height||e.tagName==='VIDEO'&&e.readyState<2)return {status:'loading'};
 try{
  const scale=Math.min(1,1000/Math.max(width,height));
  const canvas=document.createElement('canvas');
  canvas.width=Math.max(1,Math.round(width*scale));canvas.height=Math.max(1,Math.round(height*scale));
  const ctx=canvas.getContext('2d');if(!ctx)return {status:'unavailable'};
  ctx.fillStyle='#ffffff';ctx.fillRect(0,0,canvas.width,canvas.height);ctx.drawImage(e,0,0,canvas.width,canvas.height);
  const frame=canvas.toDataURL('image/jpeg',.78);
  canvas.width=0;canvas.height=0;
  if(!frame.startsWith('data:image/jpeg;base64,')||frame.length>1500000)return {status:'unavailable'};
  return {status:'ready',frame,kind:visual.kind};
 }catch{return {status:'unavailable'};}
}
function documentCommand(c){
 const b=c.bubble;
 if(!b||!b.classList.contains('is-in')||b.matches('.forwarded,.service,.is-out,.is-outgoing,.is-error,.no-forwards,.is-protected,.is-ephemeral,.is-spoiler,.is-multiple-documents')||b.closest?.('.no-forwards,.is-protected')||b.querySelector('.bubble-name-forwarded,.spoiler-overlay,.media-spoiler,.media-view-once'))return '';
 const docs=Array.from(b.querySelectorAll('.document')).filter(e=>e.closest?.('.bubble')===b&&!e.closest?.('.reply,.quote-text,.reply-quote'));
 if(docs.length!==1)return '';
 const name=one(docs[0],'.document-name');
 const filename=String(name?.textContent||'').trim();
 if(filename.length>160||!/\.(txt|docx|xlsx|pptx)$/i.test(filename)||/[\\/\x00-\x1f\x7f]/.test(filename))return '';
 const bodies=Array.from(b.querySelectorAll('.bubble-content > .message'));
 if(bodies.length!==1)return '';
 const copy=bodies[0].cloneNode(true);
 copy.querySelectorAll('.document,.document-wrapper,.document-container,.time,.clearfix,reactions-element,.message-time,.reply,.quote-text').forEach(e=>e.remove());
 const caption=String(copy.textContent||'').trim();
 const match=caption.match(/^\/amen_doc\s+([\s\S]+)$/);
 if(!match||!match[1].trim()||match[1].trim().length>500)return '';
 const sender=positive(c.target.peer)&&!c.target.topic?'private':groupSender(c);
 if(!sender)return '';
 return '@document:'+sender+':'+JSON.stringify({name:filename,question:match[1].trim()});
}
function documentVerify(expected){
 const c=current(expected?.mid);
 if(!c||!expected||c.target.peer!==expected.peer||c.target.topic!==expected.topic||c.target.route!==expected.route||c.target.title!==expected.title||c.mid!==expected.mid||ignoredSender(c,null))return 'target-changed';
 return expected.command?.startsWith('@document:')&&documentCommand(c)===expected.command?'verified':'target-changed';
}
function command(c,allowAi,ordinary=false,allowVoice=false,group=null){
 const b=c.bubble;
 const privateChat=positive(c.target.peer)&&!c.target.topic;
 if(ignoredSender(c,group))return '';
 if(allowAi&&allowVoice&&privateChat&&voiceRow(c))return '@voice';
 if(!b||!b.classList.contains('is-in')||b.matches('.forwarded,.service,.is-out,.is-outgoing,.is-error'))return '';
 if(hasOwnAttachment(b)||ownVisual(c)){
  if(!allowAi||!group)return '';
  if(group.documentEnabled&&(privateChat?ordinary:group.enabled&&group.members?.includes(groupSender(c)))){
   const request=documentCommand(c);if(request)return request;
  }
  if(privateChat&&!ordinary&&group.privateInvite)return '@private-invite';
  if(!group.mediaEnabled)return '';
  const visual=ownVisual(c);
  if(!visual)return '';
  if(privateChat)return ordinary&&group.mediaGranted?visualCommand(c,visual):'';
  const sender=groupSender(c);
  if(!group.enabled||!sender||!group.members?.includes(sender)||!group.mediaMembers?.includes(sender))return '';
  return groupAddress(c,messageText(b),group)?visualCommand(c,visual):'';
 }
 if(!privateChat&&!group&&(b.matches('.is-reply')||b.querySelector('.reply')))return '';
 if(allowAi&&privateChat&&!ordinary&&group?.privateInvite&&!group.noticeRef&&!chatBubbles(c).some(e=>outgoing(e)&&before(e.dataset.mid,c.mid)))return '@private-invite';
 const text=messageText(b);
 const natural=text.toLowerCase().replace(/[.!…]+$/u,'').trim();
 if(allowAi&&privateChat&&!ordinary&&group?.privateInvite&&askToChat(natural))return '@private-invite';
 if(allowAi&&privateChat&&['согласен на локальные ответы ии','согласна на локальные ответы ии','согласен на ответы ии','согласна на ответы ии'].includes(natural))return '/amen_ai_chat';
 if(allowAi&&privateChat&&ordinary&&natural==='отмена')return '/amen_revoke';
 if(allowAi&&privateChat&&['отключить ответы ии','отключить ии','отключить','отменить','не хочу с тобой общаться','не хочу общаться'].includes(natural)&&(ordinary||group?.cloudGranted||natural!=='отключить'||exactNotice(c,'private',group?.cloudNotice||'',group?.noticeRef,group?.noticeStamp,group?.noticeSince||0)))return '/amen_revoke';
 if(allowAi&&privateChat&&group?.cloudNotice&&['да','нет','отмена'].includes(natural)&&(!group.cloudGranted||!!b.dataset.replyToMid)&&exactNotice(c,'private',group.cloudNotice,group.noticeRef,group.noticeStamp,group.noticeSince||0))return natural==='да'?'/amen_cloud_chat':'/amen_revoke';
 if(allowAi&&privateChat&&['да','нет','отмена'].includes(natural)&&(!ordinary||!!b.dataset.replyToMid)&&exactNotice(c,'private','',group?.cloudNotice?'':group?.noticeRef,group?.cloudNotice?0:group?.noticeStamp,group?.noticeSince||0))return natural==='да'?'/amen_ai_chat':'/amen_revoke';
 if(allowAi&&privateChat&&!ordinary&&group?.privateInvite)return '@private-invite';
 if(allowAi&&!privateChat&&group){
  const sender=groupSender(c);
  if(sender){
   if(['согласен на локальные ответы ии','согласна на локальные ответы ии','согласен на ответы ии','согласна на ответы ии'].includes(natural))return '@join:'+sender;
   if(natural==='отмена'&&(group.members?.includes(sender)||group.verify))return '@leave:'+sender;
   if(['отключить ответы ии','отключить ии','отключить','отменить','не хочу с тобой общаться','не хочу общаться'].includes(natural)&&(natural!=='отключить'||group.members?.includes(sender)||group.verify||exactNotice(c,'group',group.cloudNotice||'',group.noticeRef,group.noticeStamp,group.noticeSince||0)))return '@leave:'+sender;
   if(group.enabled&&(askToChat(natural)||(group.members?.includes(sender)||group.verify)&&/(мож(ем|но)|давай|давайте).*(присоедин|добав|приглас).*(человек|участник|бесед|разговор)/u.test(natural)))return '@invite:'+sender;
   if(group.enabled&&group.cloudNotice&&['да','нет','отмена'].includes(natural)&&(group.verifyJoin||!group.cloudMembers?.includes(sender)||!!b.dataset.replyToMid)&&exactNotice(c,'group',group.cloudNotice,group.noticeRef,group.noticeStamp,group.noticeSince||0))return (natural==='да'?'@joincloud:':'@leave:')+sender;
   if(group.enabled&&['да','нет','отмена'].includes(natural)&&exactNotice(c,'group','',group.cloudNotice?'':group.noticeRef,group.cloudNotice?0:group.noticeStamp,group.noticeSince||0)&&(group.verifyJoin||!group.members?.includes(sender)||!!b.dataset.replyToMid))return (natural==='да'?'@join:':'@leave:')+sender;
   if(!group.declined?.includes(sender)&&text.length<=500){
    const norm=manualNormalize(text);
    const rule=group.manualRules?.find(r=>norm&&r.questions?.includes(norm)&&/^[a-zA-Z0-9.-]+$/.test(r.id));
    if(rule)return '@manual:'+sender+':'+rule.id+':'+text;
    if(group.scmHelp&&(group.scmPublic!==false||group.members?.includes(sender))){const topic=scmHelp(text,group.scmFollowup?.includes(sender));if(topic)return '@scm:'+sender+':'+topic;}
   }
   if(group.enabled&&Array.isArray(group.members)&&group.members.includes(sender)&&text&&!text.startsWith('/')&&text.length<=500&&(group.verify||natural.startsWith("разрешаю передавать мои новые сообщения в ")||groupAddress(c,text,group)))return '@group:'+sender+':'+text;
  }
 }
 if(text==='/amen_ai')return text;
 if(allowAi&&privateChat&&['/amen_ai_chat','/amen_ai_dialog','/amen_ai_voice','/amen_revoke'].includes(text))return text;
 if(allowAi&&((text.startsWith('/amen_ai_agree_local ')&&text.length<=521)||(text.startsWith('/amen_ai_yes ')&&text.length<=514)))return text;
 if(allowAi&&ordinary&&privateChat&&text&&!text.startsWith('/')&&text.length<=500)return '@text:'+text;
 return '';
}
// Read only message metadata until the current run's cursor is reached.
function catchUp(expected,after,armedAt){
 const c=destination();
 if(!c||!expected||c.target.peer!==expected.peer||c.target.topic!==expected.topic||c.target.route!==expected.route||c.target.title!==expected.title)return 'changed';
 if(composerGuard(c)||c.input.textContent.trim()||c.input.querySelector('img,video,svg,[data-document-id]'))return 'blocked';
 if(!/^\d+$/.test(after)||!Number.isSafeInteger(armedAt))return 'blocked';
 const rows=chatBubbles(c).sort((a,b)=>a.dataset.mid.length-b.dataset.mid.length||a.dataset.mid.localeCompare(b.dataset.mid));
 if(!rows.length)return 'unavailable';
 const oldest=rows[0],stamp=Number(oldest.dataset.timestamp)*1000;
 if(!before(after,oldest.dataset.mid)||stamp<=Math.max(armedAt,Date.now()-300000))return 'covered';
 const scrolls=Array.from(c.chat.querySelectorAll('.bubbles .scrollable,.bubbles.scrollable')).filter(e=>visible(e)&&typeof e.scrollBy==='function'&&e.scrollHeight>e.clientHeight+1);
 if(scrolls.length!==1)return 'unavailable';
 const scroll=scrolls[0];scroll.scrollBy({top:-Math.max(200,Math.round(scroll.clientHeight*.85)),behavior:'auto'});
 return 'loading';
}
function alreadyAnswered(c,row){
 return chatBubbles(c).some(b=>outgoing(b)&&before(row.mid,b.dataset.mid)&&sameMessageId(c,row.mid,b.dataset.replyToMid)&&(!b.dataset.replyToPeerId||b.dataset.replyToPeerId===c.target.peer));
}
function snapshot(expected,after,armedAt,allowAi,ordinary=false,allowVoice=false,group=null){
 const c=current();
 if(!c)return null;
 const kind=c.target.peer.startsWith('-')?'group':'private';
 const observed=group?findNotice(c,kind,group.cloudNotice||'',group.noticeSince||0):null;
 if(observed&&(!group.noticeRef||before(group.noticeRef,observed.mid)||observed.mid===group.noticeRef&&!group.noticeStamp))group={...group,noticeRef:observed.mid,noticeStamp:observed.stamp};
 const result=(row,cmd,pending=false)=>({target:row.target,mid:row.mid,stamp:row.stamp,command:cmd,cloudNotice:group?.cloudNotice||'',noticeRef:group?.noticeRef||'',noticeStamp:group?.noticeStamp||0,noticeSince:group?.noticeSince||0,pending,
  replyRequired:directGroupReply(row,cmd),
  senderName:cmd.startsWith('@group:')||cmd.startsWith('@media:')?senderLabel(row):'',
  quoted:cmd.startsWith('@group:')?sharedQuote(row,group):'',
  archiveConsent:(cmd.startsWith('@join:')||cmd==='/amen_ai_chat')&&exactNotice(row,kind,SHORT_LOCAL_NOTICE,group?.cloudNotice?'':group?.noticeRef,group?.cloudNotice?0:group?.noticeStamp,group?.noticeSince||0)
 });
 if(!expected||c.target.peer!==expected.peer||c.target.topic!==expected.topic||c.target.route!==expected.route||c.target.title!==expected.title||!/^\d+$/.test(after))return result(c,'');
 const now=Date.now();
 const candidates=chatBubbles(c).filter(b=>{
  const stamp=Number(b.dataset.timestamp)*1000;
  return before(after,b.dataset.mid)&&Number.isSafeInteger(stamp)&&stamp>=armedAt&&stamp<=now+1000&&now-stamp<=300000;
 }).sort((a,b)=>a.dataset.mid.length-b.dataset.mid.length||a.dataset.mid.localeCompare(b.dataset.mid));
 let last=c;
 for(const bubble of candidates){
  const row={...c,bubble,mid:bubble.dataset.mid,stamp:bubble.dataset.timestamp};last=row;
  if(alreadyAnswered(c,row))continue;
  if(ignoredSender(row,group)){const bot=botIdentity(row);if(bot)return {...result(row,''),observedBotId:bot};continue;}
  const cmd=command(row,allowAi,ordinary,allowVoice,group);
  if(cmd)return result(row,cmd);
  const text=messageText(bubble).toLowerCase().replace(/[.!…]+$/u,'').trim();
  const linked=bubble.dataset.replyToMid;
  const candidate=allowAi&&group&&bubble.classList.contains('is-in')&&!bubble.matches('.forwarded,.service,.is-error')&&['да','нет','отмена'].includes(text)&&
   (group.noticeRef&&(linked?sameMessageId(c,group.noticeRef,linked):!group.cloudGranted)||exactNotice(row,kind,group.cloudNotice||'',group.noticeRef,group.noticeStamp,group.noticeSince||0));
  if(candidate&&now-Number(row.stamp)*1000<12000)return result({...row,mid:after,stamp:'0'},'',true);
 }
 return result(last,'');
}
const TEST_TEXT='Amen AI · Проверка связи: автоответчик подключён.';
function verified(expected,test){
 const c=test?destination():current(expected?.mid);
 if(!c||!expected||c.target.peer!==expected.peer||c.target.topic!==expected.topic||c.target.route!==expected.route||c.target.title!==expected.title)return null;
 if(!test){
  if(c.mid!==expected.mid||!expected.command||ignoredSender(c,null))return null;
  if(expected.command.startsWith('@media:'))return visualCommand(c,ownVisual(c))===expected.command?c:null;
  if(expected.command.startsWith('@manual:')){
   const m=expected.command.match(/^@manual:([1-9][0-9]{0,18}):([a-zA-Z0-9.-]+):([\s\S]+)$/);
   if(!m||!c.target.peer.startsWith('-')||!c.bubble||!c.bubble.classList.contains('is-in')||c.bubble.matches('.forwarded,.service,.is-out,.is-outgoing,.is-error')||hasOwnAttachment(c.bubble)||groupSender(c)!==m[1]||messageText(c.bubble)!==m[3])return null;
   return c;
  }
  const groupMatch=expected.command.match(/^@(?:group|join|joincloud|leave|scm|invite):([1-9][0-9]{0,18})(?::|$)/);
  const group=groupMatch?{enabled:true,scmHelp:expected.command.startsWith('@scm:'),scmFollowup:expected.command.startsWith('@scm:')?[groupMatch[1]]:[],members:[groupMatch[1]],cloudMembers:[groupMatch[1]],verify:true,verifyJoin:!expected.command.startsWith('@group:'),cloudNotice:expected.cloudNotice||'',noticeRef:expected.noticeRef||'',noticeStamp:expected.noticeStamp||0,noticeSince:expected.noticeSince||0}:{privateInvite:expected.command==='@private-invite',cloudGranted:expected.command.startsWith('@text:'),cloudNotice:expected.cloudNotice||'',noticeRef:expected.noticeRef||'',noticeStamp:expected.noticeStamp||0,noticeSince:expected.noticeSince||0};
  if(command(c,true,expected.command.startsWith('@text:'),expected.command==='@voice',group)!==expected.command)return null;
 }
 return c;
}
function wantsReply(expected){return expected?.replyRequired===true;}
function directGroupReply(row,cmd){
 if(cmd.startsWith('@media:'))return row.target.peer.startsWith('-');
 if(!cmd.startsWith('@group:'))return false;
 const original=replyOriginal(row);
 if(original&&outgoing(original))return true;
 return !/^(?:всем|ребята|друзья|народ|коллеги)(?:[,\s!:]|$)/iu.test(cmd.split(':').slice(2).join(':').trim());
}
let replyIntent=null;
function matchingReply(c,expected){
 if(!replyIntent||replyIntent.mid!==expected.mid||replyIntent.peer!==c.target.peer||replyIntent.topic!==c.target.topic||replyIntent.input!==c.input||replyIntent.interfered)return false;
 const helper=one(c.chat,'.reply-wrapper-content .reply');
 const icon=one(c.chat,'.reply-wrapper-content .reply-icon');
 if(!helper||!icon||!icon.classList.contains('reply')||!c.chat.classList.contains('is-helper-active'))return false;
 const declared=helper.dataset?.mid||helper.dataset?.replyToMid;
 if(declared&&!sameMessageId(c,declared,expected.mid))return false;
 const sender=groupSender(c);
 if(!sender||sender!==replyIntent.sender)return false;
 const title=helper.querySelector('.reply-title .peer-title[data-peer-id]');
 if(!title||title.dataset.peerId!==sender)return false;
 const subtitle=helper.querySelector('.reply-subtitle');
 const original=normalize(messageText(c.bubble));
 if(expected.command?.startsWith('@media:')&&!original){if(!declared)return false;}else if(!original||!subtitle||normalize(subtitle.textContent)!==original)return false;
 // Web K's current reply helper does not expose a message ID on every version.
 // A unique exact sender/text pair plus the transaction's selected bubble is required.
 if(!declared&&chatBubbles(c).some(b=>b!==c.bubble&&groupSender({...c,bubble:b})===sender&&normalize(messageText(b))===original))return false;
 return true;
}
function openReply(expected){
 const c=verified(expected,false);
 if(!c||!wantsReply(expected))return 'target-changed';
 if(replyIntent&&matchingReply(c,expected))return 'reply-ready';
 if(composerGuard(c)||c.input.textContent.trim()||c.input.querySelector('img,video,svg,[data-document-id]'))return 'reply-unavailable';
 const sender=groupSender(c);
 if(!sender||!c.bubble||!visible(c.bubble)||typeof c.bubble.dispatchEvent!=='function'||typeof c.bubble.getBoundingClientRect!=='function')return 'reply-unavailable';
 const r=c.bubble.getBoundingClientRect();
 const x=r.left+r.width/2,y=r.top+r.height/2;
 replyIntent={mid:expected.mid,peer:c.target.peer,topic:c.target.topic,sender,input:c.input,interfered:false,stage:'menu'};
 const entry=replyIntent;
 document.addEventListener?.('pointerdown',e=>{if(e.isTrusted)entry.interfered=true;},{once:true,capture:true});
 document.addEventListener?.('keydown',e=>{if(e.isTrusted)entry.interfered=true;},{once:true,capture:true});
 c.bubble.dispatchEvent(new MouseEvent('contextmenu',{bubbles:true,cancelable:true,view:window,button:2,clientX:x,clientY:y}));
 return 'reply-pending';
}
function replyState(expected){
 const c=verified(expected,false);
 if(!c||!replyIntent||replyIntent.mid!==expected.mid||replyIntent.peer!==c.target.peer||replyIntent.topic!==c.target.topic||replyIntent.interfered)return 'reply-unavailable';
 if(matchingReply(c,expected))return 'reply-ready';
 if(c.chat.classList.contains('is-helper-active'))return 'reply-mismatch';
 if(replyIntent.stage==='menu'){
  const menu=one(document,'#bubble-contextmenu.active');
  if(menu){
   const entries=Array.from(menu.querySelectorAll('.btn-menu-item')).filter(e=>visible(e)&&e.querySelector('.tgico-reply')&&!e.querySelector('.tgico-replyquote'));
   if(entries.length!==1)return 'reply-unavailable';
   replyIntent.stage='selected';activateSend(entries[0]);
  }
 }
 return 'reply-pending';
}
function composerGuard(c,expected=null){
 if(!personalSender(c.chat))return 'sender-not-personal';
 if(c.chat.classList?.contains('is-helper-active')&&!(wantsReply(expected)&&matchingReply(c,expected)))return 'unsafe-composer';
 if(wantsReply(expected)&&!matchingReply(c,expected))return 'reply-mismatch';
 if(c.chat.querySelector('.btn-send.has-ai-send-style,.btn-send.edit,.btn-send.forward,.btn-send.schedule,.btn-send.is-applying-ai-send-style'))return 'unsafe-composer';
 if(Array.from(document.querySelectorAll('.popup,.modal,.btn-send-stars-badge')).some(visible))return 'confirmation-required';
 return '';
}
// Compare visible text after Telegram's whitespace/emoji conversion, not the editor HTML.
const normalize=s=>String(s||'').normalize('NFC').replace(/[\u200b\u200e\u200f\u2060\ufeff\ufe0e\ufe0f]/gu,'').replace(/\s+/gu,' ').trim();
function draftMatches(input,answer){
 if(input.querySelector('video,svg,[data-document-id]'))return false;
 const imgs=Array.from(input.querySelectorAll('img'));
 if(imgs.some(i=>!i.alt||! /[\p{Extended_Pictographic}\p{Regional_Indicator}\u20e3]/u.test(i.alt)||/[\p{L}\s]/u.test(i.alt)))return false;
 if(!imgs.length)return normalize(input.innerText||input.textContent||'')===normalize(answer);
 const walk=n=>{
  if(n.nodeType===3)return n.nodeValue||'';
  if(n.nodeName==='IMG')return n.alt||'';
  if(n.nodeName==='BR')return '\n';
  const text=Array.from(n.childNodes||[]).map(walk).join('');
  return /^(DIV|P|LI)$/.test(n.nodeName||'')?text+'\n':text;
 };
 return normalize(Array.from(input.childNodes||[]).map(walk).join(''))===normalize(answer);
}
let owned=null;
function rememberDraft(c,answer){
 owned={input:c.input,target:c.target,answer,edited:false,attempted:false};
 const entry=owned;
 c.input.addEventListener?.('beforeinput',e=>{if(e.isTrusted)entry.edited=true;},{once:true});
}
function recoverDraft(expected,answer,notice=false){
 const c=destination();
 if(!c||!owned||owned.input!==c.input||owned.edited||owned.attempted||owned.answer!==answer||c.target.peer!==expected.peer||c.target.topic!==expected.topic||c.target.route!==expected.route||c.target.title!==expected.title||composerGuard(c)||!draftMatches(c.input,answer))return 'protected';
 if(typeof document.createRange!=='function'||typeof window.getSelection!=='function')return 'protected';
 const sel=window.getSelection();if(!sel)return 'protected';
 c.input.focus();const range=document.createRange();range.selectNodeContents(c.input);sel.removeAllRanges();sel.addRange(range);
 const done=document.execCommand('delete',false,null);owned=null;
 return done&&!normalize(c.input.innerText||c.input.textContent||'')&&!c.input.querySelector('img,video,svg,[data-document-id]')?'cleared':'protected';
}
function activateSend(button){
 // Telegram Web K attachClickEvent selects mousedown on touch-capable clients,
 // click on desktop. Never fire both events for a single message.
 const touch=typeof window!=='undefined'&&('ontouchstart' in window||(window.DocumentTouch&&document instanceof window.DocumentTouch));
 if(touch){
  const r=button.getBoundingClientRect();
  button.dispatchEvent(new MouseEvent('mousedown',{bubbles:true,cancelable:true,view:window,button:0,buttons:1,clientX:r.left+r.width/2,clientY:r.top+r.height/2}));
 }else button.click();
}
function confirmSent(expected,answer,notice=false){
  const c=destination();
 if(!c||!expected||c.target.peer!==expected.peer||c.target.topic!==expected.topic||c.target.route!==expected.route||c.target.title!==expected.title)return 'changed';
 if(!expected.mid||!/^\d+$/.test(expected.mid))return 'unconfirmed';
 if(notice&&!answer)answer=SHORT_LOCAL_NOTICE;
 const later=b=>b.dataset.mid.length>expected.mid.length||(b.dataset.mid.length===expected.mid.length&&b.dataset.mid>expected.mid);
 const bubbles=Array.from(c.chat.querySelectorAll('.bubble[data-mid][data-peer-id][data-timestamp]')).filter(b=>b.isConnected&&b.dataset.peerId===c.target.peer&&positive(b.dataset.mid)&&later(b)&&(b.classList.contains('is-out')||b.classList.contains('is-outgoing'))&&!b.matches('.is-error,.forwarded,.service'));
 for(const b of bubbles){
  if(!notice&&wantsReply(expected)&&(!sameMessageId(c,expected.mid,b.dataset.replyToMid)||b.dataset.replyToPeerId&&b.dataset.replyToPeerId!==expected.peer))continue;
  const bodies=Array.from(b.querySelectorAll('.bubble-content > .message'));
   if(bodies.length!==1)continue;
   const copy=bodies[0].cloneNode(true);
  copy.querySelectorAll('.time,.clearfix,reactions-element,.message-time,.spoiler-overlay,.reply,.quote-text').forEach(e=>e.remove());
  copy.querySelectorAll('img[alt]').forEach(e=>e.replaceWith(e.alt));
   if(notice?noticeKeyText(copy.textContent||'')===noticeKeyText(answer):normalize(copy.textContent||'')===normalize(answer))return 'observed';
 }
 return 'pending';
}
function afterSend(expected){
 const c=destination();
 if(!c||!expected||c.target.peer!==expected.peer||c.target.topic!==expected.topic||c.target.route!==expected.route||c.target.title!==expected.title)return 'changed';
 if(composerGuard(c)||c.input.querySelector('img,video,svg,[data-document-id]')||normalize(c.input.innerText||c.input.textContent||''))return 'blocked';
 return 'ready';
}
function prepareNotice(expected,answer=SHORT_LOCAL_NOTICE){
 if(!answer)answer=SHORT_LOCAL_NOTICE;
 if(typeof answer!=='string'||answer.length>1000)return 'invalid-answer';
 const c=destination();
 if(!c||!expected||!expected.peer.startsWith('-')||c.target.peer!==expected.peer||c.target.topic!==expected.topic||c.target.route!==expected.route||c.target.title!==expected.title)return 'target-changed';
 const guard=composerGuard(c);if(guard)return guard;
 if(c.input.textContent.trim()||c.input.querySelector('img,video,svg,[data-document-id]'))return 'draft-exists';
 c.input.focus();
 if(!document.execCommand('insertText',false,answer))return 'draft-not-inserted';rememberDraft(c,answer);return 'prepared';
}
function commitNotice(expected,answer=SHORT_LOCAL_NOTICE){
 if(!answer)answer=SHORT_LOCAL_NOTICE;
 const c=destination();
 if(!c||!expected||!expected.peer.startsWith('-')||c.target.peer!==expected.peer||c.target.topic!==expected.topic||c.target.route!==expected.route||c.target.title!==expected.title)return 'draft-only';
 if(composerGuard(c)||!draftMatches(c.input,answer)||owned?.edited)return 'draft-only';
 const button=one(c.chat,'.btn-send.send:not(.has-ai-send-style)');
 if(!button||button.disabled||button.getAttribute('aria-disabled')==='true')return 'send-not-ready';
 if(owned?.attempted)return 'unconfirmed-send';
 if(owned)owned.attempted=true;activateSend(button);return 'submitted';
}
function prepare(expected,answer,test=false){
 const c=verified(expected,test);
 if(!c)return 'target-changed';
 if(test)answer=TEST_TEXT;
 if(typeof answer!=='string'||!answer.trim()||answer.length>4096)return 'invalid-answer';
 const guard=composerGuard(c,test?null:expected);if(guard)return guard;
 if(c.input.textContent.trim()||c.input.querySelector('img,video,svg,[data-document-id]'))return 'draft-exists';
 c.input.focus();
 if(!document.execCommand('insertText',false,answer))return 'draft-not-inserted';
 rememberDraft(c,answer);return 'prepared';
}
function commit(expected,answer,test=false){
 const c=verified(expected,test);
 if(!c)return 'draft-only';
 if(test)answer=TEST_TEXT;
 if(composerGuard(c,test?null:expected)||!draftMatches(c.input,answer)||owned?.edited)return 'draft-only';
 const button=one(c.chat,'.btn-send.send:not(.has-ai-send-style)');
 if(!button||button.disabled||button.getAttribute('aria-disabled')==='true')return 'send-not-ready';
 if(owned?.attempted)return 'unconfirmed-send';
 if(owned)owned.attempted=true;activateSend(button);return 'submitted';
}
// Synchronous wrapper for existing smoke tests. Android uses the two stages.
function send(expected,answer){const state=prepare(expected,answer);return state==='prepared'?commit(expected,answer):state;}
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

let artifactIntent=null;
function artifactBound(expected,name){
 return artifactIntent&&artifactIntent.name===name&&artifactIntent.mid===expected?.mid&&artifactIntent.peer===expected?.peer&&artifactIntent.topic===expected?.topic&&artifactIntent.route===expected?.route;
}
function artifactVerify(expected){return /^@(text|group):/.test(expected?.command||"")&&verified(expected,false)?"verified":"target-changed";}
function artifactOpen(expected,name){
 if(!/^amen-[a-f0-9]{8}\.(pdf|docx|txt|xlsx|pptx|png|jpg|webp)$/.test(name)||!/^@(text|group):/.test(expected?.command||''))return 'invalid-file';
 const c=verified(expected,false);if(!c)return 'target-changed';
 if(composerGuard(c,expected)||normalize(c.input.innerText||c.input.textContent)||c.input.querySelector('img,video,svg,[data-document-id]'))return 'unsafe-composer';
 if(Array.from(document.querySelectorAll('.btn-menu.active,.btn-menu-item')).some(visible))return 'menu-already-open';
 const attach=one(c.chat,'.attach-file');
 if(!attach||attach.disabled||attach.getAttribute('aria-disabled')==='true'||attach.classList.contains('btn-disabled'))return 'attachment-unavailable';
 artifactIntent={name,mid:expected.mid,peer:expected.peer,topic:expected.topic,route:expected.route,input:c.input,stage:'menu',attempted:false};
 activateSend(attach);return 'menu-requested';
}
function artifactChoose(expected,name){
 const c=verified(expected,false);
 if(!c||!artifactBound(expected,name)||artifactIntent.input!==c.input||artifactIntent.stage!=='menu'||composerGuard(c,expected))return 'target-changed';
 const entries=Array.from(document.querySelectorAll('.btn-menu-item')).filter(e=>visible(e)&&e.querySelector('.tgico-document')&&!e.classList.contains('disabled'));
 if(entries.length!==1)return 'menu-pending';
 artifactIntent.stage='picker';activateSend(entries[0]);return 'picker-requested';
}
function artifactPickerCheck(expected,name){
 const c=verified(expected,false);
 if(!c||!artifactBound(expected,name)||artifactIntent.stage!=='picker'||artifactIntent.input!==c.input||composerGuard(c,expected)||normalize(c.input.innerText||c.input.textContent))return 'target-changed';
 artifactIntent.stage='preview';return 'picker-ready';
}
function artifactCommit(expected,name){
 const c=verified(expected,false);
 if(!c||!artifactBound(expected,name)||artifactIntent.stage!=='preview'||artifactIntent.input!==c.input||!personalSender(c.chat)||artifactIntent.attempted)return 'target-changed';
 if(wantsReply(expected)&&!matchingReply(c,expected))return 'reply-mismatch';
 if(c.chat.querySelector('.btn-send.has-ai-send-style,.btn-send.edit,.btn-send.forward,.btn-send.schedule,.btn-send.is-applying-ai-send-style,.btn-send-stars-badge')||normalize(c.input.innerText||c.input.textContent))return 'unsafe-composer';
 const popups=Array.from(document.querySelectorAll('.popup,.modal')).filter(visible);
 if(popups.length===0)return 'preview-pending';
 if(popups.length!==1||!popups[0].matches('.popup-new-media:not(.is-ephemeral-composer)'))return 'confirmation-required';
 const popup=popups[0];
 if(popup.querySelector('.btn-send-stars-badge,.paid-media,.popup-item-media,.popup-item-album'))return 'confirmation-required';
 const items=Array.from(popup.querySelectorAll('.popup-item-document')).filter(visible);
 if(!items.length)return 'preview-pending';
 if(items.length!==1)return 'file-mismatch';
 const file=one(items[0],'.document-name');
 if(!file)return 'preview-pending';
 if(normalize(file.textContent)!==name)return 'file-mismatch';
 const captions=Array.from(popup.querySelectorAll('[contenteditable="true"],textarea,input[type="text"]')).filter(visible);
 if(captions.some(e=>normalize(e.value||e.innerText||e.textContent)))return 'draft-exists';
 const btn=one(popup,'.btn-primary.btn-color-primary');
 if(!btn||btn.disabled||btn.getAttribute('aria-disabled')==='true')return 'preview-pending';
 artifactIntent.attempted=true;artifactIntent.stage='submitted';activateSend(btn);return 'submitted';
}
function artifactConfirm(expected,name){
 const c=destination();
 if(!c||!artifactBound(expected,name)||!artifactIntent.attempted||c.target.peer!==expected.peer||c.target.topic!==expected.topic||c.target.route!==expected.route||c.target.title!==expected.title)return 'changed';
 const later=b=>positive(b.dataset.mid)&&(b.dataset.mid.length>expected.mid.length||b.dataset.mid.length===expected.mid.length&&b.dataset.mid>expected.mid);
 const bubbles=Array.from(c.chat.querySelectorAll('.bubble[data-mid][data-peer-id][data-timestamp]')).filter(b=>b.isConnected&&b.dataset.peerId===expected.peer&&later(b)&&(b.classList.contains('is-out')||b.classList.contains('is-outgoing'))&&!b.matches('.is-error,.forwarded,.service,.is-sending,.is-pending'));
 for(const bubble of bubbles){
  if(wantsReply(expected)&&(!sameMessageId(c,expected.mid,bubble.dataset.replyToMid)||bubble.dataset.replyToPeerId&&bubble.dataset.replyToPeerId!==expected.peer))continue;
  const docs=Array.from(bubble.querySelectorAll('.document-name'));
  if(docs.length===1&&normalize(docs[0].textContent)===name&&!bubble.querySelector('.preloader,.progress-line'))return 'observed';
 }
 return 'pending';
}
return {snapshot,send,prepare,commit,inspect,navigate,diagnose,voiceRead,openSavedRoute,prepareNotice,commitNotice,confirmSent,afterSend,recoverDraft,catchUp,openReply,replyState,mediaRead,retrySavedRoute,artifactOpen,artifactChoose,artifactPickerCheck,artifactCommit,artifactConfirm,artifactVerify,documentVerify};
})()
