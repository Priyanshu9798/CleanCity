/** Convert OSRM GeoJSON longitude/latitude into Leaflet latitude/longitude.
 * Reject malformed responses rather than presenting an invented road route. */
export function parseRoute(data){
 const r=data?.routes?.[0];
 if(data?.code!=='Ok'||!r||!Number.isFinite(r.distance)||r.distance<0||!Number.isFinite(r.duration)||r.duration<0)throw Error('Road route unavailable');
 const points=r.geometry?.coordinates?.map(([lng,lat])=>[lat,lng]);
 if(!points||points.length<2||points.some(([a,b])=>!Number.isFinite(a)||!Number.isFinite(b)||Math.abs(a)>90||Math.abs(b)>180))throw Error('Invalid route geometry');
 return {points,distance:r.distance,duration:r.duration};
}
/** Interpolate by cumulative segment length, not by vertex count. */
export function positionAt(points,fraction){
 const lengths=points.slice(1).map((p,i)=>Math.hypot(p[0]-points[i][0],(p[1]-points[i][1])*Math.cos(p[0]*Math.PI/180)));
 let remaining=Math.max(0,Math.min(1,fraction))*lengths.reduce((a,b)=>a+b,0);
 for(let i=0;i<lengths.length;i++){if(remaining<=lengths[i]&&lengths[i]>0){const t=remaining/lengths[i];return points[i].map((v,j)=>v+(points[i+1][j]-v)*t)}remaining-=lengths[i]}
 return points.at(-1);
}
/** Public demo endpoint is configurable; only fixed demo coordinates are sent. */
export async function fetchRoadRoute(base,stops,signal){
 const coordinates=stops.map(([lat,lng])=>`${lng},${lat}`).join(';');
 const response=await fetch(`${base.replace(/\/$/,'')}/route/v1/driving/${coordinates}?overview=full&geometries=geojson&steps=false`,{signal});
 if(!response.ok)throw Error(`Routing service returned ${response.status}`);
 return parseRoute(await response.json());
}
