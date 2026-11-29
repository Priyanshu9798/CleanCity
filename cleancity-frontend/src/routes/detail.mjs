/** Hash routes retain record identity across refresh and browser navigation. */
export function parseRoute(hash){try{const [page,id]=hash.replace(/^#/,'').split('/').map(decodeURIComponent);return {page:page||'Home',id:id||null};}catch{return {page:'Not Found',id:null};}}
export function routeHash(page,id){return '#'+encodeURIComponent(page)+(id?'/'+encodeURIComponent(id):'');}
