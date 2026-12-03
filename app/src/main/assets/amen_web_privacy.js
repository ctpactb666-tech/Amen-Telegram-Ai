(function(mode,phase){
 'use strict';
 if(location.origin!=='https://web.telegram.org'||!location.pathname.startsWith('/k/')||!document.hasFocus()||document.visibilityState!=='visible')return 'inactive';
 if(!['hidden','contacts','open'].includes(mode))return 'invalid';
 const visible=e=>{
  if(!e||!e.isConnected||!e.getClientRects().length)return false;
  const r=e.getBoundingClientRect(),s=getComputedStyle(e);
  return s.visibility==='visible'&&s.display!=='none'&&r.width>0&&r.height>0&&r.right>0&&r.bottom>0&&r.left<innerWidth&&r.top<innerHeight;
 };
 const find=(root,sel)=>Array.from(root.querySelectorAll(sel)).filter(visible);
 const one=(root,sel)=>{const a=find(root,sel);return a.length===1?a[0]:null};
 const norm=s=>String(s||'').trim().toLowerCase().replace(/ё/g,'е').replace(/\s+/g,' ');
 const exact=(e,labels)=>!!e&&labels.includes(norm(e.textContent));
 const privacyLabels=['privacy and security','privacy & security','конфиденциальность','конфиденциальность и безопасность'];
 const lastLabels=['last seen & online','last seen and online','last seen','last seen time','последняя активность','последний визит','время последнего посещения','в сети и последнее посещение','время захода','последняя активность и статус в сети','кто видит время моего захода'];
 const radioLabels={hidden:['nobody','никто'],contacts:['my contacts','мои контакты'],open:['everybody','everyone','все']};
 const click=e=>{if(!e||e.disabled||e.getAttribute('aria-disabled')==='true'||e.closest('.is-disabled,.is-locked'))return false;e.click();return true;};
 if(!one(document,'#page-chats'))return 'waiting-login';
 if(find(document,'.popup,.modal').length)return 'manual-confirmation';
 if(Array.from(document.querySelectorAll('.input-message-input[contenteditable="true"]')).some(e=>e.textContent.trim()||e.querySelector('img,video,svg,[data-document-id]')))return 'draft-exists';
 if(find(document,'.chat.is-helper-active').length)return 'draft-exists';
 const tab=one(document,'.privacy-last-seen');
 const privacy=one(document,'.dont-u-dare-block-me');
 const settings=one(document,'.settings-container');
 const row=(root,labels)=>{
  const a=find(root,'.row-title').filter(e=>exact(e,labels)).map(e=>e.closest('.row'));
  return a.length===1?a[0]:null;
 };
 const back=root=>click(one(root,'.sidebar-close-button'));
 if(phase==='reopen'){
  if(tab||!privacy)return 'waiting';
  const r=row(privacy,lastLabels);
  return click(r)?'reopened':'unsupported';
 }
 if(phase==='verify'){
  if(!tab)return 'waiting';
  const radios=Array.from(tab.querySelectorAll('form input[type="radio"]'));
  if(radios.length!==3||!radios.some(e=>e.checked))return 'waiting';
  const desired=radios.find(e=>e.value===({hidden:'0',contacts:'1',open:'2'}[mode]));
  if(!desired||!exact(desired.closest('.row')?.querySelector('.row-title'),radioLabels[mode]))return 'unsupported';
  if(!desired.checked)return 'not-confirmed';
  return 'verified';
 }
 if(phase==='leave'){
  if(tab)return back(tab)?'waiting':'unsupported';
  if(privacy)return back(privacy)?'waiting':'unsupported';
  if(settings)return back(settings)?'waiting':'unsupported';
  return 'done';
 }
 if(phase==='save'){
  if(!tab)return privacy?'closing':'waiting';
  return back(tab)?'closing':'unsupported';
 }
 if(tab){
  const radios=Array.from(tab.querySelectorAll('form input[type="radio"]'));
  if(radios.length!==3||new Set(radios.map(e=>e.value)).size!==3||!radios.some(e=>e.checked))return 'waiting';
  const desired=radios.find(e=>e.value===({hidden:'0',contacts:'1',open:'2'}[mode]));
  if(!desired||!desired.closest('.row')||!exact(desired.closest('.row').querySelector('.row-title'),radioLabels[mode]))return 'unsupported';
  if(!desired.checked){
   if(!click(desired)||!desired.checked)return 'unsupported';
  }
  return 'selected';
 }
 if(privacy){return click(row(privacy,lastLabels))?'waiting':'unsupported';}
 if(settings){return click(row(settings,privacyLabels))?'waiting':'unsupported';}
 const menu=find(document,'.btn-menu-item').filter(e=>e.querySelector('.tgico-settings')&&['settings','настройки'].includes(norm(e.querySelector('.btn-menu-item-text')?.textContent||e.textContent)));
 if(menu.length===1)return click(menu[0])?'waiting':'unsupported';
 if(menu.length>1)return 'unsupported';
 const tools=one(document,'.sidebar-tools-button.is-visible')||one(document,'.sidebar-tools-button');
 if(tools)return click(tools)?'waiting':'unsupported';
 return 'waiting';
})