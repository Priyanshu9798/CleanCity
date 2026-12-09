/** Interactive OSM map. Coordinates are WGS84; simulated vehicles are explicitly
 * labelled and never transmitted. Production tile provider is configurable.
 * Leaflet owns map rendering; React owns filters, selection and demo playback.
 */
import React, {useEffect,useState} from 'react';
import {MapContainer,TileLayer,Marker,Popup,Polyline,CircleMarker,useMap,useMapEvents} from 'react-leaflet';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import './map.css';
import {fetchRoadRoute,positionAt} from './routing.mjs';
const center=[23.23,77.43];
// Illustrative coordinates only; replace with a road-routing response.
const demoStops=[[23.225,77.426],[23.227,77.428],[23.229,77.431],[23.232,77.433],[23.235,77.435]];
const pin=(color,symbol)=>L.divIcon({className:'cc-map-pin',html:`<span style="display:grid;place-items:center;background:${color};color:white;border:2px solid white;border-radius:50%;width:32px;height:32px;box-shadow:0 2px 8px #0004">${symbol}</span>`,iconSize:[32,32],iconAnchor:[16,16]});
const valid=(lat,lng)=>lat!==null&&lng!==null&&lat!==''&&lng!==''&&Number.isFinite(Number(lat))&&Number.isFinite(Number(lng))&&Math.abs(Number(lat))<=90&&Math.abs(Number(lng))<=180;
/** Capture only explicit map clicks in picker mode. */
function Picker({enabled,onPick}){useMapEvents({click:e=>{if(enabled)onPick([e.latlng.lat,e.latlng.lng])}});return null;}
function Focus({position}){const map=useMap();useEffect(()=>{if(position)map.setView(position,map.getZoom())},[map,position]);return null;}
export default function MapView({mode='tracking',records=[],centers=[],onSelect}){
 const [position,setPosition]=useState(null),[focus,setFocus]=useState(null),[playing,setPlaying]=useState(false),[frame,setFrame]=useState(0),[error,setError]=useState(''),[layer,setLayer]=useState('all');
 const [road,setRoad]=useState(null),[routing,setRouting]=useState('loading'),[retry,setRetry]=useState(0),[speed,setSpeed]=useState(1);
 const route=road?.points||demoStops;
 // Request road geometry once per mount/retry. Abort on navigation or timeout.
 useEffect(()=>{if(!['tracking','fleet','route'].includes(mode))return;const controller=new AbortController();let active=true;setRouting('loading');setRoad(null);setFrame(0);setPlaying(false);const timeout=setTimeout(()=>controller.abort(),12000);fetchRoadRoute(import.meta.env.VITE_OSRM_URL||'https://router.project-osrm.org',[demoStops[0],demoStops.at(-1)],controller.signal).then(r=>{if(active){setRoad(r);setRouting('ready')}}).catch(()=>{if(active)setRouting('failed')}).finally(()=>clearTimeout(timeout));return()=>{active=false;clearTimeout(timeout);controller.abort()}},[mode,retry]);
 // Timer is cleaned up on navigation; it represents a demo, not actual GPS.
 useEffect(()=>{if(!playing)return;const timer=setInterval(()=>setFrame(f=>Math.min(1000,f+speed*4)),100);return()=>clearInterval(timer)},[playing,speed]);
 useEffect(()=>{if(frame>=1000)setPlaying(false)},[frame]);
 function choosePoint(point){setPosition(point);onSelect?.({latitude:point[0],longitude:point[1]});}
 function locate(){if(!navigator.geolocation){setError('Geolocation unavailable. Select a point manually.');return;}navigator.geolocation.getCurrentPosition(p=>{const point=[p.coords.latitude,p.coords.longitude];choosePoint(point);setFocus(point);setError('')},()=>setError('Location permission denied or unavailable. Select a point manually.'),{timeout:10000});}
 const picker=mode==='picker', tracking=['tracking','fleet','route'].includes(mode);
 const issues=records.filter(r=>valid(r.lat,r.lng));
 return <section className="cc-map-module" aria-label="Interactive OpenStreetMap">
 <div className="cc-map-heading"><div><small>CLEANCITY · BHOPAL</small><h2>{picker?'Choose pickup location':mode==='fleet'?'Fleet overview':mode==='centers'?'Recycling directory':'Collection tracking'}</h2></div><span className="cc-map-chip">{tracking?'● Demo tracking':'Map view'}</span></div><div className="actions">{picker&&<button type="button" onClick={locate}>Use my location</button>}{tracking&&<button type="button" onClick={()=>setPlaying(p=>!p)}>{playing?'Pause':'Simulate vehicle movement'}</button>}<button type="button" className="secondary" onClick={()=>setFocus([...center])}>Recenter Bhopal</button>{mode==='fleet'&&<select aria-label="Map layers" value={layer} onChange={e=>setLayer(e.target.value)}><option value="all">All layers</option><option value="vehicles">Vehicles</option><option value="complaints">Complaints</option><option value="centers">Recycling centers</option></select>}</div>
 {error&&<p role="alert">{error}</p>}
 {tracking&&<div className="cc-routing-status" role="status">{routing==='loading'?'Finding road route…':routing==='ready'?`Road route · ${(road.distance/1000).toFixed(2)} km · ${Math.ceil(road.duration/60)} min estimated driving time`:'Road routing unavailable — illustrative fallback only.'} {routing==='failed'&&<button type="button" onClick={()=>setRetry(n=>n+1)}>Retry route</button>}</div>}
 <MapContainer center={center} zoom={15} scrollWheelZoom={false} style={{height:440,width:'100%',borderRadius:12,zIndex:0}}>
 <TileLayer url={import.meta.env.VITE_MAP_TILE_URL||'https://basemaps.cartocdn.com/light_all/{z}/{x}/{y}{r}.png'} attribution={import.meta.env.VITE_MAP_ATTRIBUTION||'&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors &copy; <a href="https://carto.com/attributions">CARTO</a>'}/>
 <Focus position={focus}/><Picker enabled={picker} onPick={choosePoint}/>
 {picker&&position&&<Marker position={position} icon={pin('#059669','+')} draggable eventHandlers={{dragend:e=>{const p=e.target.getLatLng();choosePoint([p.lat,p.lng])}}}><Popup>Selected location</Popup></Marker>}
 {tracking&&['all','vehicles'].includes(layer)&&<><Polyline positions={route} pathOptions={{color:'#ffffff',weight:10,opacity:1}}/><Polyline positions={route} pathOptions={{color:'#14532d',weight:6,opacity:1,dashArray:road?undefined:'8 8'}}/><Marker position={positionAt(route,frame/1000)} icon={pin('#14532d','🚛')}><Popup>CC-024 · simulated vehicle</Popup></Marker>{[route[0],route.at(-1)].map((p,i)=><CircleMarker key={i} center={p} radius={5} pathOptions={{color:'#14532d',fillColor:'#ffffff',fillOpacity:1,weight:3}}><Popup>{i===0?'Demo origin':'Demo destination'}</Popup></CircleMarker>)}</>}
 {['fleet','complaints'].includes(mode)&&['all','complaints'].includes(layer)&&issues.map(r=><CircleMarker key={r.id} center={[+r.lat,+r.lng]} radius={8} pathOptions={{color:'#be123c'}}><Popup>{r.id} · {r.category}</Popup></CircleMarker>)}
 {['fleet','centers'].includes(mode)&&['all','centers'].includes(layer)&&centers.filter(c=>valid(c.lat,c.lng)).map(c=><Marker key={c.id} position={[+c.lat,+c.lng]} icon={pin('#0284c7','♻')}><Popup>{c.name} · demo facility</Popup></Marker>)}
 </MapContainer>
 {picker&&<><p>{position?`Selected: ${position.map(n=>n.toFixed(6)).join(', ')}`:'Click the map or use GPS to select a location.'}</p><input type="hidden" name="lat" value={position?.[0]??''}/><input type="hidden" name="lng" value={position?.[1]??''}/></>}
 {tracking&&<div className="cc-trip-card"><span className="cc-trip-icon">🚛</span><div><strong>Collection vehicle CC-024</strong><p>{playing?'Moving along demo route':'Simulation paused'} · {Math.round(frame/10)}% complete</p><progress max={1000} value={frame}/><small>{road?'OSRM road geometry · simulated vehicle, not live GPS':'Illustrative route · No real GPS or ETA'}</small></div><div><label>Playback speed <select value={speed} onChange={e=>setSpeed(+e.target.value)}><option value={1}>1×</option><option value={2}>2×</option><option value={4}>4×</option></select></label><button type="button" onClick={()=>{if(frame>=1000)setFrame(0);setPlaying(p=>!p)}}>{playing?'Pause':'Play'}</button><button type="button" onClick={()=>{setFrame(0);setPlaying(false)}}>Reset</button></div></div>}
 </section>;
}
