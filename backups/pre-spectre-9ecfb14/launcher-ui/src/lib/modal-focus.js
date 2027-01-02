// Keyboard ownership for adapted LiquidLauncher dialogs; background is inert while open.
export function modalFocus(node, options) {
    const previous=document.activeElement;
    let current=options;
    const targets=()=>[...node.querySelectorAll('button:not(:disabled),input:not(:disabled),textarea:not(:disabled),select:not(:disabled),a[href],[tabindex="0"]')].filter(el=>!el.closest('[inert]') && !el.hidden && getComputedStyle(el).display!=='none');
    queueMicrotask(()=>{if(node.isConnected)(targets()[0] || node).focus();});
    function keydown(event) {
        if(event.defaultPrevented)return;
        if(event.key==='Escape'){if(current.blocked)return;event.preventDefault();event.stopPropagation();current.close();}
        if(event.key==='Tab') {
            const list=targets(),index=list.indexOf(document.activeElement);
            if(!list.length){event.preventDefault();node.focus();return;}
            if(event.shiftKey && index<=0){event.preventDefault();list.at(-1).focus();}
            else if(!event.shiftKey && (index<0 || index===list.length-1)){event.preventDefault();list[0].focus();}
        }
    }
    node.addEventListener('keydown',keydown);
    return {update(value){current=value;},destroy(){node.removeEventListener('keydown',keydown);queueMicrotask(()=>{if(previous?.isConnected && !previous.closest('[inert]'))previous.focus();});}};
}
