import React,{useEffect,useState} from 'react';
import {MapContainer,TileLayer,CircleMarker,Circle,useMap} from 'react-leaflet';
import useDeviceLocation from '../../hooks/useDeviceLocation';
import 'leaflet/dist/leaflet.css';
/** Private on-device preview. Future integration should send validated fixes to
 * backend.worker.location and subscribe to authorized STOMP topics separately. */
function Follow({fix}){const map=useMap();useEffect(()=>{if(fix)map.panTo([fix.latitude,fix.longitude])},[fix,map]);return null;}
export default function DeviceTracking({enabled}){
 const gps=useDeviceLocation(enabled);const [now,setNow]=useState(Date.now());
 useEffect(()=>{const timer=setInterval(()=>setNow(Date.now()),1000);return()=>clearInterval(timer)},[]);
 const f=gps.fix;const age=f?Math.max(0,Math.floor((now-f.timestamp)/1000)):null;
 return <section className="panel"><h2>Device GPS preview</h2><p>Private local preview — no coordinates sent to a server. Keep this screen open during tracking.</p><div className="actions"><button disabled={!enabled||gps.active} onClick={gps.start}>Start GPS</button><button disabled={!gps.active} onClick={gps.stop}>Stop GPS</button></div><p role="status">{!enabled?'Start your shift first':!gps.active?'Tracking stopped':!f?'Waiting for GPS permission / fix':age>30?'Location stale':'Receiving device location'} · {navigator.onLine?'Network available':'Offline'}</p>{gps.error&&<p role="alert">{gps.error}</p>}<MapContainer center={[23.23,77.43]} zoom={15} style={{height:360,width:'100%',zIndex:0}}><TileLayer url={import.meta.env.VITE_MAP_TILE_URL||'https://basemaps.cartocdn.com/light_all/{z}/{x}/{y}{r}.png'} attribution='&copy; OpenStreetMap contributors &copy; CARTO'/><Follow fix={f}/>{f&&<><Circle center={[f.latitude,f.longitude]} radius={f.accuracy} pathOptions={{color:'#2563eb',fillOpacity:.12}}/><CircleMarker center={[f.latitude,f.longitude]} radius={9} pathOptions={{color:'white',fillColor:'#2563eb',fillOpacity:1,weight:3}}/></>}</MapContainer>{f&&<p>Accuracy: {Math.round(f.accuracy)} m · Speed: {f.speed==null?'Unavailable':`${(f.speed*3.6).toFixed(1)} km/h`} · Last fix: {age}s ago</p>}</section>;
}
