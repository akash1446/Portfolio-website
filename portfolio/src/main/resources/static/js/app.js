(function(){var r=document.documentElement,k='theme';try{var t=localStorage.getItem(k);if(t)r.setAttribute('data-theme',t)}catch(e){}
})();

/* Window dots: red = close, yellow = minimise, green = zoom */
(function(){document.addEventListener('DOMContentLoaded',function(){
  var label={r:'Close window',y:'Minimise window',g:'Zoom window'};
  document.querySelectorAll('.titlebar .tl').forEach(function(d){var k=d.classList.contains('r')?'r':d.classList.contains('y')?'y':'g';
    d.setAttribute('role','button');d.setAttribute('tabindex','0');d.setAttribute('aria-label',label[k]);d.title=label[k];});
  function reopen(){var b=document.createElement('button');b.type='button';b.className='btn reopen';b.textContent='Reopen window';
    b.addEventListener('click',function(){document.querySelectorAll('.window.closed').forEach(function(w){w.classList.remove('closed')});b.remove()});
    document.body.appendChild(b);b.focus();}
  function act(d){var w=d.closest('.window');if(!w)return;
    if(d.classList.contains('r')){w.classList.add('closed');if(!document.querySelector('.reopen'))reopen();}
    else if(d.classList.contains('y')){w.classList.remove('max');w.classList.toggle('min');}
    else{w.classList.remove('min');w.classList.toggle('max');}}
  document.addEventListener('click',function(e){var d=e.target.closest('.titlebar .tl');if(d)act(d)});
  document.addEventListener('keydown',function(e){var t=e.target;if((e.key==='Enter'||e.key===' ')&&t.classList&&t.classList.contains('tl')){e.preventDefault();act(t)}});
});})();
