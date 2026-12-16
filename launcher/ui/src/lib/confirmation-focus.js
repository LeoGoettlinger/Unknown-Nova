// Non-modal inline confirmations: explain first, never focus or activate approval.
// Do not trap Tab or reclaim focus after the user has moved elsewhere.
export function confirmationFocus(node, options) {
  const document=node.ownerDocument;
  let current=options;
  let origin=options.returnTo || document.activeElement;
  let disposed=false;
  const focusContext=()=>queueMicrotask(()=>{
    if(!disposed && node.isConnected) node.querySelector('[data-confirmation-heading]')?.focus();
  });
  focusContext();
  const keydown=event=>{
    if(event.key!=='Escape' || event.defaultPrevented || current.busy) return;
    event.preventDefault();event.stopPropagation();current.cancel();
  };
  node.addEventListener('keydown',keydown);
  return {
    update(options) {
      if(options.returnTo && options.returnTo!==current.returnTo) {origin=options.returnTo;focusContext();}
      current=options;
    },
    destroy() {
      disposed=true;node.removeEventListener('keydown',keydown);
      const active=document.activeElement;
      // Removing an active prompt otherwise drops keyboard focus on the body.
      if(active!==document.body && !node.contains(active)) return;
      queueMicrotask(()=>{
        if(document.activeElement!==document.body && document.activeElement!==active) return;
        if(origin!==document.body && origin?.isConnected && !origin.matches(':disabled')) origin.focus();
        else document.querySelector('#main-content')?.focus();
      });
    },
  };
}
