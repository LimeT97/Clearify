import assert from 'node:assert/strict';import fs from 'node:fs';import path from 'node:path';import http from 'node:http';import {fileURLToPath} from 'node:url';import {chromium} from 'playwright';
const root=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'../dist/clearify/browser');
const server=http.createServer((req,res)=>{const file=path.resolve(root,'.'+decodeURIComponent(new URL(req.url,'http://localhost').pathname));if(file!==root&&!file.startsWith(root+path.sep)){res.writeHead(403);res.end();return;}const target=fs.existsSync(file)&&fs.statSync(file).isFile()?file:path.join(root,'index.html');res.setHeader('Content-Type',({'.js':'text/javascript','.css':'text/css','.html':'text/html'})[path.extname(target)]||'application/octet-stream');res.end(fs.readFileSync(target));});
await new Promise(resolve=>server.listen(0,'127.0.0.1',resolve));const base='http://127.0.0.1:'+server.address().port;let browser;
try{
 browser=await chromium.launch({headless:true,channel:process.env.CLEARIFY_BROWSER_CHANNEL||(process.platform==='win32'?'msedge':undefined)});
 const page=await browser.newPage({viewport:{width:1440,height:1000}});page.setDefaultTimeout(10000);const errors=[];page.on('pageerror',e=>errors.push(e.message));await page.route('https://fonts.googleapis.com/**',r=>r.abort());
 await page.goto(base+'/user/ask');const desktop=page.locator('.primary-nav app-info-dropdown');
 await desktop.locator('.info-trigger').hover();await desktop.getByRole('link',{name:'Úrady',exact:true}).waitFor();assert.ok(page.url().endsWith('/user/ask'));
 await desktop.locator('.info-trigger').click();await page.getByRole('heading',{name:'Nájdi informácie',exact:true}).waitFor();assert.equal(await page.locator('.institution-card').count(),16);
 for(const [label,id] of [['Úrady','offices'],['Nemocnice','hospitals'],['Služby','services'],['Školy','schools'],['Firmy','companies'],['Cudzinci','foreigners']]){
  await desktop.locator('.info-trigger').hover();await desktop.getByRole('link',{name:label,exact:true}).click();
  await page.getByRole('heading',{name:label,exact:true}).waitFor();assert.equal(new URL(page.url()).searchParams.get('category'),id);
  assert.equal(await page.locator('.institution-card').count(),3,label);assert.equal(await page.locator('.catalog-filters a.selected').innerText(),label);
 }
 await desktop.locator('.info-trigger').hover();await desktop.getByRole('link',{name:'FAQ',exact:true}).click();await page.getByRole('heading',{name:'Časté problémy',exact:true}).waitFor();
 await page.goto(base+'/user/place/work');assert.match(await page.locator('.branch-info').innerText(),/055 244 2200/);
 await page.goto(base+'/user/place/university');assert.match(await page.locator('.branch-info').innerText(),/studijne.fei@tuke.sk/);
 await page.setViewportSize({width:390,height:844});await page.getByRole('button',{name:'Menu',exact:true}).click();
 const mobile=page.locator('#header-menu app-info-dropdown');await mobile.locator('.info-trigger').click();await mobile.getByRole('link',{name:'Školy',exact:true}).click();
 await page.getByRole('heading',{name:'Školy',exact:true}).waitFor();assert.equal(await page.locator('.institution-card').count(),3);assert.equal(await page.locator('#header-menu').count(),0);
 assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth));
 await page.getByRole('navigation',{name:'Kategórie',exact:true}).getByRole('link',{name:'Všetky',exact:true}).click();await page.getByRole('heading',{name:'Nájdi informácie',exact:true}).waitFor();assert.equal(await page.locator('.institution-card').count(),16);
 assert.deepEqual(errors,[]);console.log('PASS: hover stays on page; click opens all institutions; all six category links and FAQ work; real normal-detail contacts; mobile category navigation closes its menu and fits the screen.');
}finally{if(browser)await browser.close();await new Promise(resolve=>server.close(resolve));}
