(function(){'use strict';
const K='webcheckTheme',D='webcheckDensity';
function applyTheme(t){const mode=t||localStorage.getItem(K)||'dark';document.body.classList.toggle('light-mode',mode==='light');localStorage.setItem(K,mode);document.querySelectorAll('[data-theme]').forEach(x=>x.classList.toggle('primary',x.dataset.theme===mode));}
function applyDensity(d){const mode=d||localStorage.getItem(D)||'comfortable';document.body.classList.toggle('compact-mode',mode==='compact');localStorage.setItem(D,mode);document.querySelectorAll('[data-density]').forEach(x=>x.classList.toggle('primary',x.dataset.density===mode));}
function copySelector(sel){const e=document.querySelector(sel);if(!e)return;const text=e.value||e.innerText||'';if(!text.trim()){toast('Nothing to copy.');return;}navigator.clipboard?.writeText(text).then(()=>toast('Copied to clipboard.')).catch(()=>{e.select();document.execCommand('copy');toast('Copied to clipboard.')});}
function downloadSelector(sel,name){const e=document.querySelector(sel);if(!e)return;const text=e.value||e.innerText||'';if(!text.trim()){toast('Nothing to download.');return;}const blob=new Blob([text],{type:'text/plain;charset=utf-8'}),a=document.createElement('a');a.href=URL.createObjectURL(blob);a.download=name||'webcheck-fixed-code.txt';document.body.appendChild(a);a.click();a.remove();URL.revokeObjectURL(a.href);toast('Code downloaded.');}
function toast(msg){let t=document.querySelector('.wc-toast');if(!t){t=document.createElement('div');t.className='wc-toast';document.body.appendChild(t)}t.textContent=msg;t.classList.add('show');setTimeout(()=>t.classList.remove('show'),1800)}
function preparePreview(source){
  let s=(source||'').trim();
  if(!s) return '<!doctype html><html><body><p>No preview source available.</p></body></html>';
  if(!/<html[\s>]/i.test(s)){
    s='<!doctype html><html><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1"></head><body>'+s+'</body></html>';
  }else if(!/<meta[^>]+charset=/i.test(s)){
    s=s.replace(/<head\b[^>]*>/i,'$&<meta charset="UTF-8">');
  }
  // Keep relative assets useful for projects served from this application.
  if(/<head\b[^>]*>/i.test(s) && !/<base\b/i.test(s)){
    s=s.replace(/<head\b[^>]*>/i,'$&<base href="/">');
  }
  return s;
}
function renderPreview(source){
  const f=document.querySelector('#sitePreviewFrame');
  if(!f)return;
  f.srcdoc=preparePreview(source);
}
document.addEventListener('DOMContentLoaded',()=>{
  applyTheme();applyDensity();
  document.querySelectorAll('[data-theme]').forEach(b=>b.addEventListener('click',()=>applyTheme(b.dataset.theme)));
  document.querySelectorAll('[data-density]').forEach(b=>b.addEventListener('click',()=>applyDensity(b.dataset.density)));
  document.querySelectorAll('[data-copy]').forEach(b=>b.addEventListener('click',()=>copySelector(b.dataset.copy)));
  document.querySelectorAll('[data-download]').forEach(b=>b.addEventListener('click',()=>downloadSelector(b.dataset.download,b.dataset.filename)));
  document.querySelectorAll('[data-device]').forEach(b=>b.addEventListener('click',()=>{
    document.querySelectorAll('[data-device]').forEach(x=>x.classList.remove('primary'));b.classList.add('primary');
    const f=document.querySelector('#sitePreviewFrame');if(f)f.style.width=({desktop:'100%',tablet:'768px',mobile:'390px'})[b.dataset.device]||'100%';
  }));
  const f=document.querySelector('#sitePreviewFrame'), imp=document.querySelector('#previewImproved'), orig=document.querySelector('#previewOriginal');
  const original=document.querySelector('#previewOriginalSource'), improved=document.querySelector('#previewImprovedSource');
  if(f&&improved){
    renderPreview(improved.value);
    if(imp)imp.addEventListener('click',()=>{renderPreview(improved.value);imp.classList.add('primary');orig?.classList.remove('primary');});
    if(orig)orig.addEventListener('click',()=>{renderPreview(original?.value||'');orig.classList.add('primary');imp?.classList.remove('primary');});
  }
});
})();
