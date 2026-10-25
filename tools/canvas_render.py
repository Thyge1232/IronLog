import re, json, sys, os, glob
from playwright.sync_api import sync_playwright

SRC = sys.argv[1]            # .../out/project
OUT = os.path.abspath(sys.argv[2])
os.makedirs(OUT, exist_ok=True)

RUNTIME = r'''
class DCLogic { constructor(){ this.props = {}; } }
function look(ctx, path){ return path.split('.').reduce((o,k)=> (o==null?undefined:o[k]), ctx); }
function fill(str, ctx){ return str.replace(/\{\{\s*([\w.$]+)\s*\}\}/g, (m,p)=>{ const v=look(ctx,p); return v==null?'':String(v); }); }
function render(node, ctx){
  if (node.nodeType===3){ node.textContent = fill(node.textContent, ctx); return; }
  if (node.nodeType!==1) return;
  const tag=node.tagName.toLowerCase();
  if (tag==='sc-for'){
    const m=(node.getAttribute('list')||'').match(/\{\{\s*([\w.$]+)\s*\}\}/); const list=m?look(ctx,m[1])||[]:[];
    const as=node.getAttribute('as'); const frag=document.createDocumentFragment();
    list.forEach(item=>{ const c=Object.assign({},ctx); c[as]=item; Array.from(node.childNodes).forEach(ch=>{ const k=ch.cloneNode(true); frag.appendChild(k); render(k,c); }); });
    node.replaceWith(frag); return;
  }
  if (tag==='sc-if'){
    const m=(node.getAttribute('value')||'').match(/\{\{\s*([\w.$]+)\s*\}\}/); const v=m?look(ctx,m[1]):false;
    if (!v){ node.remove(); return; }
    const frag=document.createDocumentFragment(); Array.from(node.childNodes).forEach(ch=>{ frag.appendChild(ch); render(ch,ctx); }); node.replaceWith(frag); return;
  }
  for (const a of Array.from(node.attributes)) if (a.value.includes('{{')) node.setAttribute(a.name, fill(a.value, ctx));
  Array.from(node.childNodes).forEach(ch=>render(ch,ctx));
}
'''

CHECK = r'''
() => {
  const root = document.querySelector('#root > *'); const R = root.getBoundingClientRect(); const out=[];
  const all = root.querySelectorAll('*');
  for (const el of all){
    const r = el.getBoundingClientRect(); if (!r.width || !r.height) continue;
    const cs = getComputedStyle(el);
    if (cs.position!=='absolute' && (r.right > R.right+1 || r.bottom > R.bottom+1) && el.children.length===0 && el.textContent.trim())
      out.push('OUTSIDE '+el.tagName+' "'+el.textContent.trim().slice(0,40)+'" bottom='+Math.round(r.bottom)+' right='+Math.round(r.right));
    if (el.children.length===0 && el.textContent.trim() && (el.scrollWidth > el.clientWidth+1) && cs.overflow!=='visible')
      out.push('TEXTCLIP '+el.tagName+' "'+el.textContent.trim().slice(0,40)+'"');
    // clipped by an overflow:hidden ancestor that is not the root
    let a = el.parentElement;
    while (a && a!==root){ const acs=getComputedStyle(a); if (acs.overflow==='hidden'){ const ar=a.getBoundingClientRect(); if (el.children.length===0 && el.textContent.trim() && (r.bottom>ar.bottom+1 && r.top<ar.bottom-1)) out.push('CUT "'+el.textContent.trim().slice(0,40)+'" by box bottom='+Math.round(ar.bottom)); break; } a=a.parentElement; }
    // multi-line wrap of short labels in buttons
    if (el.tagName==='BUTTON' && el.children.length<=2){ const lh=parseFloat(cs.lineHeight)||parseFloat(cs.fontSize)*1.2; const t=el.textContent.trim(); if (t && t.length<40 && el.scrollHeight>el.clientHeight+1) out.push('BTNOVER "'+t.slice(0,40)+'"'); }
  }
  return out;
}
'''

def build(path):
    s = open(path, encoding='utf8').read()
    helmet = re.search(r'<helmet>(.*?)</helmet>', s, re.S).group(1)
    xdc = re.search(r'<x-dc>(.*?)</x-dc>', s, re.S).group(1)
    tpl = re.sub(r'<helmet>.*?</helmet>', '', xdc, flags=re.S)
    script = re.search(r'<script type="text/x-dc"[^>]*>(.*?)</script>', s, re.S).group(1)
    props = json.loads(re.search(r"data-props='(.*?)'", s, re.S).group(1))
    defaults = {k: v.get('default') for k, v in props.items() if isinstance(v, dict) and 'default' in v}
    return '''<!doctype html><html><head><meta charset="utf-8">%s</head><body style="margin:0">
<template id="t">%s</template><div id="root"></div>
<script>%s
%s
const c=new Component(); c.props=%s; const vals=c.renderVals();
const t=document.getElementById('t').content.cloneNode(true); const root=document.getElementById('root');
Array.from(t.childNodes).forEach(n=>{root.appendChild(n);}); Array.from(root.childNodes).forEach(n=>render(n,vals));
</script></body></html>''' % (helmet, tpl, RUNTIME, script, json.dumps(defaults))

files = sorted(glob.glob(os.path.join(SRC, '*.dc.html')))
report = {}
with sync_playwright() as pw:
    b = pw.chromium.launch(channel='msedge')
    for f in files:
        name = os.path.basename(f)[:-8]
        w, h = (1330, 2700) if name == 'Fundament' else (390, 844)
        pg = b.new_page(viewport={'width': w, 'height': h})
        html = build(f)
        tmp = os.path.join(OUT, name + '.html'); open(tmp, 'w', encoding='utf8').write(html)
        errs = []
        pg.on('pageerror', lambda e: errs.append('JSERR ' + str(e)))
        pg.goto('file:///' + tmp.replace('\\', '/'))
        pg.wait_for_timeout(400)
        pg.screenshot(path=os.path.join(OUT, name + '.png'))
        try: issues = pg.evaluate(CHECK)
        except Exception as e: issues = ['EVALERR ' + str(e)]
        report[name] = errs + issues
        pg.close()
    b.close()
for k, v in report.items():
    if v: print('==', k); [print('  ', i) for i in v[:12]]
print('rendered', len(report))
