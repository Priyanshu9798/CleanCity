import {useEffect,useRef,useState} from 'react';
/** Opt-in foreground GPS capture. No network transmission or persistent storage.
 * The callback frequency is browser-controlled; throttle accepted fixes to 5s.
 * Cleanup on stop, shift end, or navigation prevents abandoned GPS watches. */
export default function useDeviceLocation(enabled){
 const [active,setActive]=useState(false),[fix,setFix]=useState(null),[error,setError]=useState('');
 const last=useRef(0);
 useEffect(()=>{if(!enabled||!active)return; if(!navigator.geolocation){setError('GPS unavailable in this browser.');setActive(false);return;}
 let alive=true;last.current=0;
 const id=navigator.geolocation.watchPosition(p=>{if(!alive||Date.now()-last.current<5000)return;last.current=Date.now();const c=p.coords;setFix({latitude:c.latitude,longitude:c.longitude,accuracy:c.accuracy,speed:c.speed,heading:c.heading,timestamp:p.timestamp});setError('');},e=>{if(alive){setError(e.message);if(e.code===1)setActive(false);}}, {enableHighAccuracy:true,maximumAge:0,timeout:15000});
 return()=>{alive=false;navigator.geolocation.clearWatch(id)};
 },[active,enabled]);
 useEffect(()=>{if(!enabled){setActive(false);setFix(null)}},[enabled]);
 return {active:enabled&&active,fix,error,start:()=>{setError('');setFix(null);setActive(true)},stop:()=>{setActive(false);setFix(null)}};
}
