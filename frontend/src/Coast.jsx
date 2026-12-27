import React from 'react'

// Layered Bosphorus waterfront, rendered entirely from vector shapes.
export default function Coast(){
  return <svg className="coast" aria-hidden="true" viewBox="0 0 680 260" preserveAspectRatio="xMaxYMax meet">
    <defs>
      <linearGradient id="sky" x2="0" y2="1">
        <stop stopColor="#0c6062"/><stop offset="1" stopColor="#88ccb3"/>
      </linearGradient>
      <linearGradient id="fade">
        <stop stopColor="#103e39"/><stop offset=".5" stopColor="#103e39" stopOpacity="0"/>
      </linearGradient>
      <linearGradient id="paint" x2="0" y2="1">
        <stop stopColor="#f7ffdc"/><stop offset="1" stopColor="#8dc9ad"/>
      </linearGradient>
      <g id="tire"><circle r="23" fill="#061f23"/><circle r="15" fill="#527674"/><circle r="12" fill="#bed5c7"/>
        {[0,60,120,180,240,300].map(a=><path key={a} transform={'rotate('+a+')'} d="M-3 -10H3L1 -4H-1Z" fill="#1a4344"/>)}
      </g>
    </defs>
    <path fill="url(#sky)" d="M0 0H680V200H0Z"/>
    <circle cx="443" cy="93" r="64" fill="#e5f594"/>
    <g fill="none" stroke="#d9f5d1" strokeWidth="1.6" strokeLinecap="round">
      <path d="M317 50q7 -3 11 2q3 -7 10 -7M353 35q5 0 7 4q3 -5 9 -4M487 30q4 -1 7 2q1 -4 6 -5"/>
    </g>
    <path fill="#408987" d="M0 135Q174 67 283 104T460 119 T695 74V175H0Z"/>
    <g fill="#266e69">{Array.from({length:50},(_,i)=>{
      let h=8+(i*17)%29
      return <rect key={i} x={i*14} y={146-h} width={13} height={h}/>
    })}</g>
    <path d="M182 151V136H191V96L194 79L197 96V130Q201 110 216 109Q217 88 221 108Q235 111 239 129V95L242 77L245 95V136H258V151" fill="#1b5857"/>
    <path fill="#58a5a0" d="M0 146H680V205H0Z"/>
    <path stroke="#a0dbbc" strokeWidth="2" d="M210 155h50m110 -3h112m-84 5h95m-153 7h85m79 9h73m-467 4h140m270 -13h149m-85 16h22"/>
    <g stroke="#163f42" fill="none">
      <path strokeWidth="6" d="M130 130L680 106"/>
      <path strokeWidth="7" d="M331 153V41H344V153M573 147V17H591V147M331 76H344M573 61H591"/>
      <path strokeWidth="2" d="M145 124Q277 118 332 44M344 44Q465 163 574 20M590 20Q615 63 690 86"/>
      {Array.from({length:18},(_,i)=>{
        let t=(i+1)/19,x=344+242*t-12*t*t,y=44+238*t-262*t*t
        return <path key={i} d={'M'+x+' '+y+'V'+(121-10*t)} />
      })}
    </g>
    <path fill="#194943" d="M0 187H680V260H0Z"/>
    <path fill="url(#fade)" d="M0 0H680V260H0Z"/>
    <path d="M138 245L264 211M472 245L504 219M600 245L574 217M628 212H680" stroke="#54847a" strokeWidth="3"/>
    <ellipse cx="403" cy="221" rx="179" ry="9" fill="#0c302e"/>
    <g transform="translate(264 138)">
      <path fill="#102d31" d="M9 69L55 32H213L268 55V74H8Z"/>
      <path fill="url(#paint)" d="M0 58L10 43Q16 38 62 30L106 4Q117 -2 172 1Q194 1 240 30L263 35L269 59L265 71H246A27 27 0 0 0 192 71H84A27 27 0 0 0 30 71L3 68Z"/>
      <path fill="#14393b" d="M77 30L110 9Q117 5 142 6L144 30ZM151 6L173 7Q188 8 220 30H152Z"/>
      <path d="M157 8H171L199 29H185Z" fill="#356465"/>
      <path fill="none" stroke="#67988a" d="M88 34L84 56L90 60H186L201 35M145 33V60"/>
      <path fill="#f7ffb1" d="M12 46L42 40L29 50H7Z"/>
      <path fill="#f87f61" d="M239 36H264L266 48H257Z"/>
      <path stroke="#235456" strokeWidth="2" d="M125 39H135M178 39H188"/>
      <use href="#tire" x="57" y="69"/><use href="#tire" x="219" y="69"/>
    </g>
    <rect x="563" y="104" width="55" height="118" rx="8" fill="#0a292c"/>
    <rect x="563" y="104" width="42" height="113" rx="7" fill="#dafa7f"/>
    <rect x="570" y="115" width="28" height="40" rx="4" fill="#16473e"/>
    <path d="M587 121L575 137H583L580 148L593 131H585Z" fill="#dafa7f"/>
    <path d="M567 136C536 133 578 215 547 215Q531 215 529 194" stroke="#082829" strokeWidth="5" fill="none"/>
    <path d="M526 190L532 200" stroke="#17392f" strokeWidth="10"/>
  </svg>
}
